package ci.esatic.agence.serveur.donnees;

import java.io.File;
import java.sql.SQLException;

/**
 * Fabrique de dépôt : tente d'ouvrir une base SQLite via JDBC si le pilote {@code org.sqlite.JDBC}
 * est présent dans le classpath, sinon bascule automatiquement sur {@link DepotFichier}.
 */
public final class FabriqueDepot {
    private FabriqueDepot() {}

    public static Depot ouvrir(String idAgence, File dossier) {
        dossier.mkdirs();
        try {
            Class.forName("org.sqlite.JDBC");
            File f = new File(dossier, "agence-" + idAgence.toLowerCase() + ".db");
            return new DepotJdbc("jdbc:sqlite:" + f.getPath());
        } catch (ClassNotFoundException | SQLException e) {
            return new DepotFichier(new File(dossier, "agence-" + idAgence.toLowerCase() + ".dat"));
        }
    }
}
