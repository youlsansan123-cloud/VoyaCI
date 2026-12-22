package ci.esatic.agence.commun;

import java.io.Serializable;

/**
 * État d'un siège tel qu'il est envoyé au client pour dessiner le plan de cabine.
 * Ne contient aucune donnée personnelle : celles-ci exigent une authentification.
 */
public class OccupationSiege implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Etat { LIBRE, OCCUPE, HORS_LIGNE }

    private final String siege;
    private final Etat etat;
    private final String agenceProprietaire;
    private final String classe;
    private final boolean reserveParMoi;

    public OccupationSiege(String siege, Etat etat, String agenceProprietaire, String classe,
                           boolean reserveParMoi) {
        this.siege = siege;
        this.etat = etat;
        this.agenceProprietaire = agenceProprietaire;
        this.classe = classe;
        this.reserveParMoi = reserveParMoi;
    }

    public String getSiege() { return siege; }
    public Etat getEtat() { return etat; }
    public String getAgenceProprietaire() { return agenceProprietaire; }
    public String getClasse() { return classe; }
    public boolean isReserveParMoi() { return reserveParMoi; }
}
