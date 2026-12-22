package ci.esatic.agence.serveur;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.Modeles;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Communication entre serveurs d'agences. Chaque requête inter-agences ouvre une socket courte
 * avec délais de connexion et de lecture bornés : une agence en panne ne bloque jamais les autres
 * (tolérance aux pannes). Un battement de cœur périodique met à jour l'état de chaque partenaire.
 */
public class ReseauAgences {

    private static final int DELAI_CONNEXION_MS = 1200;
    private static final int DELAI_LECTURE_MS = 4000;

    private final String idLocal;
    private final List<AgenceInfo> agences;
    private final Map<String, AgenceInfo> etats = new LinkedHashMap<>();
    private final Journal journal;
    private ScheduledExecutorService battement;

    public ReseauAgences(String idLocal, List<AgenceInfo> agences, Journal journal) {
        this.idLocal = idLocal;
        this.agences = agences;
        this.journal = journal;
        for (AgenceInfo a : agences) etats.put(a.getId(), a.copie());
        etats.get(idLocal).setEnLigne(true);
    }

    public List<AgenceInfo> toutes() { return agences; }

    public AgenceInfo locale() { return etats.get(idLocal); }

    /** Agence coordinatrice (première du réseau) : gère plans de vol et planning des pilotes. */
    public String coordinatrice() { return agences.get(0).getId(); }

    public boolean estCoordinatrice() { return coordinatrice().equals(idLocal); }

    public List<AgenceInfo> partenaires() {
        List<AgenceInfo> l = new ArrayList<>();
        for (AgenceInfo a : agences) if (!a.getId().equals(idLocal)) l.add(a);
        return l;
    }

    public AgenceInfo info(String id) {
        for (AgenceInfo a : agences) if (a.getId().equals(id)) return a;
        return null;
    }

    /**
     * Envoie une requête à une agence partenaire. Renvoie null si l'agence est injoignable.
     */
    public Reponse envoyer(String idAgence, Requete requete) {
        AgenceInfo a = info(idAgence);
        if (a == null) return null;
        requete.avec("cleReseau", Modeles.CLE_RESEAU).avec("agenceEmettrice", idLocal);
        long t0 = System.nanoTime();
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(a.getHote(), a.getPort()), DELAI_CONNEXION_MS);
            s.setSoTimeout(DELAI_LECTURE_MS);
            ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(s.getInputStream());
            out.writeObject(requete);
            out.flush();
            Reponse r = (Reponse) in.readObject();
            marquer(idAgence, true, (System.nanoTime() - t0) / 1_000_000);
            return r;
        } catch (IOException | ClassNotFoundException e) {
            boolean etaitEnLigne;
            synchronized (etats) { etaitEnLigne = etats.get(idAgence).isEnLigne(); }
            if (etaitEnLigne) journal.alerte("Agence " + idAgence + " injoignable (" + e.getClass().getSimpleName() + ") — passage en mode dégradé");
            marquer(idAgence, false, -1);
            return null;
        }
    }

    private void marquer(String id, boolean enLigne, long latence) {
        synchronized (etats) {
            AgenceInfo e = etats.get(id);
            if (!e.isEnLigne() && enLigne) journal.info("Agence " + id + " de nouveau joignable");
            e.setEnLigne(enLigne);
            e.setLatenceMs(latence);
            e.setDerniereVerification(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        }
    }

    public void majNbReservations(String id, int n) {
        synchronized (etats) { etats.get(id).setNbReservations(n); }
    }

    public boolean enLigne(String id) {
        synchronized (etats) { return etats.get(id).isEnLigne(); }
    }

    /** Copie de l'état du réseau (pour l'écran « Réseau d'agences »). */
    public List<AgenceInfo> etat() {
        List<AgenceInfo> l = new ArrayList<>();
        synchronized (etats) { for (AgenceInfo a : etats.values()) l.add(a.copie()); }
        return l;
    }

    /** Démarre le battement de cœur (PAIR_PING toutes les 5 secondes). */
    public void demarrerBattement() {
        battement = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "battement-" + idLocal);
            t.setDaemon(true);
            return t;
        });
        battement.scheduleWithFixedDelay(this::verifierTous, 1, 5, TimeUnit.SECONDS);
    }

    public void verifierTous() {
        for (AgenceInfo a : partenaires()) {
            Reponse r = envoyer(a.getId(), new Requete(TypeRequete.PAIR_PING));
            if (r != null && r.isSucces() && r.getDonnees() instanceof Integer) {
                majNbReservations(a.getId(), r.getDonnees());
            }
        }
    }

    public void arreter() { if (battement != null) battement.shutdownNow(); }
}
