package ci.esatic.agence.commun;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Plan de vol remis à l'équipage : route, niveau de croisière, carburant, équipage. */
public class PlanDeVol implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Point de la route (aéroport ou point de report). */
    public static class PointRoute implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String nom;
        private final double latitude;
        private final double longitude;
        private final boolean aeroport;

        public PointRoute(String nom, double latitude, double longitude, boolean aeroport) {
            this.nom = nom;
            this.latitude = latitude;
            this.longitude = longitude;
            this.aeroport = aeroport;
        }

        public String getNom() { return nom; }
        public double getLatitude() { return latitude; }
        public double getLongitude() { return longitude; }
        public boolean isAeroport() { return aeroport; }
    }

    public static final String BROUILLON = "Brouillon";
    public static final String PROPOSE = "Proposé à l'équipage";
    public static final String ACCEPTE = "Accepté par le commandant";

    private String codeVol;
    private String commandant;
    private String copilote;
    private List<PointRoute> route = new ArrayList<>();
    private int niveauVol;
    private int distanceKm;
    private int dureeMinutes;
    private int carburantKg;
    private String statut = BROUILLON;
    private String remarques = "";
    private LocalDateTime dateMaj;

    public PlanDeVol() {}

    public PlanDeVol(String codeVol) { this.codeVol = codeVol; }

    public String getCodeVol() { return codeVol; }
    public String getCommandant() { return commandant; }
    public void setCommandant(String c) { this.commandant = c; }
    public String getCopilote() { return copilote; }
    public void setCopilote(String c) { this.copilote = c; }
    public List<PointRoute> getRoute() { return route; }
    public void setRoute(List<PointRoute> r) { this.route = r; }
    public int getNiveauVol() { return niveauVol; }
    public void setNiveauVol(int n) { this.niveauVol = n; }
    public int getDistanceKm() { return distanceKm; }
    public void setDistanceKm(int d) { this.distanceKm = d; }
    public int getDureeMinutes() { return dureeMinutes; }
    public void setDureeMinutes(int d) { this.dureeMinutes = d; }
    public int getCarburantKg() { return carburantKg; }
    public void setCarburantKg(int c) { this.carburantKg = c; }
    public String getStatut() { return statut; }
    public void setStatut(String s) { this.statut = s; }
    public String getRemarques() { return remarques; }
    public void setRemarques(String r) { this.remarques = r; }
    public LocalDateTime getDateMaj() { return dateMaj; }
    public void setDateMaj(LocalDateTime d) { this.dateMaj = d; }
}
