package ci.esatic.agence.commun;

/**
 * Classe utilitaire regroupant des constantes partagées entre le client et le serveur.
 */
public final class Modeles {
    private Modeles() {}

    /** Version du protocole applicatif échangé sur les sockets. */
    public static final int VERSION_PROTOCOLE = 3;

    /** Clé partagée entre serveurs d'agences pour authentifier les requêtes inter-agences. */
    public static final String CLE_RESEAU = "ESATIC-M1-SIGL-2026";

    public static final String CLASSE_AFFAIRES = "Affaires";
    public static final String CLASSE_ECO = "Économique";
}
