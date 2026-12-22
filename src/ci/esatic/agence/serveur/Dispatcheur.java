package ci.esatic.agence.serveur;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.Indisponibilite;
import ci.esatic.agence.commun.Modeles;
import ci.esatic.agence.commun.OccupationSiege;
import ci.esatic.agence.commun.PlanDeVol;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.ResultatPlanning;
import ci.esatic.agence.commun.ResultatRecherche;
import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Utilisateur;
import ci.esatic.agence.commun.Vol;
import ci.esatic.agence.serveur.ServiceAuthentification.Session;
import ci.esatic.agence.serveur.donnees.ErreurDepot;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Aiguillage des requêtes reçues vers les services métier. Toute exception est convertie en
 * réponse d'erreur lisible : une requête erronée ne fait jamais tomber le serveur.
 */
public class Dispatcheur {

    /** Requêtes traitées par l'agence coordinatrice (plans de vol et planning des équipages). */
    private static final Set<TypeRequete> COORDINATION = EnumSet.of(TypeRequete.PLAN_DE_VOL, TypeRequete.LISTE_PLANS,
            TypeRequete.MAJ_PLAN_DE_VOL, TypeRequete.ACCEPTER_PLAN, TypeRequete.OPTIMISER_PLANNING,
            TypeRequete.APPLIQUER_PLANNING);

    private final ServeurAgence serveur;

    public Dispatcheur(ServeurAgence serveur) { this.serveur = serveur; }

    public Reponse traiter(Requete req, String adresse) {
        try {
            if (req.getVersion() != Modeles.VERSION_PROTOCOLE)
                return Reponse.erreur("Version de protocole incompatible (" + req.getVersion() + ")");
            if (req.getType().name().startsWith("PAIR_")) return traiterPair(req);
            return traiterClient(req, adresse);
        } catch (SecurityException e) {
            serveur.journal().alerte("Accès refusé : " + e.getMessage());
            return Reponse.erreur(e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Reponse.erreur(e.getMessage());
        } catch (ErreurDepot e) {
            serveur.journal().erreur(e.getMessage());
            return Reponse.erreur("Erreur de base de données. L'opération a été annulée.");
        } catch (RuntimeException e) {
            serveur.journal().erreur("Erreur inattendue : " + e);
            return Reponse.erreur("Erreur interne du serveur : " + e.getMessage());
        }
    }

    private boolean cleValide(Requete req) { return Modeles.CLE_RESEAU.equals(req.texte("cleReseau")); }

    // ============================================================ postes clients
    private Reponse traiterClient(Requete req, String adresse) {
        ServiceAuthentification auth = serveur.auth();
        ServiceReservation res = serveur.reservations();
        ReseauAgences reseau = serveur.reseau();

        if (req.getType() == TypeRequete.PING) return Reponse.ok("pong", null);
        if (req.getType() == TypeRequete.CONNEXION) {
            Utilisateur u = auth.verifier(req.texte("login"), req.texte("motDePasse"));
            if (u == null) {
                serveur.journal().alerte("Échec de connexion pour « " + req.texte("login") + " » depuis " + adresse);
                return Reponse.erreur("Identifiant ou mot de passe incorrect.");
            }
            Session s = auth.ouvrir(u, adresse);
            serveur.journal().info("Connexion de " + u.getLogin() + " (" + u.getRole() + ") depuis " + adresse);
            Map<String, Object> d = new HashMap<>();
            d.put("jeton", s.getJeton());
            d.put("utilisateur", s.getUtilisateur());
            d.put("agence", reseau.locale().copie());
            d.put("reseau", reseau.etat());
            d.put("coordinatrice", reseau.coordinatrice());
            return Reponse.ok("Bienvenue " + u.getNomComplet(), d);
        }

        // Session : jeton d'un poste client, ou requête relayée par une agence partenaire
        Session s;
        if (req.texte("relaisLogin") != null && cleValide(req)) {
            s = auth.sessionRelais(req.texte("relaisLogin"), req.texte("agenceEmettrice"));
        } else {
            s = auth.session(req.getJeton());
        }
        if (s == null) return Reponse.erreur("Session expirée ou invalide : veuillez vous reconnecter.");

        if (COORDINATION.contains(req.getType()) && !reseau.estCoordinatrice()) {
            Requete relais = new Requete(req.getType());
            relais.getParametres().putAll(req.getParametres());
            relais.avec("relaisLogin", s.getUtilisateur().getLogin());
            Reponse r = reseau.envoyer(reseau.coordinatrice(), relais);
            return r != null ? r : Reponse.erreur("Agence coordinatrice injoignable : plans de vol temporairement indisponibles.");
        }

        Utilisateur u = s.getUtilisateur();
        switch (req.getType()) {
            case DECONNEXION:
                auth.fermer(req.getJeton());
                serveur.journal().info("Déconnexion de " + u.getLogin());
                return Reponse.ok(null);
            case LISTE_VOLS:
                return Reponse.ok(res.volsAvecRemplissage());
            case OCCUPATION_VOL:
                // « réservé par moi » n'a de sens que pour un client
                return Reponse.ok(res.occupationConsolidee(req.texte("codeVol"),
                        u.getRole() == Role.CLIENT ? u.getLogin() : null));
            case CREER_RESERVATION: {
                Reservation r = res.creer(req, s);
                return Reponse.ok("Réservation " + r.getId() + " enregistrée (siège " + r.getSiege() + ").", r);
            }
            case MODIFIER_RESERVATION: {
                Reservation r = res.modifier(req, s);
                return Reponse.ok("Réservation " + r.getId() + " modifiée.", r);
            }
            case SUPPRIMER_RESERVATION:
                res.supprimer(req.texte("id"), s);
                return Reponse.ok("Réservation " + req.texte("id") + " supprimée.", null);
            case LISTE_RESERVATIONS:
                return Reponse.ok(res.lister(s));
            case INFOS_PASSAGER: {
                Utilisateur ident = auth.verifier(req.texte("login"), req.texte("motDePasse"));
                if (ident == null) {
                    serveur.journal().alerte("Authentification refusée pour l'accès aux données passager ("
                            + req.texte("codeVol") + "/" + req.texte("siege") + ")");
                    return Reponse.erreur("Authentification échouée : identifiant ou mot de passe incorrect.");
                }
                return Reponse.ok(res.infosPassager(req.texte("codeVol"), req.texte("siege"), ident.versionPublique()));
            }
            case CHERCHER_PLACE_LIBRE: {
                ResultatRecherche r = res.chercherPlace(req.texte("codeVol"), req.texte("classe"), req.texte("preference"));
                return Reponse.ok(r);
            }
            case PLAN_DE_VOL:
                exigerRole(u, Role.AGENT, Role.PILOTE);
                return Reponse.ok(serveur.plans().planDuVol(req.texte("codeVol")));
            case LISTE_PLANS:
                return Reponse.ok(serveur.plans().plans(s));
            case MAJ_PLAN_DE_VOL:
                return Reponse.ok("Plan de vol mis à jour.", serveur.plans().mettreAJour(req.texte("codeVol"),
                        (Integer) req.get("niveauVol"), req.texte("commandant"), req.texte("copilote"),
                        req.texte("remarques"), s));
            case ACCEPTER_PLAN:
                return Reponse.ok("Plan de vol accepté.", serveur.plans().accepter(req.texte("codeVol"), s));
            case LISTE_PILOTES:
                exigerRole(u, Role.AGENT, Role.PILOTE);
                return Reponse.ok(serveur.depot().pilotes());
            case LISTE_INDISPONIBILITES:
                exigerRole(u, Role.AGENT);
                return Reponse.ok(indisponibilitesReseau(new ArrayList<>()));
            case AJOUTER_INDISPONIBILITE: {
                exigerRole(u, Role.AGENT);
                LocalDate debut = (LocalDate) req.get("debut"), fin = (LocalDate) req.get("fin");
                if (debut == null || fin == null || fin.isBefore(debut))
                    throw new IllegalArgumentException("Période invalide : la date de fin doit suivre la date de début.");
                String id = serveur.depot().prochainIdentifiant("IND-" + serveur.id());
                Indisponibilite i = new Indisponibilite(id, req.texte("matricule"), debut, fin, req.texte("motif"), serveur.id());
                serveur.depot().insererIndisponibilite(i);
                serveur.journal().info("Indisponibilité " + id + " ajoutée pour " + i.getMatricule());
                return Reponse.ok("Indisponibilité enregistrée.", i);
            }
            case SUPPRIMER_INDISPONIBILITE:
                exigerRole(u, Role.AGENT);
                if (!req.texte("id").startsWith("IND-" + serveur.id()))
                    throw new IllegalStateException("Cette indisponibilité a été déclarée dans une autre agence.");
                serveur.depot().supprimerIndisponibilite(req.texte("id"));
                return Reponse.ok("Indisponibilité supprimée.", null);
            case OPTIMISER_PLANNING: {
                exigerRole(u, Role.AGENT);
                List<String> consultees = new ArrayList<>();
                boolean partenaires = !Boolean.FALSE.equals(req.get("consulterPartenaires"));
                List<Indisponibilite> indispos = partenaires ? indisponibilitesReseau(consultees) : localIndispos(consultees);
                List<Vol> vols = serveur.depot().vols();
                ResultatPlanning r = new OptimiseurPlanning().optimiser(vols, serveur.depot().pilotes(), indispos);
                r.getAgencesConsultees().addAll(consultees);
                serveur.journal().info("Optimisation du planning : " + r.getAffectations().size() + " vols couverts en "
                        + r.getDureeCalculMs() + " ms (" + r.getNoeudsExplores() + " nœuds)");
                return Reponse.ok(r);
            }
            case APPLIQUER_PLANNING: {
                exigerRole(u, Role.AGENT);
                ResultatPlanning r = (ResultatPlanning) req.get("planning");
                for (ResultatPlanning.Affectation a : r.getAffectations()) {
                    PlanDeVol p = serveur.plans().mettreAJour(a.getCodeVol(), null, a.getCommandant(), a.getCopilote(), null, s);
                    if (PlanDeVol.ACCEPTE.equals(p.getStatut())) continue;
                }
                return Reponse.ok(r.getAffectations().size() + " plans de vol mis à jour et proposés aux équipages.", null);
            }
            case ETAT_RESEAU:
                reseau.majNbReservations(serveur.id(), res.nombreReservationsLocales());
                reseau.verifierTous();
                return Reponse.ok(reseau.etat());
            case TABLEAU_DE_BORD:
                exigerRole(u, Role.AGENT);
                return Reponse.ok(tableauDeBord());
            default:
                return Reponse.erreur("Requête non prise en charge : " + req.getType());
        }
    }

    private static void exigerRole(Utilisateur u, Role... roles) {
        for (Role r : roles) if (u.getRole() == r) return;
        throw new SecurityException("Accès refusé pour le rôle « " + u.getRole().getLibelle() + " ».");
    }

    private List<Indisponibilite> localIndispos(List<String> consultees) {
        consultees.add(serveur.id() + " (locale)");
        return serveur.depot().indisponibilites();
    }

    /** Indisponibilités locales + celles déclarées dans les agences partenaires joignables. */
    private List<Indisponibilite> indisponibilitesReseau(List<String> consultees) {
        List<Indisponibilite> l = new ArrayList<>(localIndispos(consultees));
        for (AgenceInfo a : serveur.reseau().partenaires()) {
            Reponse r = serveur.reseau().envoyer(a.getId(), new Requete(TypeRequete.PAIR_INDISPONIBILITES));
            if (r != null && r.isSucces()) {
                l.addAll(r.<List<Indisponibilite>>getDonnees());
                consultees.add(a.getId());
            } else {
                consultees.add(a.getId() + " (injoignable)");
            }
        }
        return l;
    }

    private ResultatRecherche.TableauDeBord tableauDeBord() {
        ResultatRecherche.TableauDeBord t = new ResultatRecherche.TableauDeBord();
        List<Vol> vols = serveur.reservations().volsAvecRemplissage();
        t.nbVols = vols.size();
        for (Vol v : vols) {
            t.placesTotales += v.getPlacesTotales();
            t.placesOccupees += v.getPlacesOccupees();
            t.tauxRemplissageParVol.put(v.getCode(), Math.round(100f * v.getPlacesOccupees() / v.getPlacesTotales()));
        }
        t.nbReservationsReseau = t.placesOccupees;
        List<Reservation> locales = serveur.reservations().reservationsLocales(null);
        t.nbReservationsLocales = locales.size();
        for (Reservation r : locales) t.chiffreAffairesLocal += r.getPrix();
        serveur.reseau().verifierTous();
        for (AgenceInfo a : serveur.reseau().etat()) {
            t.agencesTotal++;
            if (a.isEnLigne()) t.agencesEnLigne++;
        }
        if (serveur.reseau().estCoordinatrice()) {
            for (PlanDeVol p : serveur.depot().plansDeVol()) {
                t.plansTotal++;
                if (PlanDeVol.ACCEPTE.equals(p.getStatut())) t.plansAcceptes++;
            }
        }
        t.dernieresOperations.addAll(serveur.reservations().dernieresOperations());
        return t;
    }

    // ============================================================ inter-agences
    private Reponse traiterPair(Requete req) {
        if (!cleValide(req)) {
            serveur.journal().alerte("Requête inter-agences rejetée : clé réseau invalide");
            return Reponse.erreur("Clé réseau invalide");
        }
        ServiceReservation res = serveur.reservations();
        String emettrice = req.texte("agenceEmettrice");
        switch (req.getType()) {
            case PAIR_PING:
                return Reponse.ok(res.nombreReservationsLocales());
            case PAIR_OCCUPATION: {
                List<OccupationSiege> l = res.occupationLocale(req.texte("codeVol"), req.texte("login"));
                return Reponse.ok(l);
            }
            case PAIR_RESERVER: {
                Vol v = serveur.depot().vol(req.texte("codeVol"));
                if (v == null) return Reponse.erreur("Vol inconnu");
                serveur.journal().info("Réservation relayée par " + emettrice + " pour le siège " + req.texte("siege"));
                return Reponse.ok(res.creerLocal(req, v, req.texte("siege").toUpperCase(), req.texte("creePar")));
            }
            case PAIR_MODIFIER: {
                Session s = serveur.auth().sessionRelais(req.texte("relaisLogin"), emettrice);
                if (s == null) return Reponse.erreur("Session relais invalide.");
                serveur.journal().info("Modification relayée par " + emettrice + " pour " + req.texte("id"));
                return Reponse.ok(res.modifier(req, s));
            }
            case PAIR_SUPPRIMER: {
                Session s = serveur.auth().sessionRelais(req.texte("relaisLogin"), emettrice);
                if (s == null) return Reponse.erreur("Session relais invalide.");
                serveur.journal().info("Suppression relayée par " + emettrice + " pour " + req.texte("id"));
                res.supprimer(req.texte("id"), s);
                return Reponse.ok(null);
            }
            case PAIR_CHERCHER_PLACE: {
                String s = res.chercherLocal(req.texte("codeVol"), req.texte("classe"), req.texte("preference"));
                serveur.journal().info("Recherche de place demandée par " + emettrice + " → " + (s == null ? "aucune" : s));
                return Reponse.ok(s);
            }
            case PAIR_INFOS_PASSAGER:
                return Reponse.ok(res.reservationDuSiege(req.texte("codeVol"), req.texte("siege")));
            case PAIR_RESERVATIONS_UTILISATEUR:
                return Reponse.ok(res.reservationsLocales(req.texte("login")));
            case PAIR_INDISPONIBILITES:
                return Reponse.ok(serveur.depot().indisponibilites());
            default:
                return Reponse.erreur("Requête inter-agences inconnue");
        }
    }
}
