package ci.esatic.agence.commun;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Description d'une agence du réseau et de son état vu depuis une autre agence. */
public class AgenceInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String nom;
    private final String hote;
    private final int port;

    private boolean enLigne;
    private long latenceMs = -1;
    private int nbReservations = -1;
    private String derniereVerification = "—";

    public AgenceInfo(String id, String nom, String hote, int port) {
        this.id = id;
        this.nom = nom;
        this.hote = hote;
        this.port = port;
    }

    /** Réseau par défaut : trois agences partageant l'aéroport d'Abidjan. */
    public static List<AgenceInfo> reseauParDefaut() {
        List<AgenceInfo> l = new ArrayList<>();
        l.add(new AgenceInfo("PLT", "Agence Plateau", "localhost", 5001));
        l.add(new AgenceInfo("COC", "Agence Cocody", "localhost", 5002));
        l.add(new AgenceInfo("YAM", "Agence Yamoussoukro", "localhost", 5003));
        return l;
    }

    public AgenceInfo copie() {
        AgenceInfo a = new AgenceInfo(id, nom, hote, port);
        a.enLigne = enLigne;
        a.latenceMs = latenceMs;
        a.nbReservations = nbReservations;
        a.derniereVerification = derniereVerification;
        return a;
    }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getHote() { return hote; }
    public int getPort() { return port; }
    public boolean isEnLigne() { return enLigne; }
    public void setEnLigne(boolean e) { this.enLigne = e; }
    public long getLatenceMs() { return latenceMs; }
    public void setLatenceMs(long l) { this.latenceMs = l; }
    public int getNbReservations() { return nbReservations; }
    public void setNbReservations(int n) { this.nbReservations = n; }
    public String getDerniereVerification() { return derniereVerification; }
    public void setDerniereVerification(String d) { this.derniereVerification = d; }

    @Override public String toString() { return nom; }
}
