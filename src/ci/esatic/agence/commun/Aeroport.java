package ci.esatic.agence.commun;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Aéroport du référentiel (code IATA, ville, coordonnées géographiques). */
public class Aeroport implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String code;
    private final String ville;
    private final String pays;
    private final double latitude;
    private final double longitude;

    public Aeroport(String code, String ville, String pays, double latitude, double longitude) {
        this.code = code;
        this.ville = ville;
        this.pays = pays;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    private static final Map<String, Aeroport> REFERENTIEL = new LinkedHashMap<>();

    static {
        ajouter(new Aeroport("ABJ", "Abidjan", "Côte d'Ivoire", 5.2614, -3.9263));
        ajouter(new Aeroport("DKR", "Dakar", "Sénégal", 14.6700, -17.0733));
        ajouter(new Aeroport("ACC", "Accra", "Ghana", 5.6052, -0.1668));
        ajouter(new Aeroport("LOS", "Lagos", "Nigeria", 6.5774, 3.3212));
        ajouter(new Aeroport("OUA", "Ouagadougou", "Burkina Faso", 12.3532, -1.5124));
        ajouter(new Aeroport("BKO", "Bamako", "Mali", 12.5335, -7.9499));
        ajouter(new Aeroport("LFW", "Lomé", "Togo", 6.1656, 1.2545));
        ajouter(new Aeroport("COO", "Cotonou", "Bénin", 6.3572, 2.3844));
        ajouter(new Aeroport("CMN", "Casablanca", "Maroc", 33.3675, -7.5898));
        ajouter(new Aeroport("CDG", "Paris", "France", 49.0097, 2.5479));
        ajouter(new Aeroport("DLA", "Douala", "Cameroun", 4.0061, 9.7195));
        ajouter(new Aeroport("CKY", "Conakry", "Guinée", 9.5769, -13.6120));
    }

    private static void ajouter(Aeroport a) { REFERENTIEL.put(a.code, a); }

    public static Aeroport parCode(String code) { return REFERENTIEL.get(code); }

    public static Map<String, Aeroport> tous() { return Collections.unmodifiableMap(REFERENTIEL); }

    public String getCode() { return code; }
    public String getVille() { return ville; }
    public String getPays() { return pays; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }

    @Override public String toString() { return ville + " (" + code + ")"; }
}
