package ci.esatic.agence.commun;

/** Les trois catégories d'utilisateurs exigées par l'étape intermédiaire du sujet. */
public enum Role {
    AGENT("Personnel de l'agence"),
    CLIENT("Client de l'agence"),
    PILOTE("Pilote");

    private final String libelle;

    Role(String libelle) { this.libelle = libelle; }

    public String getLibelle() { return libelle; }
}
