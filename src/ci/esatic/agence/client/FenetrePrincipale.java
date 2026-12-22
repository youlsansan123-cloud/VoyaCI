package ci.esatic.agence.client;

import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Utilisateur;
import ci.esatic.agence.commun.Vol;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fenêtre principale. Le menu latéral dépend du rôle : les trois catégories d'utilisateurs
 * (personnel, clients, pilotes) n'ont pas accès aux mêmes écrans.
 */
public class FenetrePrincipale extends JFrame {

    /** Écran rafraîchissable lorsqu'il devient visible. */
    public interface Ecran { void rafraichir(); }

    private final ConnexionServeur cnx;
    private final CardLayout cartes = new CardLayout();
    private final JPanel contenu = new JPanel(cartes);
    private final Map<String, JComponent> ecrans = new LinkedHashMap<>();
    private final Map<String, BoutonMenu> boutons = new LinkedHashMap<>();
    private final JLabel barreEtat = new JLabel();

    PanneauTableauDeBord tableauDeBord;
    PanneauVols vols;
    PanneauPlanCabine cabine;
    PanneauReservations reservations;
    PanneauPlansDeVol plans;
    PanneauPlanification planification;
    PanneauReseau reseau;

    public FenetrePrincipale(ConnexionServeur cnx, FenetreConnexion connexion) {
        super("VoyaCI — " + cnx.getAgence().getNom());
        this.cnx = cnx;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { cnx.deconnecter(); System.exit(0); }
        });
        Utilisateur u = cnx.getUtilisateur();
        contenu.setBackground(Theme.FOND);

        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Theme.BARRE_LATERALE);
        menu.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));
        menu.setPreferredSize(new Dimension(220, 10));
        JLabel logo = new JLabel("VoyaCI");
        logo.setForeground(Color.WHITE);
        logo.setFont(Theme.police(Font.BOLD, 22));
        logo.setBorder(BorderFactory.createEmptyBorder(0, 8, 22, 0));
        menu.add(logo);

        if (u.getRole() == Role.AGENT) {
            tableauDeBord = new PanneauTableauDeBord(this);
            ajouter(menu, "tdb", "Tableau de bord", "▦", tableauDeBord);
        }
        vols = new PanneauVols(this);
        ajouter(menu, "vols", "Vols", "✈", vols);
        if (u.getRole() != Role.PILOTE) {
            cabine = new PanneauPlanCabine(this);
            ajouter(menu, "cabine", "Plan de cabine", "▤", cabine);
            reservations = new PanneauReservations(this);
            ajouter(menu, "reservations", u.getRole() == Role.CLIENT ? "Mes réservations" : "Réservations", "☰", reservations);
        }
        if (u.getRole() != Role.CLIENT) {
            plans = new PanneauPlansDeVol(this);
            ajouter(menu, "plans", u.getRole() == Role.PILOTE ? "Mes plans de vol" : "Plans de vol", "➚", plans);
        }
        if (u.getRole() == Role.AGENT) {
            planification = new PanneauPlanification(this);
            ajouter(menu, "planification", "Planification pilotes", "◷", planification);
            reseau = new PanneauReseau(this);
            ajouter(menu, "reseau", "Réseau d'agences", "⇄", reseau);
        }
        menu.add(Box.createVerticalGlue());
        JButton deconnexion = Theme.boutonSecondaire("Se déconnecter");
        deconnexion.setAlignmentX(Component.LEFT_ALIGNMENT);
        deconnexion.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        deconnexion.addActionListener(e -> {
            cnx.deconnecter();
            dispose();
            connexion.setVisible(true);
        });
        menu.add(deconnexion);

        JPanel centre = new JPanel(new BorderLayout());
        centre.add(entete(u), BorderLayout.NORTH);
        centre.add(contenu, BorderLayout.CENTER);
        barreEtat.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        barreEtat.setFont(Theme.police(Font.PLAIN, 12));
        barreEtat.setForeground(Theme.TEXTE_SECONDAIRE);
        barreEtat.setOpaque(true);
        barreEtat.setBackground(Color.WHITE);
        centre.add(barreEtat, BorderLayout.SOUTH);

        getContentPane().add(menu, BorderLayout.WEST);
        getContentPane().add(centre, BorderLayout.CENTER);
        setSize(1500, 880);
        setLocationRelativeTo(null);
        majBarreEtat("Prêt");
        afficher(ecrans.keySet().iterator().next());
    }

    private JComponent entete(Utilisateur u) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDURE),
                BorderFactory.createEmptyBorder(12, 22, 12, 22)));
        JPanel g = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        g.setOpaque(false);
        JLabel agence = new JLabel(cnx.getAgence().getNom());
        agence.setFont(Theme.police(Font.BOLD, 15));
        agence.setForeground(Theme.TEXTE);
        g.add(new Pastille(Theme.couleurAgence(cnx.getAgence().getId())));
        g.add(agence);
        g.add(Theme.badge(cnx.getAgence().getHote() + ":" + cnx.getAgence().getPort(), Theme.TEXTE_SECONDAIRE));
        if (cnx.getAgence().getId().equals(cnx.getCoordinatrice()))
            g.add(Theme.badge("Coordinatrice", Theme.ACCENT));
        JPanel d = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        d.setOpaque(false);
        Color cRole = u.getRole() == Role.AGENT ? Theme.PRIMAIRE : u.getRole() == Role.CLIENT ? Theme.SUCCES : Theme.ACCENT;
        d.add(Theme.badge(u.getRole().getLibelle(), cRole));
        JLabel nom = new JLabel(u.getNomComplet());
        nom.setFont(Theme.police(Font.BOLD, 14));
        d.add(nom);
        d.add(new Avatar(u.getNomComplet(), cRole));
        p.add(g, BorderLayout.WEST);
        p.add(d, BorderLayout.EAST);
        return p;
    }

    private void ajouter(JPanel menu, String cle, String libelle, String icone, JComponent ecran) {
        BoutonMenu b = new BoutonMenu(libelle);
        b.addActionListener(e -> afficher(cle));
        menu.add(b);
        menu.add(Box.createVerticalStrut(4));
        boutons.put(cle, b);
        ecrans.put(cle, ecran);
        contenu.add(ecran, cle);
    }

    /** Affiche un écran et le rafraîchit. */
    public void afficher(String cle) {
        if (!ecrans.containsKey(cle)) return;
        for (Map.Entry<String, BoutonMenu> e : boutons.entrySet()) e.getValue().setActif(e.getKey().equals(cle));
        cartes.show(contenu, cle);
        JComponent c = ecrans.get(cle);
        if (c instanceof Ecran) ((Ecran) c).rafraichir();
    }

    /** Ouvre le plan de cabine sur un vol donné. */
    public void ouvrirCabine(Vol v) {
        if (cabine == null) return;
        afficher("cabine");
        cabine.selectionnerVol(v.getCode());
    }

    public void majBarreEtat(String texte) {
        barreEtat.setText("●  Connecté à " + cnx.getAgence().getNom() + " (" + cnx.getAgence().getHote() + ":"
                + cnx.getAgence().getPort() + ")    |    " + texte);
    }

    public ConnexionServeur connexion() { return cnx; }
    public Utilisateur utilisateur() { return cnx.getUtilisateur(); }

    /** Bouton du menu latéral. */
    private static class BoutonMenu extends JButton {
        private boolean actif;

        BoutonMenu(String texte) {
            super(texte);
            setHorizontalAlignment(LEFT);
            setForeground(new Color(0xC9D6E5));
            setFont(Theme.police(Font.PLAIN, 14));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 10));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        }

        void setActif(boolean a) {
            actif = a;
            setForeground(a ? Color.WHITE : new Color(0xC9D6E5));
            setFont(Theme.police(a ? Font.BOLD : Font.PLAIN, 14));
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            if (actif || getModel().isRollover()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(actif ? Theme.PRIMAIRE : new Color(255, 255, 255, 20));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    private static class Pastille extends JComponent {
        private final Color c;
        Pastille(Color c) { this.c = c; setPreferredSize(new Dimension(12, 12)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c);
            g2.fillOval(0, 0, 12, 12);
        }
    }

    private static class Avatar extends JComponent {
        private final String initiales;
        private final Color c;
        Avatar(String nom, Color c) {
            String[] p = nom.replace("Cdt ", "").split(" ");
            initiales = (p[0].substring(0, 1) + (p.length > 1 ? p[p.length - 1].substring(0, 1) : "")).toUpperCase();
            this.c = c;
            setPreferredSize(new Dimension(34, 34));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c);
            g2.fillOval(0, 0, 34, 34);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.police(Font.BOLD, 13));
            int w = g2.getFontMetrics().stringWidth(initiales);
            g2.drawString(initiales, 17 - w / 2, 22);
        }
    }
}
