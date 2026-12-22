package ci.esatic.agence.commun;

import java.io.Serializable;
import java.time.LocalDate;

/** Période pendant laquelle un pilote ne peut pas être affecté à un vol. */
public class Indisponibilite implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String matricule;
    private LocalDate debut;
    private LocalDate fin;
    private String motif;
    private String agence;

    public Indisponibilite() {}

    public Indisponibilite(String id, String matricule, LocalDate debut, LocalDate fin,
                           String motif, String agence) {
        this.id = id;
        this.matricule = matricule;
        this.debut = debut;
        this.fin = fin;
        this.motif = motif;
        this.agence = agence;
    }

    /** Vrai si la date donnée tombe dans l'intervalle [debut, fin]. */
    public boolean couvre(LocalDate d) { return !d.isBefore(debut) && !d.isAfter(fin); }

    public String getId() { return id; }
    public String getMatricule() { return matricule; }
    public LocalDate getDebut() { return debut; }
    public LocalDate getFin() { return fin; }
    public String getMotif() { return motif; }
    public String getAgence() { return agence; }
}
