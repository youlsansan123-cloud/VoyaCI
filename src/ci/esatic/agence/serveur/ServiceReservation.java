package ci.esatic.agence.serveur;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.ConfigurationCabine;
import ci.esatic.agence.commun.OccupationSiege;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.ResultatRecherche;
import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Utilisateur;
import ci.esatic.agence.commun.Vol;
import ci.esatic.agence.serveur.ServiceAuthentification.Session;
import ci.esatic.agence.serveur.donnees.Depot;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.regex.Pattern;

/**
 * Gestion des réservations. Les lectures partagent un verrou en lecture, les écritures prennent
 * le verrou en écriture (équitable) : deux postes qui réservent le même siège au même instant
 * sont sérialisés et seul le premier réussit.
 */
public class ServiceReservation {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private final String idAgence;
    private final Depot depot;
    private final ReseauAgences reseau;
    private final Journal journal;
    private final ReentrantReadWriteLock verrou = new ReentrantReadWriteLock(true);
    private final List<String> dernieresOperations = new ArrayList<>();

    public ServiceReservation(String idAgence, Depot depot, ReseauAgences reseau, Journal journal) {
        this.idAgence = idAgence;
        this.depot = depot;
        this.reseau = reseau;
        this.journal = journal;
    }

    private String proprietaire(String siege, ConfigurationCabine cfg) {
        return Partition.proprietaire(siege, cfg, reseau.toutes());
    }

    private void tracer(String op) {
        synchronized (dernieresOperations) {
            dernieresOperations.add(0, LocalDateTime.now().toLocalTime().withNano(0) + "  " + op);
            if (dernieresOperations.size() > 8) dernieresOperations.remove(8);
        }
    }

    public List<String> dernieresOperations() {
        synchronized (dernieresOperations) { return new ArrayList<>(dernieresOperations); }
    }

    // ================================================================ Occupation
    /** Occupation des seuls sièges dont cette agence est propriétaire. */
    public List<OccupationSiege> occupationLocale(String codeVol, String loginDemandeur) {
        verrou.readLock().lock();
        try {
            Vol v = depot.vol(codeVol);
            if (v == null) return new ArrayList<>();
            ConfigurationCabine cfg = v.configuration();
            Map<String, Reservation> parSiege = new HashMap<>();
            for (Reservation r : depot.reservationsDuVol(codeVol)) parSiege.put(r.getSiege(), r);
            List<OccupationSiege> l = new ArrayList<>();
            for (String s : cfg.tousLesSieges()) {
                if (!proprietaire(s, cfg).equals(idAgence)) continue;
                Reservation r = parSiege.get(s);
                l.add(new OccupationSiege(s, r == null ? OccupationSiege.Etat.LIBRE : OccupationSiege.Etat.OCCUPE,
                        idAgence, cfg.classeDuRang(ConfigurationCabine.rangDe(s)),
                        r != null && loginDemandeur != null && loginDemandeur.equals(r.getCreePar())));
            }
            return l;
        } finally {
            verrou.readLock().unlock();
        }
    }

    /** Vue consolidée de l'avion complet : sièges locaux + sièges des agences partenaires. */
    public List<OccupationSiege> occupationConsolidee(String codeVol, String login) {
        List<OccupationSiege> l = new ArrayList<>(occupationLocale(codeVol, login));
        Vol v = depot.vol(codeVol);
        if (v == null) return l;
        ConfigurationCabine cfg = v.configuration();
        for (AgenceInfo a : reseau.partenaires()) {
            Reponse r = reseau.envoyer(a.getId(), new Requete(TypeRequete.PAIR_OCCUPATION)
                    .avec("codeVol", codeVol).avec("login", login));
            if (r != null && r.isSucces()) {
                List<OccupationSiege> distants = r.getDonnees();
                l.addAll(distants);
            } else {
                for (String s : cfg.tousLesSieges()) {
                    if (proprietaire(s, cfg).equals(a.getId())) {
                        l.add(new OccupationSiege(s, OccupationSiege.Etat.HORS_LIGNE, a.getId(),
                                cfg.classeDuRang(ConfigurationCabine.rangDe(s)), false));
                    }
                }
            }
        }
        return l;
    }

    /** Liste des vols avec compteurs de places consolidés sur le réseau. */
    public List<Vol> volsAvecRemplissage() {
        List<Vol> res = new ArrayList<>();
        for (Vol v : depot.vols()) {
            Vol c = v.copie();
            List<OccupationSiege> occ = occupationConsolidee(v.getCode(), null);
            int occupes = 0;
            for (OccupationSiege o : occ) if (o.getEtat() == OccupationSiege.Etat.OCCUPE) occupes++;
            c.setPlacesTotales(v.configuration().nombreSieges());
            c.setPlacesOccupees(occupes);
            res.add(c);
        }
        return res;
    }

    // ================================================================ Création
    private static String obligatoire(Requete r, String cle, String libelle) {
        String v = r.texte(cle);
        if (v == null || v.isEmpty()) throw new IllegalArgumentException("Le champ « " + libelle + " » est obligatoire.");
        return v;
    }

    private static void valider(Requete r) {
        obligatoire(r, "nom", "Nom");
        obligatoire(r, "prenom", "Prénom");
        obligatoire(r, "passeport", "N° de passeport");
        String email = obligatoire(r, "email", "E-mail");
        if (!EMAIL.matcher(email).matches()) throw new IllegalArgumentException("L'adresse e-mail « " + email + " » n'est pas valide.");
    }

    /** Création demandée par un poste client : traitée localement ou relayée au propriétaire. */
    public Reservation creer(Requete req, Session s) {
        Utilisateur u = s.getUtilisateur();
        if (u.getRole() == Role.PILOTE) throw new SecurityException("Les pilotes ne peuvent pas effectuer de réservation.");
        valider(req);
        String codeVol = obligatoire(req, "codeVol", "Vol");
        String siege = obligatoire(req, "siege", "Siège").toUpperCase();
        Vol v = depot.vol(codeVol);
        if (v == null) throw new IllegalArgumentException("Vol inconnu : " + codeVol);
        ConfigurationCabine cfg = v.configuration();
        if (!cfg.siegeExiste(siege)) throw new IllegalArgumentException("Le siège " + siege + " n'existe pas sur un " + v.getTypeAvion() + ".");
        String prop = proprietaire(siege, cfg);
        if (prop.equals(idAgence)) {
            return creerLocal(req, v, siege, u.getLogin());
        }
        // Siège géré par une agence partenaire : relais de la demande
        journal.info("Siège " + siege + " du vol " + codeVol + " géré par " + prop + " — relais de la réservation");
        Requete relais = new Requete(TypeRequete.PAIR_RESERVER);
        relais.getParametres().putAll(req.getParametres());
        relais.avec("creePar", u.getLogin());
        Reponse r = reseau.envoyer(prop, relais);
        if (r == null) throw new IllegalStateException("L'agence " + reseau.info(prop).getNom()
                + " est indisponible : impossible de réserver ce siège pour l'instant.");
        if (!r.isSucces()) throw new IllegalStateException(r.getMessage());
        Reservation res = r.getDonnees();
        tracer("Relais " + res.getId() + " (" + codeVol + " / " + siege + ") vers " + prop);
        return res;
    }

    /** Création effective, sous verrou en écriture, d'une réservation sur un siège local. */
    public Reservation creerLocal(Requete req, Vol v, String siege, String creePar) {
        valider(req);
        ConfigurationCabine cfg = v.configuration();
        if (!proprietaire(siege, cfg).equals(idAgence))
            throw new IllegalStateException("Le siège " + siege + " n'appartient pas à l'agence " + idAgence + ".");
        verrou.writeLock().lock();
        try {
            if (depot.reservationDuSiege(v.getCode(), siege) != null)
                throw new IllegalStateException("Le siège " + siege + " du vol " + v.getCode() + " vient d'être réservé par un autre poste.");
            String classe = cfg.classeDuRang(ConfigurationCabine.rangDe(siege));
            Reservation r = new Reservation(depot.prochainIdentifiant("R-" + idAgence), v.getCode(), siege,
                    req.texte("nom"), req.texte("prenom"), req.texte("passeport"), req.texte("nationalite"),
                    req.texte("email"), req.texte("telephone"), classe, v.prixPour(classe), LocalDateTime.now(),
                    idAgence, creePar);
            depot.insererReservation(r);
            journal.info("Réservation " + r.getId() + " créée : vol " + v.getCode() + ", siège " + siege + " (" + creePar + ")");
            tracer("Création " + r.getId() + " — " + v.getCode() + " / " + siege);
            return r;
        } finally {
            verrou.writeLock().unlock();
        }
    }

    // ============================================================ Modification
    private String agenceDeReservation(String id) {
        if (id == null || !id.startsWith("R-")) return null;
        String[] parts = id.split("-");
        if (parts.length < 3) return null;
        return reseau.info(parts[1]) != null ? parts[1] : null;
    }

    private Reservation reservationAutorisee(String id, Session s) {
        Reservation r = depot.reservation(id);
        if (r == null) throw new IllegalArgumentException("Réservation introuvable : " + id
                + (id.startsWith("R-" + idAgence) ? "" : " (elle est gérée par une autre agence)"));
        Utilisateur u = s.getUtilisateur();
        boolean autorise = u.getRole() == Role.AGENT || (u.getRole() == Role.CLIENT && u.getLogin().equals(r.getCreePar()));
        if (!autorise) throw new SecurityException("Vous n'êtes pas autorisé à modifier cette réservation.");
        return r;
    }

    public Reservation modifier(Requete req, Session s) {
        valider(req);
        String id = obligatoire(req, "id", "Identifiant");
        String prop = agenceDeReservation(id);
        if (prop != null && !prop.equals(idAgence)) {
            journal.info("Réservation " + id + " gérée par " + prop + " — relais de la modification");
            Requete relais = new Requete(TypeRequete.PAIR_MODIFIER);
            relais.getParametres().putAll(req.getParametres());
            relais.avec("relaisLogin", s.getUtilisateur().getLogin());
            Reponse r = reseau.envoyer(prop, relais);
            if (r == null) throw new IllegalStateException("L'agence " + reseau.info(prop).getNom()
                    + " est indisponible : impossible de modifier cette réservation pour l'instant.");
            if (!r.isSucces()) throw new IllegalStateException(r.getMessage());
            Reservation res = r.getDonnees();
            tracer("Relais modification " + id + " vers " + prop);
            return res;
        }
        verrou.writeLock().lock();
        try {
            Reservation r = reservationAutorisee(id, s);
            Vol v = depot.vol(r.getCodeVol());
            String nouveauSiege = req.texte("siege") == null ? r.getSiege() : req.texte("siege").toUpperCase();
            if (!nouveauSiege.equals(r.getSiege())) {
                ConfigurationCabine cfg = v.configuration();
                if (!cfg.siegeExiste(nouveauSiege)) throw new IllegalArgumentException("Siège inexistant : " + nouveauSiege);
                if (!proprietaire(nouveauSiege, cfg).equals(idAgence))
                    throw new IllegalStateException("Le siège " + nouveauSiege + " est géré par une autre agence : annulez puis réservez à nouveau.");
                if (depot.reservationDuSiege(v.getCode(), nouveauSiege) != null)
                    throw new IllegalStateException("Le siège " + nouveauSiege + " est déjà occupé.");
                r.setSiege(nouveauSiege);
                r.setClasse(cfg.classeDuRang(ConfigurationCabine.rangDe(nouveauSiege)));
                r.setPrix(v.prixPour(r.getClasse()));
            }
            r.setNom(req.texte("nom"));
            r.setPrenom(req.texte("prenom"));
            r.setPasseport(req.texte("passeport"));
            r.setNationalite(req.texte("nationalite"));
            r.setEmail(req.texte("email"));
            r.setTelephone(req.texte("telephone"));
            r.setDateModification(LocalDateTime.now());
            depot.modifierReservation(r);
            journal.info("Réservation " + id + " modifiée par " + s.getUtilisateur().getLogin());
            tracer("Modification " + id);
            return r;
        } finally {
            verrou.writeLock().unlock();
        }
    }

    public void supprimer(String id, Session s) {
        String prop = agenceDeReservation(id);
        if (prop != null && !prop.equals(idAgence)) {
            journal.info("Réservation " + id + " gérée par " + prop + " — relais de la suppression");
            Requete relais = new Requete(TypeRequete.PAIR_SUPPRIMER)
                    .avec("id", id)
                    .avec("relaisLogin", s.getUtilisateur().getLogin());
            Reponse r = reseau.envoyer(prop, relais);
            if (r == null) throw new IllegalStateException("L'agence " + reseau.info(prop).getNom()
                    + " est indisponible : impossible de supprimer cette réservation pour l'instant.");
            if (!r.isSucces()) throw new IllegalStateException(r.getMessage());
            tracer("Relais suppression " + id + " vers " + prop);
            return;
        }
        verrou.writeLock().lock();
        try {
            Reservation r = reservationAutorisee(id, s);
            depot.supprimerReservation(r.getId());
            journal.info("Réservation " + id + " supprimée par " + s.getUtilisateur().getLogin());
            tracer("Suppression " + id + " — siège " + r.getSiege() + " libéré");
        } finally {
            verrou.writeLock().unlock();
        }
    }

    // ================================================================= Listes
    public List<Reservation> reservationsLocales(String loginFiltre) {
        verrou.readLock().lock();
        try {
            List<Reservation> l = new ArrayList<>();
            for (Reservation r : depot.reservations())
                if (loginFiltre == null || loginFiltre.equals(r.getCreePar())) l.add(r);
            return l;
        } finally {
            verrou.readLock().unlock();
        }
    }

    public List<Reservation> lister(Session s) {
        Utilisateur u = s.getUtilisateur();
        if (u.getRole() == Role.AGENT) return reservationsLocales(null);
        if (u.getRole() == Role.PILOTE) throw new SecurityException("Les pilotes n'ont pas accès aux réservations.");
        // Client : ses réservations, où qu'elles soient stockées dans le réseau
        List<Reservation> l = reservationsLocales(u.getLogin());
        for (AgenceInfo a : reseau.partenaires()) {
            Reponse r = reseau.envoyer(a.getId(), new Requete(TypeRequete.PAIR_RESERVATIONS_UTILISATEUR).avec("login", u.getLogin()));
            if (r != null && r.isSucces()) l.addAll(r.<List<Reservation>>getDonnees());
        }
        return l;
    }

    // ===================================================== Données restreintes
    public Reservation reservationDuSiege(String codeVol, String siege) {
        verrou.readLock().lock();
        try { return depot.reservationDuSiege(codeVol, siege); } finally { verrou.readLock().unlock(); }
    }

    /**
     * Informations sur le passager d'un siège. L'utilisateur ré-authentifié doit être un agent,
     * ou le client qui a lui-même effectué la réservation.
     */
    public Reservation infosPassager(String codeVol, String siege, Utilisateur authentifie) {
        if (authentifie.getRole() == Role.PILOTE)
            throw new SecurityException("Accès refusé : les pilotes ne peuvent pas consulter les données des passagers.");
        Vol v = depot.vol(codeVol);
        if (v == null) throw new IllegalArgumentException("Vol inconnu");
        String prop = proprietaire(siege, v.configuration());
        Reservation r;
        if (prop.equals(idAgence)) {
            r = reservationDuSiege(codeVol, siege);
        } else {
            Reponse rep = reseau.envoyer(prop, new Requete(TypeRequete.PAIR_INFOS_PASSAGER)
                    .avec("codeVol", codeVol).avec("siege", siege));
            if (rep == null) throw new IllegalStateException("Agence " + prop + " indisponible : informations inaccessibles.");
            r = rep.getDonnees();
        }
        if (r == null) throw new IllegalArgumentException("Aucune réservation sur le siège " + siege + ".");
        if (authentifie.getRole() == Role.CLIENT && !authentifie.getLogin().equals(r.getCreePar()))
            throw new SecurityException("Accès refusé : cette place a été réservée par une autre personne. "
                    + "Seul le personnel de l'agence peut consulter ces informations.");
        journal.info("Consultation des données du passager " + codeVol + "/" + siege + " par " + authentifie.getLogin());
        return r;
    }

    // ===================================================== Recherche distribuée
    /** Cherche un siège libre parmi ceux de cette agence (classe et préférence données). */
    public String chercherLocal(String codeVol, String classe, String preference) {
        Vol v = depot.vol(codeVol);
        if (v == null) return null;
        ConfigurationCabine cfg = v.configuration();
        Set<String> occupes = new HashSet<>();
        verrou.readLock().lock();
        try {
            for (Reservation r : depot.reservationsDuVol(codeVol)) occupes.add(r.getSiege());
        } finally {
            verrou.readLock().unlock();
        }
        String repli = null;
        for (String s : cfg.tousLesSieges()) {
            if (!proprietaire(s, cfg).equals(idAgence) || occupes.contains(s)) continue;
            if (classe != null && !classe.equals(cfg.classeDuRang(ConfigurationCabine.rangDe(s)))) continue;
            boolean convient = preference == null || "Indifférent".equals(preference)
                    || ("Hublot".equals(preference) && cfg.estHublot(s))
                    || ("Couloir".equals(preference) && cfg.estCouloir(s));
            if (convient) return s;
            if (repli == null) repli = s;
        }
        return repli;
    }

    /** Recherche d'une place libre : d'abord localement, puis auprès des agences partenaires. */
    public ResultatRecherche chercherPlace(String codeVol, String classe, String preference) {
        ResultatRecherche res = new ResultatRecherche();
        Vol v = depot.vol(codeVol);
        if (v == null) throw new IllegalArgumentException("Vol inconnu");
        res.getTrace().add("① " + idAgence + " : recherche d'une place « " + classe + " » (" + preference + ") sur " + codeVol + " dans le quota local");
        String s = chercherLocal(codeVol, classe, preference);
        if (s != null) {
            remplir(res, s, idAgence, v);
            res.getTrace().add("② " + idAgence + " : place " + s + " disponible localement");
            return res;
        }
        res.getTrace().add("② " + idAgence + " : aucune place locale → interrogation des agences partenaires");
        int etape = 3;
        for (AgenceInfo a : reseau.partenaires()) {
            String num = String.valueOf((char) ('①' + etape - 1));
            Reponse r = reseau.envoyer(a.getId(), new Requete(TypeRequete.PAIR_CHERCHER_PLACE)
                    .avec("codeVol", codeVol).avec("classe", classe).avec("preference", preference));
            if (r == null) {
                res.getTrace().add(num + " " + a.getId() + " : agence injoignable (délai dépassé) — ignorée");
            } else if (r.getDonnees() == null) {
                res.getTrace().add(num + " " + a.getId() + " : aucune place correspondante");
            } else {
                String siege = r.getDonnees();
                remplir(res, siege, a.getId(), v);
                res.getTrace().add(num + " " + a.getId() + " : propose la place " + siege + " (trouvée)");
                res.getTrace().add("→ " + idAgence + " transmet la place au poste client ; à la confirmation, la réservation sera relayée à "
                        + a.getId() + ", propriétaire du siège");
                return res;
            }
            etape++;
        }
        res.getTrace().add("Échec : aucune place « " + classe + " » libre sur l'ensemble du réseau");
        return res;
    }

    private static void remplir(ResultatRecherche res, String siege, String agence, Vol v) {
        res.setSiege(siege);
        res.setAgence(agence);
        String classe = v.configuration().classeDuRang(ConfigurationCabine.rangDe(siege));
        res.setClasse(classe);
        res.setPrix(v.prixPour(classe));
    }

    public int nombreReservationsLocales() {
        verrou.readLock().lock();
        try { return depot.reservations().size(); } finally { verrou.readLock().unlock(); }
    }
}
