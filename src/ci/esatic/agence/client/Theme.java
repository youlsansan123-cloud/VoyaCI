package ci.esatic.agence.client;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.List;

/** Charte graphique de l'application cliente (couleurs, polices, composants stylisés). */
public final class Theme {
    private Theme() {}

    public static final Color PRIMAIRE = new Color(0x0B6BB3);
    public static final Color PRIMAIRE_FONCE = new Color(0x08518A);
    public static final Color PRIMAIRE_CLAIR = new Color(0xE6F1FA);
    public static final Color ACCENT = new Color(0xF28C28);
    public static final Color SUCCES = new Color(0x2E9E5B);
    public static final Color DANGER = new Color(0xD64545);
    public static final Color AVERTISSEMENT = new Color(0xE0A800);
    public static final Color FOND = new Color(0xF3F6FA);
    public static final Color CARTE = Color.WHITE;
    public static final Color BORDURE = new Color(0xDCE3EC);
    public static final Color TEXTE = new Color(0x1E2A38);
    public static final Color TEXTE_SECONDAIRE = new Color(0x66768A);
    public static final Color BARRE_LATERALE = new Color(0x0F2741);

    public static final Color SIEGE_LIBRE = new Color(0x34A866);
    public static final Color SIEGE_LIBRE_AFFAIRES = new Color(0xD9A21B);
    public static final Color SIEGE_OCCUPE = new Color(0xD64545);
    public static final Color SIEGE_MOI = new Color(0x2D7FF9);
    public static final Color SIEGE_HORS_LIGNE = new Color(0xA7AEB8);

    public static final String POLICE = choisirPolice();

    private static String choisirPolice() {
        List<String> dispo = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String p : new String[]{"Segoe UI", "Inter", "Noto Sans", "DejaVu Sans"}) if (dispo.contains(p)) return p;
        return Font.SANS_SERIF;
    }

    public static Font police(int style, float taille) { return new Font(POLICE, style, Math.round(taille)); }

    public static Color couleurAgence(String id) {
        switch (id) {
            case "PLT": return new Color(0x0B6BB3);
            case "COC": return new Color(0x7B4FC9);
            case "YAM": return new Color(0x0E9F9A);
            default: return Color.GRAY;
        }
    }

    /** Applique Nimbus et nos polices/couleurs par défaut. */
    public static void installer() {
        try {
            for (UIManager.LookAndFeelInfo i : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(i.getName())) { UIManager.setLookAndFeel(i.getClassName()); break; }
            }
        } catch (Exception ignore) { }
        UIManager.put("control", FOND);
        UIManager.put("nimbusBase", new Color(0x4A78A8));
        UIManager.put("nimbusFocus", PRIMAIRE);
        UIManager.put("nimbusSelectionBackground", PRIMAIRE);
        UIManager.put("nimbusBlueGrey", new Color(0xB8C4D2));
        UIManager.put("text", TEXTE);
        Font f = police(Font.PLAIN, 13);
        for (String cle : new String[]{"Label.font", "Button.font", "TextField.font", "PasswordField.font", "ComboBox.font",
                "Table.font", "TableHeader.font", "List.font", "TextArea.font", "CheckBox.font", "RadioButton.font",
                "TitledBorder.font", "OptionPane.messageFont", "OptionPane.buttonFont", "Spinner.font", "ToolTip.font",
                "TabbedPane.font", "FormattedTextField.font"}) {
            UIManager.put(cle, f);
        }
        UIManager.put("defaultFont", f);
    }

    /** Bouton plat coloré aux coins arrondis. */
    public static JButton bouton(String texte, Color couleur) {
        JButton b = new JButton(texte) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = !isEnabled() ? new Color(0xC5CCD6) : getModel().isPressed() ? couleur.darker()
                        : getModel().isRollover() ? couleur.brighter() : couleur;
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(false);
        b.setForeground(Color.WHITE);
        b.setFont(police(Font.BOLD, 13));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMargin(new Insets(8, 16, 8, 16));
        b.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        return b;
    }

    /** Bouton secondaire : fond blanc, bordure et texte colorés. */
    public static JButton boutonSecondaire(String texte) {
        JButton b = new JButton(texte) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? PRIMAIRE_CLAIR : Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(BORDURE);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(false);
        b.setForeground(PRIMAIRE_FONCE);
        b.setFont(police(Font.BOLD, 13));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        return b;
    }

    /** Panneau « carte » : fond blanc, coins arrondis, fine bordure. */
    public static JPanel carte(LayoutManager layout) {
        JPanel p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARTE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(BORDURE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        return p;
    }

    public static JLabel titre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(police(Font.BOLD, 20));
        l.setForeground(TEXTE);
        return l;
    }

    public static JLabel sousTitre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(police(Font.PLAIN, 13));
        l.setForeground(TEXTE_SECONDAIRE);
        return l;
    }

    public static JLabel libelle(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(police(Font.BOLD, 12));
        l.setForeground(TEXTE_SECONDAIRE);
        return l;
    }

    /** Petite pastille arrondie colorée (rôle, statut…). */
    public static JLabel badge(String texte, Color couleur) {
        JLabel l = new JLabel(texte) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(couleur.getRed(), couleur.getGreen(), couleur.getBlue(), 38));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setForeground(couleur.darker());
        l.setFont(police(Font.BOLD, 11));
        l.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        return l;
    }

    /** Mise en forme homogène des tableaux. */
    public static JScrollPane tableau(JTable t) {
        t.setRowHeight(30);
        t.setShowVerticalLines(false);
        t.setGridColor(new Color(0xEDF1F5));
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(PRIMAIRE_CLAIR);
        t.setSelectionForeground(TEXTE);
        t.setFillsViewportHeight(true);
        t.setFont(police(Font.PLAIN, 13));
        JTableHeader h = t.getTableHeader();
        h.setFont(police(Font.BOLD, 12));
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(10, 34));
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean sel,
                                                                     boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(table, value, sel, false, row, col);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (!sel) c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC));
                return c;
            }
        };
        t.setDefaultRenderer(Object.class, r);
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createLineBorder(BORDURE));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    public static Border marge(int h, int g, int b, int d) { return BorderFactory.createEmptyBorder(h, g, b, d); }

    /** Bandeau dégradé utilisé dans les dialogues. */
    public static JComponent bandeau(String titre, String sousTitre, Color c1, Color c2) {
        JPanel p = new JPanel(new java.awt.BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, c1, getWidth(), getHeight(), c2));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        p.setBorder(marge(16, 20, 16, 20));
        JLabel t = new JLabel(titre);
        t.setFont(police(Font.BOLD, 18));
        t.setForeground(Color.WHITE);
        JLabel s = new JLabel(sousTitre);
        s.setFont(police(Font.PLAIN, 12));
        s.setForeground(new Color(255, 255, 255, 215));
        p.add(t, java.awt.BorderLayout.NORTH);
        p.add(s, java.awt.BorderLayout.SOUTH);
        return p;
    }

    public static String fcfa(double montant) {
        return String.format("%,.0f FCFA", montant).replace(',', ' ').replace(' ', ' ');
    }
}
