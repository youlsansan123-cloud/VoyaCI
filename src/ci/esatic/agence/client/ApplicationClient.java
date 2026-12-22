package ci.esatic.agence.client;

import javax.swing.SwingUtilities;

/**
 * Point d'entrée du poste client.
 * <pre>java -cp classes ci.esatic.agence.client.ApplicationClient</pre>
 */
public final class ApplicationClient {
    private ApplicationClient() {}

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            Theme.installer();
            new FenetreConnexion().setVisible(true);
        });
    }
}
