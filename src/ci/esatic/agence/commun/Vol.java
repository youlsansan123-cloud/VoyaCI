package ci.esatic.agence.commun;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;

/** Vol commercial au départ de l'aéroport unique (Abidjan Félix Houphouët-Boigny). */
public class Vol implements Serializable {
    private static final long serialVersionUID = 1L;

    private String code;
    private String origine;
    private String destination;
    private LocalDateTime depart;
    private LocalDateTime arrivee;
    private String typeAvion;
    private double prixEco;
    private double prixAffaires;
    private String statut;

    // Champs calculés par le serveur (vue consolidée sur toutes les agences)
    private int placesTotales;
    private int placesOccupees;

    public Vol() {}

    public Vol(String code, String origine, String destination, LocalDateTime depart,
               LocalDateTime arrivee, String typeAvion, double prixEco, double prixAffaires) {
        this.code = code;
        this.origine = origine;
        this.destination = destination;
        this.depart = depart;
        this.arrivee = arrivee;
        this.typeAvion = typeAvion;
        this.prixEco = prixEco;
        this.prixAffaires = prixAffaires;
        this.statut = "Programmé";
    }

    public long dureeMinutes() { return Duration.between(depart, arrivee).toMinutes(); }

    public ConfigurationCabine configuration() { return ConfigurationCabine.pour(typeAvion); }

    public double prixPour(String classe) {
        return Modeles.CLASSE_AFFAIRES.equals(classe) ? prixAffaires : prixEco;
    }

    public String libelleTrajet() {
        Aeroport o = Aeroport.parCode(origine), d = Aeroport.parCode(destination);
        return (o != null ? o.getVille() : origine) + " → " + (d != null ? d.getVille() : destination);
    }

    public String getCode() { return code; }
    public String getOrigine() { return origine; }
    public String getDestination() { return destination; }
    public LocalDateTime getDepart() { return depart; }
    public LocalDateTime getArrivee() { return arrivee; }
    public String getTypeAvion() { return typeAvion; }
    public double getPrixEco() { return prixEco; }
    public double getPrixAffaires() { return prixAffaires; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public int getPlacesTotales() { return placesTotales; }
    public void setPlacesTotales(int p) { this.placesTotales = p; }
    public int getPlacesOccupees() { return placesOccupees; }
    public void setPlacesOccupees(int p) { this.placesOccupees = p; }

    /** Copie superficielle utilisée pour enrichir les compteurs sans toucher l'original. */
    public Vol copie() {
        Vol v = new Vol(code, origine, destination, depart, arrivee, typeAvion, prixEco, prixAffaires);
        v.statut = statut;
        return v;
    }

    @Override public String toString() { return code + " — " + libelleTrajet(); }
}
