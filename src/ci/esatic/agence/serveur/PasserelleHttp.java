package ci.esatic.agence.serveur;

import ci.esatic.agence.client.ConnexionServeur;
import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.ResultatPlanning;
import ci.esatic.agence.commun.Vol;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * Passerelle HTTP/REST légère (JDK HttpServer, zéro dépendance externe) permettant à l'interface
 * Web moderne (Next.js) de piloter le vrai réseau distribué des trois {@link ServeurAgence} via
 * leurs sockets TCP, tout en intégrant la supervision et la simulation de panne.
 */
public class PasserelleHttp {

    private static class SessionWeb {
        final ConnexionServeur cnx;
        volatile ResultatPlanning dernierPlanning;

        SessionWeb(ConnexionServeur cnx) { this.cnx = cnx; }
    }

    private final List<AgenceInfo> reseau;
    private final File dossierDonnees;
    private final Map<String, ServeurAgence> serveurs = new LinkedHashMap<>();
    private final Map<String, Boolean> actifs = new ConcurrentHashMap<>();
    private final Map<String, SessionWeb> sessions = new ConcurrentHashMap<>();

    public PasserelleHttp(File dossierDonnees) {
        this.reseau = AgenceInfo.reseauParDefaut();
        this.dossierDonnees = dossierDonnees;
    }

    public synchronized void demarrerServeurs() throws IOException {
        for (AgenceInfo a : reseau) {
            demarrerAgence(a.getId());
        }
    }

    public synchronized void demarrerAgence(String id) throws IOException {
        if (Boolean.TRUE.equals(actifs.get(id))) return;
        ServeurAgence s = new ServeurAgence(id, reseau, dossierDonnees);
        s.demarrer();
        serveurs.put(id, s);
        actifs.put(id, true);
    }

    public synchronized void arreterAgence(String id) {
        ServeurAgence s = serveurs.get(id);
        if (s != null && Boolean.TRUE.equals(actifs.get(id))) {
            s.arreter();
            actifs.put(id, false);
        }
    }

    public synchronized void arreterTout() {
        for (SessionWeb sw : sessions.values()) sw.cnx.deconnecter();
        sessions.clear();
        for (String id : new ArrayList<>(serveurs.keySet())) arreterAgence(id);
    }

    public void demarrerHttp(int port) throws IOException {
        HttpServer http = HttpServer.create(new InetSocketAddress(port), 0);
        http.createContext("/api/", this::traiter);
        http.setExecutor(Executors.newFixedThreadPool(16));
        http.start();
        System.out.println("[WEB] Passerelle REST VoyaCI active sur http://localhost:" + port + "/api/");
    }

    private void traiter(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            ex.sendResponseHeaders(204, -1);
            ex.close();
            return;
        }

        String methode = ex.getRequestMethod().toUpperCase();
        String chemin = ex.getRequestURI().getPath();
        if (chemin.endsWith("/") && chemin.length() > 1) chemin = chemin.substring(0, chemin.length() - 1);

        try {
            // --- Routes publiques ---
            if ("GET".equals(methode) && "/api/agences".equals(chemin)) {
                List<Map<String, Object>> l = new ArrayList<>();
                for (AgenceInfo a : reseau) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", a.getId());
                    m.put("nom", a.getNom());
                    m.put("port", a.getPort());
                    m.put("enLigne", Boolean.TRUE.equals(actifs.get(a.getId())));
                    m.put("coordinatrice", reseau.get(0).getId().equals(a.getId()));
                    l.add(m);
                }
                envoyerJson(ex, 200, enveloppe(true, "OK", l));
                return;
            }

            if ("POST".equals(methode) && "/api/connexion".equals(chemin)) {
                Map<String, Object> body = lireCorps(ex);
                String agenceId = str(body, "agenceId");
                String login = str(body, "login");
                String mdp = str(body, "motDePasse");
                AgenceInfo agence = trouverAgence(agenceId);
                if (agence == null) {
                    envoyerJson(ex, 400, enveloppe(false, "Agence inconnue : " + agenceId, null));
                    return;
                }
                ConnexionServeur cnx = new ConnexionServeur(agence);
                Reponse rep = cnx.connecter(login, mdp);
                if (!rep.isSucces()) {
                    envoyerJson(ex, 401, enveloppe(false, rep.getMessage(), null));
                    return;
                }
                String token = UUID.randomUUID().toString();
                sessions.put(token, new SessionWeb(cnx));
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("token", token);
                data.put("utilisateur", cnx.getUtilisateur());
                data.put("agence", agence);
                data.put("coordinatrice", cnx.getCoordinatrice());
                data.put("reseau", cnx.getReseau());
                envoyerJson(ex, 200, enveloppe(true, rep.getMessage(), data));
                return;
            }

            // --- Routes authentifiées ---
            String token = extraireToken(ex);
            SessionWeb sw = token == null ? null : sessions.get(token);
            if (sw == null) {
                envoyerJson(ex, 401, enveloppe(false, "Session expirée ou absente : veuillez vous reconnecter.", null));
                return;
            }
            ConnexionServeur cnx = sw.cnx;

            if ("POST".equals(methode) && "/api/deconnexion".equals(chemin)) {
                cnx.deconnecter();
                sessions.remove(token);
                envoyerJson(ex, 200, enveloppe(true, "Déconnecté", null));
                return;
            }

            if ("GET".equals(methode) && "/api/tableau-de-bord".equals(chemin)) {
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.TABLEAU_DE_BORD)));
                return;
            }

            if ("GET".equals(methode) && "/api/vols".equals(chemin)) {
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.LISTE_VOLS)));
                return;
            }

            if ("GET".equals(methode) && chemin.startsWith("/api/vols/") && chemin.endsWith("/occupation")) {
                String codeVol = decoder(chemin.substring("/api/vols/".length(), chemin.length() - "/occupation".length()));
                Reponse repOcc = cnx.envoyer(new Requete(TypeRequete.OCCUPATION_VOL).avec("codeVol", codeVol));
                if (!repOcc.isSucces()) { relayerReponse(ex, repOcc); return; }
                Reponse repVols = cnx.envoyer(new Requete(TypeRequete.LISTE_VOLS));
                Vol vol = null;
                if (repVols.isSucces()) {
                    for (Vol v : repVols.<List<Vol>>getDonnees()) {
                        if (v.getCode().equals(codeVol)) { vol = v; break; }
                    }
                }
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("vol", vol);
                data.put("configuration", vol != null ? vol.configuration() : null);
                data.put("sieges", repOcc.getDonnees());
                envoyerJson(ex, 200, enveloppe(true, "OK", data));
                return;
            }

            if ("POST".equals(methode) && "/api/recherche".equals(chemin)) {
                Map<String, Object> body = lireCorps(ex);
                Requete req = new Requete(TypeRequete.CHERCHER_PLACE_LIBRE)
                        .avec("codeVol", str(body, "codeVol"))
                        .avec("classe", str(body, "classe"))
                        .avec("preference", str(body, "preference"));
                relayerReponse(ex, cnx.envoyer(req));
                return;
            }

            if ("GET".equals(methode) && "/api/reservations".equals(chemin)) {
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.LISTE_RESERVATIONS)));
                return;
            }

            if ("POST".equals(methode) && "/api/reservations".equals(chemin)) {
                Map<String, Object> body = lireCorps(ex);
                Requete req = new Requete(TypeRequete.CREER_RESERVATION);
                copierChampsReservation(body, req);
                relayerReponse(ex, cnx.envoyer(req));
                return;
            }

            if ("PUT".equals(methode) && chemin.startsWith("/api/reservations/")) {
                String id = decoder(chemin.substring("/api/reservations/".length()));
                Map<String, Object> body = lireCorps(ex);
                Requete req = new Requete(TypeRequete.MODIFIER_RESERVATION).avec("id", id);
                copierChampsReservation(body, req);
                relayerReponse(ex, cnx.envoyer(req));
                return;
            }

            if ("DELETE".equals(methode) && chemin.startsWith("/api/reservations/")) {
                String id = decoder(chemin.substring("/api/reservations/".length()));
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.SUPPRIMER_RESERVATION).avec("id", id)));
                return;
            }

            if ("POST".equals(methode) && "/api/passager".equals(chemin)) {
                Map<String, Object> body = lireCorps(ex);
                Requete req = new Requete(TypeRequete.INFOS_PASSAGER)
                        .avec("codeVol", str(body, "codeVol"))
                        .avec("siege", str(body, "siege"))
                        .avec("login", str(body, "login"))
                        .avec("motDePasse", str(body, "motDePasse"));
                relayerReponse(ex, cnx.envoyer(req));
                return;
            }

            if ("GET".equals(methode) && "/api/plans".equals(chemin)) {
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.LISTE_PLANS)));
                return;
            }

            if ("PUT".equals(methode) && chemin.startsWith("/api/plans/")) {
                String codeVol = decoder(chemin.substring("/api/plans/".length()));
                Map<String, Object> body = lireCorps(ex);
                Requete req = new Requete(TypeRequete.MAJ_PLAN_DE_VOL)
                        .avec("codeVol", codeVol)
                        .avec("commandant", str(body, "commandant"))
                        .avec("copilote", str(body, "copilote"))
                        .avec("remarques", str(body, "remarques"));
                if (body.get("niveauVol") instanceof Number) {
                    req.avec("niveauVol", ((Number) body.get("niveauVol")).intValue());
                }
                relayerReponse(ex, cnx.envoyer(req));
                return;
            }

            if ("POST".equals(methode) && chemin.startsWith("/api/plans/") && chemin.endsWith("/accepter")) {
                String codeVol = decoder(chemin.substring("/api/plans/".length(), chemin.length() - "/accepter".length()));
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.ACCEPTER_PLAN).avec("codeVol", codeVol)));
                return;
            }

            if ("GET".equals(methode) && "/api/pilotes".equals(chemin)) {
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.LISTE_PILOTES)));
                return;
            }

            if ("GET".equals(methode) && "/api/indisponibilites".equals(chemin)) {
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.LISTE_INDISPONIBILITES)));
                return;
            }

            if ("POST".equals(methode) && "/api/indisponibilites".equals(chemin)) {
                Map<String, Object> body = lireCorps(ex);
                LocalDate debut = LocalDate.parse(str(body, "debut"));
                LocalDate fin = LocalDate.parse(str(body, "fin"));
                Requete req = new Requete(TypeRequete.AJOUTER_INDISPONIBILITE)
                        .avec("matricule", str(body, "matricule"))
                        .avec("debut", debut)
                        .avec("fin", fin)
                        .avec("motif", str(body, "motif"));
                relayerReponse(ex, cnx.envoyer(req));
                return;
            }

            if ("DELETE".equals(methode) && chemin.startsWith("/api/indisponibilites/")) {
                String id = decoder(chemin.substring("/api/indisponibilites/".length()));
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.SUPPRIMER_INDISPONIBILITE).avec("id", id)));
                return;
            }

            if ("POST".equals(methode) && "/api/planning/optimiser".equals(chemin)) {
                Map<String, Object> body = lireCorps(ex);
                boolean partenaires = !Boolean.FALSE.equals(body.get("consulterPartenaires"));
                Reponse rep = cnx.envoyer(new Requete(TypeRequete.OPTIMISER_PLANNING).avec("consulterPartenaires", partenaires));
                if (rep.isSucces()) sw.dernierPlanning = rep.getDonnees();
                relayerReponse(ex, rep);
                return;
            }

            if ("POST".equals(methode) && "/api/planning/appliquer".equals(chemin)) {
                if (sw.dernierPlanning == null) {
                    envoyerJson(ex, 400, enveloppe(false, "Lancez d'abord une optimisation avant d'appliquer le planning.", null));
                    return;
                }
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.APPLIQUER_PLANNING).avec("planning", sw.dernierPlanning)));
                return;
            }

            if ("GET".equals(methode) && "/api/reseau".equals(chemin)) {
                relayerReponse(ex, cnx.envoyer(new Requete(TypeRequete.ETAT_RESEAU)));
                return;
            }

            // --- Supervision intégrée des 3 serveurs d'agences ---
            if ("GET".equals(methode) && "/api/supervision".equals(chemin)) {
                List<Map<String, Object>> noeuds = new ArrayList<>();
                for (AgenceInfo a : reseau) {
                    ServeurAgence s = serveurs.get(a.getId());
                    boolean enLigne = Boolean.TRUE.equals(actifs.get(a.getId()));
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", a.getId());
                    m.put("nom", a.getNom());
                    m.put("port", a.getPort());
                    m.put("enLigne", enLigne);
                    m.put("coordinatrice", reseau.get(0).getId().equals(a.getId()));
                    if (s != null) {
                        m.put("connexionsActives", enLigne ? s.connexionsActives() : 0);
                        m.put("requetesTraitees", s.requetesTraitees());
                        m.put("persistance", s.depot().description());
                        m.put("nbReservationsLocales", enLigne ? s.reservations().nombreReservationsLocales() : -1);
                        m.put("journaux", s.journal().dernieres(35));
                    }
                    noeuds.add(m);
                }
                envoyerJson(ex, 200, enveloppe(true, "OK", noeuds));
                return;
            }

            if ("POST".equals(methode) && chemin.startsWith("/api/supervision/") && chemin.endsWith("/arreter")) {
                String id = chemin.substring("/api/supervision/".length(), chemin.length() - "/arreter".length()).toUpperCase();
                if (trouverAgence(id) == null) {
                    envoyerJson(ex, 404, enveloppe(false, "Agence inconnue : " + id, null));
                    return;
                }
                arreterAgence(id);
                envoyerJson(ex, 200, enveloppe(true, "Agence " + id + " arrêtée (panne simulée).", null));
                return;
            }

            if ("POST".equals(methode) && chemin.startsWith("/api/supervision/") && chemin.endsWith("/demarrer")) {
                String id = chemin.substring("/api/supervision/".length(), chemin.length() - "/demarrer".length()).toUpperCase();
                if (trouverAgence(id) == null) {
                    envoyerJson(ex, 404, enveloppe(false, "Agence inconnue : " + id, null));
                    return;
                }
                demarrerAgence(id);
                envoyerJson(ex, 200, enveloppe(true, "Agence " + id + " redémarrée.", null));
                return;
            }

            envoyerJson(ex, 404, enveloppe(false, "Endpoint inconnu : " + methode + " " + chemin, null));
        } catch (Exception e) {
            envoyerJson(ex, 500, enveloppe(false, "Erreur passerelle : " + e.getMessage(), null));
        }
    }

    private static void copierChampsReservation(Map<String, Object> body, Requete req) {
        for (String cle : new String[]{"codeVol", "siege", "nom", "prenom", "passeport", "nationalite", "email", "telephone"}) {
            String v = str(body, cle);
            if (v != null) req.avec(cle, v);
        }
    }

    private AgenceInfo trouverAgence(String id) {
        if (id == null) return null;
        for (AgenceInfo a : reseau) if (a.getId().equalsIgnoreCase(id)) return a;
        return null;
    }

    private static String extraireToken(HttpExchange ex) {
        String h = ex.getRequestHeaders().getFirst("Authorization");
        if (h != null && h.startsWith("Bearer ")) return h.substring(7).trim();
        return null;
    }

    private static Map<String, Object> lireCorps(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            String texte = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return Json.lireObjet(texte);
        }
    }

    private static String str(Map<String, Object> m, String cle) {
        Object v = m.get(cle);
        return v == null ? null : v.toString();
    }

    private static String decoder(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    private static Map<String, Object> enveloppe(boolean succes, String message, Object donnees) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("succes", succes);
        m.put("message", message);
        m.put("donnees", donnees);
        return m;
    }

    private static void relayerReponse(HttpExchange ex, Reponse rep) throws IOException {
        envoyerJson(ex, rep.isSucces() ? 200 : 400, enveloppe(rep.isSucces(), rep.getMessage(), rep.getDonnees()));
    }

    private static void envoyerJson(HttpExchange ex, int statut, Object objet) throws IOException {
        byte[] bytes = Json.ecrire(objet).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(statut, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    public static void main(String[] args) throws IOException {
        String envPort = System.getenv("PORT");
        int portHttp = args.length > 0
                ? Integer.parseInt(args[0])
                : (envPort != null && !envPort.isBlank() ? Integer.parseInt(envPort.trim()) : 8080);
        String envDataDir = System.getenv("VOYACI_DATA_DIR");
        File dossier = (envDataDir != null && !envDataDir.isBlank()) ? new File(envDataDir) : new File("donnees");
        PasserelleHttp passerelle = new PasserelleHttp(dossier);
        passerelle.demarrerServeurs();
        passerelle.demarrerHttp(portHttp);
        Runtime.getRuntime().addShutdownHook(new Thread(passerelle::arreterTout));
    }
}
