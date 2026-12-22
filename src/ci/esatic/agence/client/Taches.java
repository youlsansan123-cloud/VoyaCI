package ci.esatic.agence.client;

import ci.esatic.agence.commun.Protocole.Reponse;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Exécute les appels réseau hors du thread graphique (EDT) grâce à SwingWorker, puis applique
 * le résultat sur l'EDT : l'interface ne se fige jamais pendant un échange avec le serveur.
 */
public final class Taches {
    private Taches() {}

    /** Mode synchrone (tests automatisés et captures d'écran). */
    static boolean synchrone = Boolean.getBoolean("voyaci.synchrone");

    public static void executer(Supplier<Reponse> appel, Consumer<Reponse> suite) {
        if (synchrone) {
            suite.accept(appel.get());
            return;
        }
        new SwingWorker<Reponse, Void>() {
            @Override protected Reponse doInBackground() { return appel.get(); }
            @Override protected void done() {
                try { suite.accept(get()); }
                catch (InterruptedException | ExecutionException e) { suite.accept(Reponse.erreur(e.getMessage())); }
            }
        }.execute();
    }

    public static void erreur(Component parent, String message) {
        Runnable r = () -> JOptionPane.showMessageDialog(parent, message, "Opération impossible", JOptionPane.ERROR_MESSAGE);
        if (synchrone) Captureur.messageDiffere(parent, message, "Opération impossible", JOptionPane.ERROR_MESSAGE);
        else if (SwingUtilities.isEventDispatchThread()) r.run(); else SwingUtilities.invokeLater(r);
    }

    public static void info(Component parent, String message) {
        if (synchrone) { Captureur.messageDiffere(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE); return; }
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirmer(Component parent, String message) {
        if (synchrone) return true;
        return JOptionPane.showConfirmDialog(parent, message, "Confirmation", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Hook pour les captures : en mode synchrone, les messages sont mémorisés au lieu d'être bloquants. */
    public static final class Captureur {
        private Captureur() {}
        public static volatile Object[] dernierMessage;

        static void messageDiffere(Component parent, String message, String titre, int type) {
            dernierMessage = new Object[]{parent, message, titre, type};
        }
    }
}
