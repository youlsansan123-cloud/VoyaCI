package ci.esatic.agence.commun;

import java.io.Serializable;

/** Compte utilisateur. L'empreinte du mot de passe ne quitte jamais le serveur. */
public class Utilisateur implements Serializable {
    private static final long serialVersionUID = 1L;

    private String login;
    private String nomComplet;
    private Role role;
    private String agence;
    private String matriculePilote;
    private String email;
    private transient String empreinteMdp;
    private transient String sel;

    public Utilisateur() {}

    public Utilisateur(String login, String nomComplet, Role role, String agence,
                       String matriculePilote, String email) {
        this.login = login;
        this.nomComplet = nomComplet;
        this.role = role;
        this.agence = agence;
        this.matriculePilote = matriculePilote;
        this.email = email;
    }

    /** Copie sans les données d'authentification, destinée à être envoyée au client. */
    public Utilisateur versionPublique() {
        return new Utilisateur(login, nomComplet, role, agence, matriculePilote, email);
    }

    public String getLogin() { return login; }
    public String getNomComplet() { return nomComplet; }
    public Role getRole() { return role; }
    public String getAgence() { return agence; }
    public String getMatriculePilote() { return matriculePilote; }
    public String getEmail() { return email; }
    public String getEmpreinteMdp() { return empreinteMdp; }
    public String getSel() { return sel; }
    public void setEmpreinteMdp(String e) { this.empreinteMdp = e; }
    public void setSel(String s) { this.sel = s; }

    @Override public String toString() { return nomComplet + " (" + role.getLibelle() + ")"; }
}
