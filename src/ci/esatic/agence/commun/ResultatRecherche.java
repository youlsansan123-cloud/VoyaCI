package ci.esatic.agence.commun;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Résultat d'une recherche distribuée de place libre, avec la trace des échanges
 * entre agences (utile pour la démonstration du protocole).
 */
public class ResultatRecherche implements Serializable {
    private static final long serialVersionUID = 1L;

    private String siege;
    private String agence;
    private String classe;
    private double prix;
    private final List<String> trace = new ArrayList<>();

    public boolean trouve() { return siege != null; }

    public String getSiege() { return siege; }
    public void setSiege(String s) { this.siege = s; }
    public String getAgence() { return agence; }
    public void setAgence(String a) { this.agence = a; }
    public String getClasse() { return classe; }
    public void setClasse(String c) { this.classe = c; }
    public double getPrix() { return prix; }
    public void setPrix(double p) { this.prix = p; }
    public List<String> getTrace() { return trace; }

    /** Statistiques affichées sur le tableau de bord du personnel. */
    public static class TableauDeBord implements Serializable {
        private static final long serialVersionUID = 1L;
        public int nbVols;
        public int nbReservationsLocales;
        public int nbReservationsReseau;
        public int placesTotales;
        public int placesOccupees;
        public double chiffreAffairesLocal;
        public int agencesEnLigne;
        public int agencesTotal;
        public int plansAcceptes;
        public int plansTotal;
        public final Map<String, Integer> tauxRemplissageParVol = new LinkedHashMap<>();
        public final List<String> dernieresOperations = new ArrayList<>();
    }
}
