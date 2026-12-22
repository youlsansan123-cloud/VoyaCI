package ci.esatic.agence.client;

import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Vol;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Liste des réservations (toutes celles de l'agence pour le personnel, les siennes pour un client). */
public class PanneauReservations extends JPanel implements FenetrePrincipale.Ecran {

    private final FenetrePrincipale fenetre;
    private final Modele modele = new Modele();
    final JTable table = new JTable(modele);
    final JTextField recherche = new JTextField();
    private final TableRowSorter<Modele> tri = new TableRowSorter<>(modele);

    public PanneauReservations(FenetrePrincipale f) {
        super(new BorderLayout(0, 14));
        this.fenetre = f;
        setBackground(Theme.FOND);
        setBorder(Theme.marge(22, 24, 22, 24));
        boolean client = f.utilisateur().getRole() == Role.CLIENT;

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        JPanel titres = new JPanel(new BorderLayout());
        titres.setOpaque(false);
        titres.add(Theme.titre(client ? "Mes réservations" : "Réservations de l'agence"), BorderLayout.NORTH);
        titres.add(Theme.sousTitre(client ? "Toutes vos réservations, quelle que soit l'agence qui gère le siège"
                : "Réservations portant sur les sièges gérés par " + f.connexion().getAgence().getNom()), BorderLayout.SOUTH);
        haut.add(titres, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        recherche.setPreferredSize(new Dimension(210, 36));
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrer(); }
            public void removeUpdate(DocumentEvent e) { filtrer(); }
            public void changedUpdate(DocumentEvent e) { filtrer(); }
        });
        actions.add(Theme.libelle("Rechercher :"));
        actions.add(recherche);
        JButton nouvelle = Theme.bouton("Nouvelle", Theme.SUCCES);
        nouvelle.addActionListener(e -> fenetre.afficher("cabine"));
        JButton modifier = Theme.bouton("Modifier", Theme.PRIMAIRE);
        modifier.addActionListener(e -> modifier());
        JButton supprimer = Theme.bouton("Supprimer", Theme.DANGER);
        supprimer.addActionListener(e -> supprimer());
        JButton actualiser = Theme.boutonSecondaire("Actualiser");
        actualiser.addActionListener(e -> rafraichir());
        actions.add(nouvelle);
        actions.add(modifier);
        actions.add(supprimer);
        actions.add(actualiser);
        haut.add(actions, BorderLayout.EAST);

        table.setRowSorter(tri);
        int[] l = {100, 70, 55, 95, 190, 105, 130, 70, 130};
        for (int i = 0; i < l.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(l[i]);
        add(haut, BorderLayout.NORTH);
        add(Theme.tableau(table), BorderLayout.CENTER);
    }

    private void filtrer() {
        String t = recherche.getText().trim();
        tri.setRowFilter(t.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(t)));
    }

    public void filtrer(String t) { recherche.setText(t); }

    @Override public void rafraichir() {
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.LISTE_RESERVATIONS)), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            modele.lignes = r.getDonnees();
            modele.fireTableDataChanged();
            fenetre.majBarreEtat(modele.lignes.size() + " réservation(s)");
        });
    }

    Reservation selection() {
        int i = table.getSelectedRow();
        return i < 0 ? null : modele.lignes.get(table.convertRowIndexToModel(i));
    }

    public void selectionnerLigne(int i) { table.setRowSelectionInterval(i, i); }

    public DialogueReservation creerDialogueModification(Reservation r) {
        Vol v = null;
        for (Vol x : fenetre.vols.vols()) if (x.getCode().equals(r.getCodeVol())) v = x;
        if (v == null) { fenetre.vols.rafraichir(); for (Vol x : fenetre.vols.vols()) if (x.getCode().equals(r.getCodeVol())) v = x; }
        return new DialogueReservation(fenetre, v, r.getSiege(), r, this::rafraichir);
    }

    private void modifier() {
        Reservation r = selection();
        if (r == null) { Taches.info(this, "Sélectionnez une réservation."); return; }
        creerDialogueModification(r).setVisible(true);
    }

    void supprimer() {
        Reservation r = selection();
        if (r == null) { Taches.info(this, "Sélectionnez une réservation."); return; }
        if (!Taches.confirmer(this, "Supprimer la réservation " + r.getId() + " de " + r.nomPassager()
                + " (vol " + r.getCodeVol() + ", siège " + r.getSiege() + ") ?\nLe siège redeviendra disponible.")) return;
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.SUPPRIMER_RESERVATION).avec("id", r.getId())), rep -> {
            if (!rep.isSucces()) { Taches.erreur(this, rep.getMessage()); return; }
            fenetre.majBarreEtat(rep.getMessage());
            rafraichir();
        });
    }

    public List<Reservation> lignes() { return modele.lignes; }

    private static class Modele extends AbstractTableModel {
        List<Reservation> lignes = new ArrayList<>();
        final String[] col = {"N°", "Vol", "Siège", "Classe", "Passager", "Passeport", "Tarif", "Agence", "Réservé le"};
        final DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        public int getRowCount() { return lignes.size(); }
        public int getColumnCount() { return col.length; }
        @Override public String getColumnName(int c) { return col[c]; }

        public Object getValueAt(int l, int c) {
            Reservation r = lignes.get(l);
            switch (c) {
                case 0: return r.getId();
                case 1: return r.getCodeVol();
                case 2: return r.getSiege();
                case 3: return r.getClasse();
                case 4: return r.nomPassager();
                case 5: return r.getPasseport();
                case 6: return Theme.fcfa(r.getPrix());
                case 7: return r.getAgence();
                default: return r.getDateCreation().format(f);
            }
        }
    }
}
