package ci.esatic.agence.client;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Frame;

/**
 * Demande d'authentification affichée lorsqu'on clique sur une place occupée : les informations
 * du passager sont à accès restreint.
 */
public class DialogueAuthentification extends JDialog {

    final JTextField login = new JTextField();
    final JPasswordField mdp = new JPasswordField();
    private boolean valide;

    public DialogueAuthentification(Frame parent, String codeVol, String siege) {
        super(parent, "Accès restreint", true);
        JPanel corps = new JPanel(new BorderLayout(18, 0));
        corps.setBackground(Color.WHITE);
        corps.setBorder(BorderFactory.createEmptyBorder(22, 24, 12, 24));
        corps.add(new Cadenas(), BorderLayout.WEST);

        JPanel droite = new JPanel(new GridLayout(0, 1, 0, 6));
        droite.setOpaque(false);
        JLabel t = new JLabel("Informations à accès restreint");
        t.setFont(Theme.police(Font.BOLD, 16));
        JLabel s = new JLabel("<html>Le siège <b>" + siege + "</b> du vol <b>" + codeVol + "</b> est réservé.<br>"
                + "Authentifiez-vous pour consulter les données du passager.</html>");
        s.setFont(Theme.police(Font.PLAIN, 12));
        s.setForeground(Theme.TEXTE_SECONDAIRE);
        droite.add(t);
        droite.add(s);
        droite.add(Theme.libelle("Identifiant"));
        login.setPreferredSize(new Dimension(260, 34));
        droite.add(login);
        droite.add(Theme.libelle("Mot de passe"));
        droite.add(mdp);
        corps.add(droite, BorderLayout.CENTER);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        boutons.setBackground(new Color(0xF8FAFC));
        boutons.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDURE));
        JButton annuler = Theme.boutonSecondaire("Annuler");
        annuler.addActionListener(e -> dispose());
        JButton ok = Theme.bouton("S'authentifier", Theme.PRIMAIRE);
        ok.addActionListener(e -> { valide = true; dispose(); });
        boutons.add(annuler);
        boutons.add(ok);
        getRootPane().setDefaultButton(ok);

        getContentPane().add(corps, BorderLayout.CENTER);
        getContentPane().add(boutons, BorderLayout.SOUTH);
        setSize(520, 330);
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    public boolean estValide() { return valide; }
    public String login() { return login.getText().trim(); }
    public String motDePasse() { return new String(mdp.getPassword()); }

    /** Icône de cadenas dessinée en Java2D. */
    private static class Cadenas extends JComponent {
        Cadenas() { setPreferredSize(new Dimension(70, 80)); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.PRIMAIRE_CLAIR);
            g2.fillOval(0, 4, 66, 66);
            g2.setColor(Theme.PRIMAIRE);
            g2.setStroke(new BasicStroke(5f));
            g2.drawArc(21, 16, 24, 26, 0, 180);
            g2.fillRoundRect(16, 32, 34, 26, 8, 8);
            g2.setColor(Color.WHITE);
            g2.fillOval(29, 39, 8, 8);
            g2.fillRect(31, 44, 4, 8);
            g2.dispose();
        }
    }
}
