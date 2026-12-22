package ci.esatic.agence.commun;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Réservation d'un siège sur un vol pour un passager. */
public class Reservation implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String codeVol;
    private String siege;
    private String nom;
    private String prenom;
    private String passeport;
    private String nationalite;
    private String email;
    private String telephone;
    private String classe;
    private double prix;
    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;
    private String agence;
    private String creePar;
    private String statut;

    public Reservation() {}

    public Reservation(String id, String codeVol, String siege, String nom, String prenom,
                       String passeport, String nationalite, String email, String telephone,
                       String classe, double prix, LocalDateTime dateCreation, String agence,
                       String creePar) {
        this.id = id;
        this.codeVol = codeVol;
        this.siege = siege;
        this.nom = nom;
        this.prenom = prenom;
        this.passeport = passeport;
        this.nationalite = nationalite;
        this.email = email;
        this.telephone = telephone;
        this.classe = classe;
        this.prix = prix;
        this.dateCreation = dateCreation;
        this.dateModification = dateCreation;
        this.agence = agence;
        this.creePar = creePar;
        this.statut = "Confirmée";
    }

    public String nomPassager() { return prenom + " " + nom.toUpperCase(); }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCodeVol() { return codeVol; }
    public void setCodeVol(String c) { this.codeVol = c; }
    public String getSiege() { return siege; }
    public void setSiege(String s) { this.siege = s; }
    public String getNom() { return nom; }
    public void setNom(String n) { this.nom = n; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String p) { this.prenom = p; }
    public String getPasseport() { return passeport; }
    public void setPasseport(String p) { this.passeport = p; }
    public String getNationalite() { return nationalite; }
    public void setNationalite(String n) { this.nationalite = n; }
    public String getEmail() { return email; }
    public void setEmail(String e) { this.email = e; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String t) { this.telephone = t; }
    public String getClasse() { return classe; }
    public void setClasse(String c) { this.classe = c; }
    public double getPrix() { return prix; }
    public void setPrix(double p) { this.prix = p; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime d) { this.dateCreation = d; }
    public LocalDateTime getDateModification() { return dateModification; }
    public void setDateModification(LocalDateTime d) { this.dateModification = d; }
    public String getAgence() { return agence; }
    public void setAgence(String a) { this.agence = a; }
    public String getCreePar() { return creePar; }
    public void setCreePar(String c) { this.creePar = c; }
    public String getStatut() { return statut; }
    public void setStatut(String s) { this.statut = s; }
}
