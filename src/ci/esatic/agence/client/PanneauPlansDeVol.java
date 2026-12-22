package ci.esatic.agence.client;

import ci.esatic.agence.commun.Pilote;
import ci.esatic.agence.commun.PlanDeVol;
import ci.esatic.agence.commun.PlanDeVol.PointRoute;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Vol;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Plans de vol : le personnel les consulte et affecte les équipages ; un pilote ne voit que les vols
 * auxquels il est affecté et le commandant peut accepter son plan.
 */
public class PanneauPlansDeVol extends JPanel implements FenetrePrincipale.Ecran {

    private final FenetrePrincipale fenetre;
    private final DefaultListModel<PlanDeVol> modeleListe = new DefaultListModel<>();
    final JList<PlanDeVol> liste = new JList<>(modeleListe);
    private final CarteRoute carte = new CarteRoute();
    private final JLabel entete = new JLabel();
    private final JLabel[] infos = new JLabel[8];
    private final DefaultTableModel modelePoints = new DefaultTableModel(new String[]{"#", "Point", "Type", "Latitude", "Longitude"}, 0);
    private final Map<String, Vol> vols = new HashMap<>();
    private final Map<String, Pilote> pilotes = new HashMap<>();
    final JButton action;

    public PanneauPlansDeVol(FenetrePrincipale f) {
        super(new BorderLayout(14, 14));
        this.fenetre = f;
        setBackground(Theme.FOND);
        setBorder(Theme.marge(22, 24, 22, 24));
        boolean pilote = f.utilisateur().getRole() == Role.PILOTE;

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        JPanel titres = new JPanel(new BorderLayout());
        titres.setOpaque(false);
        titres.add(Theme.titre(pilote ? "Mes plans de vol" : "Plans de vol des pilotes"), BorderLayout.NORTH);
        titres.add(Theme.sousTitre(pilote ? "Vols auxquels vous êtes affecté(e) — route, niveau de croisière, carburant"
                : "Gérés par l'agence coordinatrice — route orthodromique, carburant et équipage"), BorderLayout.SOUTH);
        haut.add(titres, BorderLayout.WEST);
        action = pilote ? Theme.bouton("Accepter le plan de vol", Theme.SUCCES) : Theme.bouton("Modifier le plan / l'équipage", Theme.PRIMAIRE);
        action.addActionListener(e -> { if (pilote) accepter(); else modifier(); });
        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        droite.setOpaque(false);
        JButton actualiser = Theme.boutonSecondaire("Actualiser");
        actualiser.addActionListener(e -> rafraichir());
        droite.add(actualiser);
        droite.add(action);
        haut.add(droite, BorderLayout.EAST);

        liste.setCellRenderer(new RenduPlan());
        liste.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) afficherPlan(liste.getSelectedValue()); });
        JScrollPane gauche = new JScrollPane(liste);
        gauche.setBorder(BorderFactory.createLineBorder(Theme.BORDURE));
        gauche.setPreferredSize(new Dimension(290, 10));

        JPanel detail = new JPanel(new BorderLayout(0, 12));
        detail.setOpaque(false);
        JPanel carteCarte = Theme.carte(new BorderLayout(0, 8));
        entete.setFont(Theme.police(Font.BOLD, 15));
        carteCarte.add(entete, BorderLayout.NORTH);
        carteCarte.add(carte, BorderLayout.CENTER);
        JPanel infosP = Theme.carte(new GridLayout(2, 4, 16, 8));
        String[] t = {"NIVEAU DE CROISIÈRE", "DISTANCE", "TEMPS DE VOL ESTIMÉ", "CARBURANT EMPORTÉ",
                "COMMANDANT DE BORD", "COPILOTE", "STATUT", "APPAREIL"};
        for (int i = 0; i < 8; i++) {
            JPanel c = new JPanel(new BorderLayout(0, 2));
            c.setOpaque(false);
            c.add(Theme.libelle(t[i]), BorderLayout.NORTH);
            infos[i] = new JLabel("—");
            infos[i].setFont(Theme.police(Font.BOLD, 14));
            c.add(infos[i], BorderLayout.CENTER);
            infosP.add(c);
        }
        JTable points = new JTable(modelePoints);
        JScrollPane sp = Theme.tableau(points);
        points.setRowHeight(26);
        sp.setPreferredSize(new Dimension(380, 10));
        JPanel milieu = new JPanel(new BorderLayout(12, 0));
        milieu.setOpaque(false);
        milieu.add(carteCarte, BorderLayout.CENTER);
        milieu.add(sp, BorderLayout.EAST);
        detail.add(milieu, BorderLayout.CENTER);
        detail.add(infosP, BorderLayout.SOUTH);

        add(haut, BorderLayout.NORTH);
        add(gauche, BorderLayout.WEST);
        add(detail, BorderLayout.CENTER);
    }

    @Override public void rafraichir() {
        Taches.executer(() -> {
            Reponse rv = fenetre.connexion().envoyer(new Requete(TypeRequete.LISTE_VOLS));
            if (rv.isSucces()) for (Vol v : rv.<List<Vol>>getDonnees()) vols.put(v.getCode(), v);
            Reponse rp = fenetre.connexion().envoyer(new Requete(TypeRequete.LISTE_PILOTES));
            if (rp.isSucces()) for (Pilote p : rp.<List<Pilote>>getDonnees()) pilotes.put(p.getMatricule(), p);
            return fenetre.connexion().envoyer(new Requete(TypeRequete.LISTE_PLANS));
        }, r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            String sel = liste.getSelectedValue() == null ? null : liste.getSelectedValue().getCodeVol();
            modeleListe.clear();
            for (PlanDeVol p : r.<List<PlanDeVol>>getDonnees()) modeleListe.addElement(p);
            int idx = 0;
            for (int i = 0; i < modeleListe.size(); i++) if (modeleListe.get(i).getCodeVol().equals(sel)) idx = i;
            if (!modeleListe.isEmpty()) liste.setSelectedIndex(idx); else afficherPlan(null);
            fenetre.majBarreEtat(modeleListe.size() + " plan(s) de vol");
        });
    }

    public void selectionner(String codeVol) {
        for (int i = 0; i < modeleListe.size(); i++) if (modeleListe.get(i).getCodeVol().equals(codeVol)) liste.setSelectedIndex(i);
    }

    private String nomPilote(String m) {
        if (m == null) return "Non affecté";
        Pilote p = pilotes.get(m);
        return p == null ? m : p.getPrenom() + " " + p.getNom().toUpperCase() + " (" + m + ")";
    }

    private void afficherPlan(PlanDeVol p) {
        carte.setPlan(p);
        modelePoints.setRowCount(0);
        if (p == null) {
            entete.setText("Aucun plan de vol");
            for (JLabel l : infos) l.setText("—");
            action.setEnabled(false);
            return;
        }
        Vol v = vols.get(p.getCodeVol());
        entete.setText(p.getCodeVol() + (v != null ? "  ·  " + v.libelleTrajet() + "  ·  départ " + v.getDepart().format(PanneauVols.FORMAT) : ""));
        infos[0].setText("FL" + p.getNiveauVol() + "  (" + String.format("%,d", p.getNiveauVol() * 100).replace(',', ' ') + " ft)");
        infos[1].setText(String.format("%,d km", p.getDistanceKm()).replace(',', ' '));
        infos[2].setText(String.format("%dh%02d", p.getDureeMinutes() / 60, p.getDureeMinutes() % 60));
        infos[3].setText(String.format("%,d kg", p.getCarburantKg()).replace(',', ' '));
        infos[4].setText(nomPilote(p.getCommandant()));
        infos[5].setText(nomPilote(p.getCopilote()));
        infos[6].setText(p.getStatut());
        infos[6].setForeground(PlanDeVol.ACCEPTE.equals(p.getStatut()) ? Theme.SUCCES : PlanDeVol.PROPOSE.equals(p.getStatut()) ? Theme.ACCENT : Theme.TEXTE_SECONDAIRE);
        infos[7].setText(v == null ? "—" : v.getTypeAvion());
        int i = 1;
        for (PointRoute pt : p.getRoute()) {
            modelePoints.addRow(new Object[]{i++, pt.getNom(), pt.isAeroport() ? "Aéroport" : "Point de report",
                    String.format("%.2f°", pt.getLatitude()), String.format("%.2f°", pt.getLongitude())});
        }
        boolean pilote = fenetre.utilisateur().getRole() == Role.PILOTE;
        action.setEnabled(!pilote || (fenetre.utilisateur().getMatriculePilote().equals(p.getCommandant())
                && !PlanDeVol.ACCEPTE.equals(p.getStatut())));
    }

    void accepter() {
        PlanDeVol p = liste.getSelectedValue();
        if (p == null) return;
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.ACCEPTER_PLAN).avec("codeVol", p.getCodeVol())), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            fenetre.majBarreEtat(r.getMessage());
            rafraichir();
        });
    }

    public DialogueEquipage creerDialogueEquipage() {
        return new DialogueEquipage(liste.getSelectedValue());
    }

    private void modifier() {
        if (liste.getSelectedValue() == null) return;
        creerDialogueEquipage().setVisible(true);
    }

    /** Dialogue de modification : niveau de vol, commandant, copilote, remarques. */
    public class DialogueEquipage extends JDialog {
        final JSpinner niveau;
        final JComboBox<Object> cdt = new JComboBox<>();
        final JComboBox<Object> opl = new JComboBox<>();
        final JTextField remarques = new JTextField();
        final JLabel erreur = new JLabel(" ");
        private final PlanDeVol plan;

        DialogueEquipage(PlanDeVol p) {
            super(fenetre, "Plan de vol " + p.getCodeVol(), true);
            this.plan = p;
            Vol v = vols.get(p.getCodeVol());
            niveau = new JSpinner(new SpinnerNumberModel(p.getNiveauVol(), 150, 410, 10));
            cdt.addItem("— Non affecté —");
            opl.addItem("— Non affecté —");
            for (Pilote pi : pilotes.values()) {
                if (v != null && !pi.qualifiePour(v.getTypeAvion())) continue;
                if (pi.estCommandant()) cdt.addItem(pi);
                opl.addItem(pi);
            }
            for (int i = 1; i < cdt.getItemCount(); i++) if (((Pilote) cdt.getItemAt(i)).getMatricule().equals(p.getCommandant())) cdt.setSelectedIndex(i);
            for (int i = 1; i < opl.getItemCount(); i++) if (((Pilote) opl.getItemAt(i)).getMatricule().equals(p.getCopilote())) opl.setSelectedIndex(i);
            remarques.setText(p.getRemarques());

            JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
            form.setBackground(Color.WHITE);
            form.setBorder(BorderFactory.createEmptyBorder(16, 22, 8, 22));
            form.add(Theme.libelle("Niveau de vol (FL150 à FL410)"));
            form.add(niveau);
            form.add(Theme.libelle("Commandant de bord (CDB qualifiés " + (v == null ? "" : v.getTypeAvion()) + ")"));
            form.add(cdt);
            form.add(Theme.libelle("Copilote"));
            form.add(opl);
            form.add(Theme.libelle("Remarques pour l'équipage"));
            form.add(remarques);
            erreur.setForeground(Theme.DANGER);
            form.add(erreur);
            JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
            boutons.setBackground(new Color(0xF8FAFC));
            JButton annuler = Theme.boutonSecondaire("Annuler");
            annuler.addActionListener(e -> dispose());
            JButton ok = Theme.bouton("Enregistrer et proposer", Theme.SUCCES);
            ok.addActionListener(e -> enregistrer());
            boutons.add(annuler);
            boutons.add(ok);
            getContentPane().add(Theme.bandeau("Plan de vol " + p.getCodeVol(), v == null ? "" : v.libelleTrajet() + " · " + v.getTypeAvion(),
                    Theme.PRIMAIRE, Theme.PRIMAIRE_FONCE), BorderLayout.NORTH);
            getContentPane().add(form, BorderLayout.CENTER);
            getContentPane().add(boutons, BorderLayout.SOUTH);
            setSize(480, 500);
            setResizable(false);
            setLocationRelativeTo(fenetre);
        }

        private String matricule(Object o) { return o instanceof Pilote ? ((Pilote) o).getMatricule() : ""; }

        void enregistrer() {
            Requete r = new Requete(TypeRequete.MAJ_PLAN_DE_VOL).avec("codeVol", plan.getCodeVol())
                    .avec("niveauVol", (Integer) niveau.getValue()).avec("commandant", matricule(cdt.getSelectedItem()))
                    .avec("copilote", matricule(opl.getSelectedItem())).avec("remarques", remarques.getText());
            Taches.executer(() -> fenetre.connexion().envoyer(r), rep -> {
                if (!rep.isSucces()) { erreur.setText("<html>" + rep.getMessage() + "</html>"); return; }
                dispose();
                fenetre.majBarreEtat(rep.getMessage());
                rafraichir();
            });
        }
    }

    /** Rendu d'un élément de la liste des plans. */
    private class RenduPlan extends JPanel implements ListCellRenderer<PlanDeVol> {
        private final JLabel l1 = new JLabel(), l2 = new JLabel(), l3 = new JLabel();

        RenduPlan() {
            super(new BorderLayout(0, 2));
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xEDF1F5)),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            l1.setFont(Theme.police(Font.BOLD, 14));
            l2.setFont(Theme.police(Font.PLAIN, 12));
            l2.setForeground(Theme.TEXTE_SECONDAIRE);
            l3.setFont(Theme.police(Font.BOLD, 11));
            add(l1, BorderLayout.NORTH);
            add(l2, BorderLayout.CENTER);
            add(l3, BorderLayout.SOUTH);
        }

        public Component getListCellRendererComponent(JList<? extends PlanDeVol> list, PlanDeVol p, int index,
                                                      boolean sel, boolean focus) {
            Vol v = vols.get(p.getCodeVol());
            l1.setText(p.getCodeVol() + (v != null ? "  " + v.getOrigine() + " → " + v.getDestination() : ""));
            l2.setText(v != null ? v.getDepart().format(PanneauVols.FORMAT) + " · " + v.getTypeAvion() : "");
            l3.setText(p.getStatut());
            l3.setForeground(PlanDeVol.ACCEPTE.equals(p.getStatut()) ? Theme.SUCCES
                    : PlanDeVol.PROPOSE.equals(p.getStatut()) ? Theme.ACCENT : Theme.TEXTE_SECONDAIRE);
            setBackground(sel ? Theme.PRIMAIRE_CLAIR : Color.WHITE);
            return this;
        }
    }
}
