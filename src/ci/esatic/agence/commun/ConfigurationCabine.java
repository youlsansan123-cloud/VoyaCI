package ci.esatic.agence.commun;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Description de la composition d'un avion : nombre de rangs par classe et disposition
 * des sièges. Le caractère '|' symbolise une allée dans une disposition (ex. "ABC|DEF").
 */
public class ConfigurationCabine implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String typeAvion;
    private final int rangsAffaires;
    private final int rangsEco;
    private final String dispositionAffaires;
    private final String dispositionEco;
    private final int vitesseCroisiereKmh;
    private final int consommationKgH;

    public ConfigurationCabine(String typeAvion, int rangsAffaires, int rangsEco,
                               String dispositionAffaires, String dispositionEco,
                               int vitesseCroisiereKmh, int consommationKgH) {
        this.typeAvion = typeAvion;
        this.rangsAffaires = rangsAffaires;
        this.rangsEco = rangsEco;
        this.dispositionAffaires = dispositionAffaires;
        this.dispositionEco = dispositionEco;
        this.vitesseCroisiereKmh = vitesseCroisiereKmh;
        this.consommationKgH = consommationKgH;
    }

    /** Fabrique : renvoie la configuration standard d'un type d'appareil. */
    public static ConfigurationCabine pour(String type) {
        switch (type) {
            case "A330-300":
                return new ConfigurationCabine(type, 5, 26, "AC|DG|HK", "ABC|DEFG|HJK", 870, 5600);
            case "B737-800":
                return new ConfigurationCabine(type, 2, 26, "AC|DF", "ABC|DEF", 840, 2500);
            case "A320neo":
            default:
                return new ConfigurationCabine("A320neo", 3, 25, "AC|DF", "ABC|DEF", 830, 2300);
        }
    }

    public int totalRangs() { return rangsAffaires + rangsEco; }

    public boolean estAffaires(int rang) { return rang <= rangsAffaires; }

    public String dispositionDuRang(int rang) { return estAffaires(rang) ? dispositionAffaires : dispositionEco; }

    public String classeDuRang(int rang) { return estAffaires(rang) ? Modeles.CLASSE_AFFAIRES : Modeles.CLASSE_ECO; }

    /** Liste ordonnée de tous les sièges de l'appareil (ex. 1A, 1C, ..., 28F). */
    public List<String> tousLesSieges() {
        List<String> res = new ArrayList<>();
        for (int r = 1; r <= totalRangs(); r++) {
            for (char c : dispositionDuRang(r).toCharArray()) {
                if (c != '|') res.add(r + String.valueOf(c));
            }
        }
        return res;
    }

    public int nombreSieges() { return tousLesSieges().size(); }

    public static int rangDe(String siege) {
        return Integer.parseInt(siege.replaceAll("[^0-9]", ""));
    }

    public static char lettreDe(String siege) {
        return siege.charAt(siege.length() - 1);
    }

    /** Vrai si le siège est côté hublot (première ou dernière lettre de la disposition). */
    public boolean estHublot(String siege) {
        String d = dispositionDuRang(rangDe(siege)).replace("|", "");
        char l = lettreDe(siege);
        return d.charAt(0) == l || d.charAt(d.length() - 1) == l;
    }

    /** Vrai si le siège est adjacent à une allée. */
    public boolean estCouloir(String siege) {
        String d = dispositionDuRang(rangDe(siege));
        char l = lettreDe(siege);
        int i = d.indexOf(l);
        return (i > 0 && d.charAt(i - 1) == '|') || (i < d.length() - 1 && d.charAt(i + 1) == '|');
    }

    public boolean siegeExiste(String siege) { return tousLesSieges().contains(siege); }

    public String getTypeAvion() { return typeAvion; }
    public int getRangsAffaires() { return rangsAffaires; }
    public int getRangsEco() { return rangsEco; }
    public String getDispositionAffaires() { return dispositionAffaires; }
    public String getDispositionEco() { return dispositionEco; }
    public int getVitesseCroisiereKmh() { return vitesseCroisiereKmh; }
    public int getConsommationKgH() { return consommationKgH; }
}
