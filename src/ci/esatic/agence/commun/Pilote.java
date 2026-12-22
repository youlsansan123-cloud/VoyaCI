package ci.esatic.agence.commun;

import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.Set;

/** Pilote de ligne : commandant de bord (CDB) ou officier pilote de ligne (OPL). */
public class Pilote implements Serializable {
    private static final long serialVersionUID = 1L;

    private String matricule;
    private String nom;
    private String prenom;
    private String grade;
    private Set<String> qualifications = new LinkedHashSet<>();
    private int heuresVolTotal;

    public Pilote() {}

    public Pilote(String matricule, String nom, String prenom, String grade,
                  Set<String> qualifications, int heuresVolTotal) {
        this.matricule = matricule;
        this.nom = nom;
        this.prenom = prenom;
        this.grade = grade;
        this.qualifications = new LinkedHashSet<>(qualifications);
        this.heuresVolTotal = heuresVolTotal;
    }

    public boolean estCommandant() { return "CDB".equals(grade); }

    public boolean qualifiePour(String typeAvion) { return qualifications.contains(typeAvion); }

    public String nomComplet() { return prenom + " " + nom.toUpperCase(); }

    public String getMatricule() { return matricule; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getGrade() { return grade; }
    public Set<String> getQualifications() { return qualifications; }
    public int getHeuresVolTotal() { return heuresVolTotal; }

    @Override public String toString() { return matricule + " — " + nomComplet() + " (" + grade + ")"; }
}
