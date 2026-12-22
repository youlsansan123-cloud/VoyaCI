package ci.esatic.agence.serveur.donnees;

/** Exception technique levée lors d'une erreur d'accès à la persistance. */
public class ErreurDepot extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ErreurDepot(Throwable cause) {
        super("Erreur d'accès à la base de données : " + cause.getMessage(), cause);
    }

    public ErreurDepot(String message) {
        super(message);
    }
}
