package ci.esatic.agence.serveur.donnees;

import ci.esatic.agence.commun.Indisponibilite;
import ci.esatic.agence.commun.Pilote;
import ci.esatic.agence.commun.PlanDeVol;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.Utilisateur;
import ci.esatic.agence.commun.Vol;

import java.util.List;

/**
 * Interface d'accès aux données (DAO) d'une agence. Deux implémentations existent :
 * {@link DepotJdbc} (SQLite via JDBC) et {@link DepotFichier} (repli par fichier sérialisé).
 */
public interface Depot {
    String description();
    boolean estVide();

    List<Vol> vols();
    Vol vol(String code);
    void insererVol(Vol v);

    List<Reservation> reservations();
    List<Reservation> reservationsDuVol(String codeVol);
    Reservation reservation(String id);
    Reservation reservationDuSiege(String codeVol, String siege);
    void insererReservation(Reservation r);
    void modifierReservation(Reservation r);
    void supprimerReservation(String id);

    String prochainIdentifiant(String prefixe);

    Utilisateur utilisateur(String login);
    void insererUtilisateur(Utilisateur u);

    List<Pilote> pilotes();
    void insererPilote(Pilote p);

    List<Indisponibilite> indisponibilites();
    void insererIndisponibilite(Indisponibilite i);
    void supprimerIndisponibilite(String id);

    PlanDeVol planDeVol(String codeVol);
    List<PlanDeVol> plansDeVol();
    void enregistrerPlanDeVol(PlanDeVol p);

    void fermer();
}
