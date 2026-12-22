package ci.esatic.agence.serveur.donnees;

import ci.esatic.agence.commun.Indisponibilite;
import ci.esatic.agence.commun.Pilote;
import ci.esatic.agence.commun.PlanDeVol;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.Utilisateur;
import ci.esatic.agence.commun.Vol;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implémentation de repli du {@link Depot} par sérialisation Java dans un fichier {@code .dat}
 * lorsque le pilote JDBC SQLite est absent.
 */
public class DepotFichier implements Depot {

    private static class Contenu implements Serializable {
        private static final long serialVersionUID = 1L;
        Map<String, Vol> vols = new LinkedHashMap<>();
        Map<String, Reservation> reservations = new LinkedHashMap<>();
        Map<String, String[]> utilisateurs = new LinkedHashMap<>();
        Map<String, Utilisateur> profils = new LinkedHashMap<>();
        Map<String, Pilote> pilotes = new LinkedHashMap<>();
        Map<String, Indisponibilite> indisponibilites = new LinkedHashMap<>();
        Map<String, PlanDeVol> plans = new LinkedHashMap<>();
        Map<String, Integer> compteurs = new HashMap<>();
    }

    private final File fichier;
    private Contenu c = new Contenu();

    public DepotFichier(File fichier) {
        this.fichier = fichier;
        if (fichier.exists()) {
            try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(fichier))) {
                this.c = (Contenu) in.readObject();
            } catch (IOException | ClassNotFoundException e) {
                this.c = new Contenu();
            }
        }
    }

    private void sauver() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(fichier))) {
            out.writeObject(c);
        } catch (IOException e) {
            throw new ErreurDepot(e);
        }
    }

    @Override public String description() { return "Fichier — " + fichier.getName(); }

    @Override public synchronized boolean estVide() { return c.vols.isEmpty(); }

    @Override public synchronized List<Vol> vols() {
        List<Vol> l = new ArrayList<>(c.vols.values());
        l.sort(Comparator.comparing(Vol::getDepart));
        return l;
    }

    @Override public synchronized Vol vol(String code) { return c.vols.get(code); }

    @Override public synchronized void insererVol(Vol v) {
        c.vols.put(v.getCode(), v);
        sauver();
    }

    @Override public synchronized List<Reservation> reservations() {
        List<Reservation> l = new ArrayList<>(c.reservations.values());
        l.sort(Comparator.comparing(Reservation::getDateCreation).reversed());
        return l;
    }

    @Override public synchronized List<Reservation> reservationsDuVol(String codeVol) {
        List<Reservation> l = new ArrayList<>();
        for (Reservation r : c.reservations.values()) {
            if (r.getCodeVol().equals(codeVol)) l.add(r);
        }
        return l;
    }

    @Override public synchronized Reservation reservation(String id) { return c.reservations.get(id); }

    @Override public synchronized Reservation reservationDuSiege(String codeVol, String siege) {
        for (Reservation r : c.reservations.values()) {
            if (r.getCodeVol().equals(codeVol) && r.getSiege().equals(siege)) return r;
        }
        return null;
    }

    @Override public synchronized void insererReservation(Reservation r) {
        if (reservationDuSiege(r.getCodeVol(), r.getSiege()) != null) {
            throw new ErreurDepot("Contrainte d'unicité violée : siège " + r.getSiege() + " déjà réservé");
        }
        c.reservations.put(r.getId(), r);
        sauver();
    }

    @Override public synchronized void modifierReservation(Reservation r) {
        c.reservations.put(r.getId(), r);
        sauver();
    }

    @Override public synchronized void supprimerReservation(String id) {
        c.reservations.remove(id);
        sauver();
    }

    @Override public synchronized String prochainIdentifiant(String prefixe) {
        int val = c.compteurs.merge(prefixe, 1, Integer::sum);
        sauver();
        return String.format("%s-%04d", prefixe, val);
    }

    @Override public synchronized Utilisateur utilisateur(String login) {
        Utilisateur u = c.profils.get(login);
        if (u == null) return null;
        Utilisateur copie = u.versionPublique();
        String[] secret = c.utilisateurs.get(login);
        copie.setEmpreinteMdp(secret[0]);
        copie.setSel(secret[1]);
        return copie;
    }

    @Override public synchronized void insererUtilisateur(Utilisateur u) {
        c.profils.put(u.getLogin(), u.versionPublique());
        c.utilisateurs.put(u.getLogin(), new String[]{u.getEmpreinteMdp(), u.getSel()});
        sauver();
    }

    @Override public synchronized List<Pilote> pilotes() { return new ArrayList<>(c.pilotes.values()); }

    @Override public synchronized void insererPilote(Pilote p) {
        c.pilotes.put(p.getMatricule(), p);
        sauver();
    }

    @Override public synchronized List<Indisponibilite> indisponibilites() {
        List<Indisponibilite> l = new ArrayList<>(c.indisponibilites.values());
        l.sort(Comparator.comparing(Indisponibilite::getDebut));
        return l;
    }

    @Override public synchronized void insererIndisponibilite(Indisponibilite i) {
        c.indisponibilites.put(i.getId(), i);
        sauver();
    }

    @Override public synchronized void supprimerIndisponibilite(String id) {
        c.indisponibilites.remove(id);
        sauver();
    }

    @Override public synchronized PlanDeVol planDeVol(String codeVol) { return c.plans.get(codeVol); }

    @Override public synchronized List<PlanDeVol> plansDeVol() { return new ArrayList<>(c.plans.values()); }

    @Override public synchronized void enregistrerPlanDeVol(PlanDeVol p) {
        c.plans.put(p.getCodeVol(), p);
        sauver();
    }

    @Override public void fermer() { }
}
