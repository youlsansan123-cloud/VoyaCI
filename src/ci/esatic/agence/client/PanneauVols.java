package ci.esatic.agence.client;

import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Vol;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Liste des vols au départ d'Abidjan avec le remplissage consolidé. */
public class PanneauVols extends JPanel implements FenetrePrincipale.Ecran {

    static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("EEE dd/MM HH:mm", Locale.FRENCH);

    private final FenetrePrincipale fenetre;
    private final ModeleVols modele = new ModeleVols();
    final JTable table = new JTable(modele);
    private final JTextField recherche = new JTextField();
    private final TableRowSorter<ModeleVols> tri = new TableRowSorter<>(modele);

    public PanneauVols(FenetrePrincipale f) {
        super(new BorderLayout(0, 14));
        this.fenetre = f;
        setBackground(Theme.FOND);
        setBorder(Theme.marge(22, 24, 22, 24));

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        JPanel titres = new JPanel(new BorderLayout());
        titres.setOpaque(false);
        titres.add(Theme.titre("Vols au départ d'Abidjan (ABJ)"), BorderLayout.NORTH);
        titres.add(Theme.sousTitre("Aéroport Félix Houphouët-Boigny — remplissage consolidé sur le réseau d'agences"), BorderLayout.SOUTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        recherche.setPreferredSize(new Dimension(230, 36));
        recherche.putClientProperty("JTextField.placeholderText", "Rechercher");
        recherche.setToolTipText("Filtrer par code, ville ou appareil");
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrer(); }
            public void removeUpdate(DocumentEvent e) { filtrer(); }
            public void changedUpdate(DocumentEvent e) { filtrer(); }
        });
        actions.add(Theme.libelle("Filtrer :"));
        actions.add(recherche);
        JButton actualiser = Theme.boutonSecondaire("Actualiser");
        actualiser.addActionListener(e -> rafraichir());
        actions.add(actualiser);
        if (f.utilisateur().getRole() != Role.PILOTE) {
            JButton voir = Theme.bouton("Voir le plan de cabine", Theme.PRIMAIRE);
            voir.addActionListener(e -> ouvrirSelection());
            actions.add(voir);
        }
        haut.add(titres, BorderLayout.WEST);
        haut.add(actions, BorderLayout.EAST);

        table.setRowSorter(tri);
        table.getColumnModel().getColumn(6).setCellRenderer(new RenduRemplissage());
        int[] largeurs = {70, 220, 130, 130, 70, 100, 190, 120, 100};
        for (int i = 0; i < largeurs.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) ouvrirSelection(); }
        });
        JComponent defil = Theme.tableau(table);
        table.setRowHeight(36);
        add(haut, BorderLayout.NORTH);
        add(defil, BorderLayout.CENTER);
    }

    private void filtrer() {
        String t = recherche.getText().trim();
        tri.setRowFilter(t.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(t)));
    }

    public void filtrer(String texte) { recherche.setText(texte); }

    private void ouvrirSelection() {
        int i = table.getSelectedRow();
        if (i < 0) { Taches.info(this, "Sélectionnez d'abord un vol dans la liste."); return; }
        fenetre.ouvrirCabine(modele.vols.get(table.convertRowIndexToModel(i)));
    }

    @Override public void rafraichir() {
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.LISTE_VOLS)), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            modele.vols = r.getDonnees();
            modele.fireTableDataChanged();
            fenetre.majBarreEtat(modele.vols.size() + " vols chargés");
        });
    }

    public List<Vol> vols() { return modele.vols; }

    private static class ModeleVols extends AbstractTableModel {
        List<Vol> vols = new ArrayList<>();
        final String[] colonnes = {"Vol", "Trajet", "Départ", "Arrivée", "Durée", "Appareil", "Remplissage", "Prix éco.", "Statut"};

        public int getRowCount() { return vols.size(); }
        public int getColumnCount() { return colonnes.length; }
        @Override public String getColumnName(int c) { return colonnes[c]; }

        public Object getValueAt(int l, int c) {
            Vol v = vols.get(l);
            switch (c) {
                case 0: return v.getCode();
                case 1: return v.libelleTrajet();
                case 2: return v.getDepart().format(FORMAT);
                case 3: return v.getArrivee().format(FORMAT);
                case 4: return String.format("%dh%02d", v.dureeMinutes() / 60, v.dureeMinutes() % 60);
                case 5: return v.getTypeAvion();
                case 6: return v;
                case 7: return Theme.fcfa(v.getPrixEco());
                default: return v.getStatut();
            }
        }
    }

    /** Barre de progression du taux de remplissage. */
    private static class RenduRemplissage extends JComponent implements TableCellRenderer {
        private Vol v;
        private boolean selection;

        public java.awt.Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean f, int r, int c) {
            v = (Vol) val;
            selection = sel;
            return this;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(selection ? Theme.PRIMAIRE_CLAIR : Color.WHITE);
            g2.fillRect(0, 0, getWidth(), getHeight());
            double taux = v.getPlacesTotales() == 0 ? 0 : v.getPlacesOccupees() / (double) v.getPlacesTotales();
            int bw = getWidth() - 100, y = getHeight() / 2 - 4;
            g2.setColor(new Color(0xE8EDF3));
            g2.fillRoundRect(10, y, bw, 8, 8, 8);
            g2.setColor(taux >= 0.75 ? Theme.DANGER : taux >= 0.55 ? Theme.ACCENT : Theme.SUCCES);
            g2.fillRoundRect(10, y, (int) (bw * taux), 8, 8, 8);
            g2.setColor(Theme.TEXTE);
            g2.setFont(Theme.police(Font.PLAIN, 12));
            g2.drawString(v.getPlacesOccupees() + "/" + v.getPlacesTotales(), bw + 18, getHeight() / 2 + 5);
            g2.dispose();
        }
    }
}
