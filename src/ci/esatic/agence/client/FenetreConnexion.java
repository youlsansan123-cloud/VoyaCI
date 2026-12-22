package ci.esatic.agence.client;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.Protocole.Reponse;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;

/** Écran d'authentification : choix de l'agence, identifiant et mot de passe. */
public class FenetreConnexion extends JFrame {

    final JComboBox<AgenceInfo> choixAgence = new JComboBox<>();
    final JTextField champLogin = new JTextField();
    final JPasswordField champMdp = new JPasswordField();
    final JLabel message = new JLabel(" ");
    final JButton boutonConnexion = Theme.bouton("Se connecter", Theme.PRIMAIRE);
    private FenetrePrincipale principale;

    public FenetreConnexion() {
        super("VoyaCI — Connexion");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new GridLayout(1, 2));
        add(new PanneauMarque());
        add(formulaire());
        setSize(940, 580);
        setResizable(false);
        setLocationRelativeTo(null);
        getRootPane().setDefaultButton(boutonConnexion);
    }

    private JComponent formulaire() {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(56, 56, 40, 56));

        JLabel titre = Theme.titre("Connexion");
        titre.setFont(Theme.police(Font.BOLD, 26));
        JLabel sous = Theme.sousTitre("Accédez à l'espace de votre agence de voyages");
        for (AgenceInfo a : AgenceInfo.reseauParDefaut()) choixAgence.addItem(a);

        p.add(gauche(titre));
        p.add(Box.createVerticalStrut(6));
        p.add(gauche(sous));
        p.add(Box.createVerticalStrut(28));
        p.add(champ("Agence", choixAgence));
        p.add(Box.createVerticalStrut(14));
        p.add(champ("Identifiant", champLogin));
        p.add(Box.createVerticalStrut(14));
        p.add(champ("Mot de passe", champMdp));
        p.add(Box.createVerticalStrut(10));
        message.setForeground(Theme.DANGER);
        message.setFont(Theme.police(Font.PLAIN, 12));
        p.add(gauche(message));
        p.add(Box.createVerticalStrut(14));
        boutonConnexion.setAlignmentX(Component.LEFT_ALIGNMENT);
        boutonConnexion.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        boutonConnexion.addActionListener(e -> connecter());
        p.add(boutonConnexion);
        p.add(Box.createVerticalGlue());
        JLabel aide = new JLabel("<html><span style='color:#66768A'>Comptes de démonstration : agent.plateau / agent123 · "
                + "kouame.yao / client123 · pil.kone / pilote123</span></html>");
        aide.setFont(Theme.police(Font.PLAIN, 11));
        p.add(gauche(aide));
        return p;
    }

    private static JComponent gauche(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static JComponent champ(String libelle, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(Theme.libelle(libelle), BorderLayout.NORTH);
        c.setPreferredSize(new Dimension(300, 38));
        c.setFont(Theme.police(Font.PLAIN, 14));
        p.add(c, BorderLayout.CENTER);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        return p;
    }

    /** Tente l'ouverture de session auprès du serveur de l'agence choisie. */
    void connecter() {
        String login = champLogin.getText().trim();
        String mdp = new String(champMdp.getPassword());
        if (login.isEmpty() || mdp.isEmpty()) {
            message.setText("Veuillez saisir votre identifiant et votre mot de passe.");
            return;
        }
        AgenceInfo agence = (AgenceInfo) choixAgence.getSelectedItem();
        ConnexionServeur cnx = new ConnexionServeur(agence);
        boutonConnexion.setEnabled(false);
        message.setText(" ");
        Taches.executer(() -> cnx.connecter(login, mdp), (Reponse r) -> {
            boutonConnexion.setEnabled(true);
            if (!r.isSucces()) {
                message.setText(r.getMessage());
                champMdp.setText("");
                return;
            }
            principale = new FenetrePrincipale(cnx, this);
            principale.setVisible(true);
            setVisible(false);
            champMdp.setText("");
        });
    }

    public FenetrePrincipale getPrincipale() { return principale; }

    /** Panneau de gauche : dégradé, silhouette d'avion et nom de l'application. */
    private static class PanneauMarque extends JComponent {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, new Color(0x0B6BB3), w, h, new Color(0x062F55)));
            g2.fillRect(0, 0, w, h);
            // trajectoires stylisées
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6, 8}, 0));
            g2.setColor(new Color(255, 255, 255, 60));
            for (int i = 0; i < 4; i++) {
                Path2D arc = new Path2D.Double();
                arc.moveTo(-20, h * 0.78 - i * 34);
                arc.quadTo(w * 0.45, h * 0.30 - i * 40, w + 20, h * 0.42 - i * 30);
                g2.draw(arc);
            }
            // silhouette d'avion
            g2.translate(w * 0.62, h * 0.30);
            g2.rotate(Math.toRadians(-28));
            g2.setColor(new Color(255, 255, 255, 230));
            GeneralPath avion = new GeneralPath();
            avion.moveTo(-70, -6); avion.lineTo(55, -6); avion.quadTo(78, 0, 55, 6); avion.lineTo(-70, 6);
            avion.quadTo(-78, 0, -70, -6); avion.closePath();
            g2.fill(avion);
            GeneralPath aile = new GeneralPath();
            aile.moveTo(5, -5); aile.lineTo(-25, -62); aile.lineTo(-8, -62); aile.lineTo(30, -5); aile.closePath();
            aile.moveTo(5, 5); aile.lineTo(-25, 62); aile.lineTo(-8, 62); aile.lineTo(30, 5); aile.closePath();
            aile.moveTo(-58, -5); aile.lineTo(-72, -26); aile.lineTo(-63, -26); aile.lineTo(-45, -5); aile.closePath();
            aile.moveTo(-58, 5); aile.lineTo(-72, 26); aile.lineTo(-63, 26); aile.lineTo(-45, 5); aile.closePath();
            g2.fill(aile);
            g2.setTransform(new java.awt.geom.AffineTransform());
            // textes
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.police(Font.BOLD, 40));
            g2.drawString("VoyaCI", 44, h - 170);
            g2.setFont(Theme.police(Font.PLAIN, 16));
            g2.setColor(new Color(255, 255, 255, 220));
            g2.drawString("Agence de voyages distribuée", 46, h - 138);
            g2.setFont(Theme.police(Font.PLAIN, 13));
            g2.setColor(new Color(255, 255, 255, 170));
            g2.drawString("Réservations · Plan de cabine · Plans de vol", 46, h - 104);
            g2.drawString("Réseau d'agences Plateau · Cocody · Yamoussoukro", 46, h - 84);
            g2.setFont(Theme.police(Font.PLAIN, 11));
            g2.drawString("Projet Java n° 14 — ESATIC, Master 1 SIGL", 46, h - 40);
            g2.dispose();
        }
    }
}
