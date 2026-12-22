package ci.esatic.agence.client;

import ci.esatic.agence.commun.Indisponibilite;
import ci.esatic.agence.commun.Pilote;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.ResultatPlanning;
import ci.esatic.agence.commun.ResultatPlanning.Affectation;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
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
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Planification des équipages : indisponibilités (collectées auprès de toutes les agences),
 * lancement de l'algorithme d'optimisation N vols / P pilotes, diagramme de Gantt du résultat.
 */
public class PanneauPlanification extends JPanel implements FenetrePrincipale.Ecran {

    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final FenetrePrincipale fenetre;
    private final DefaultTableModel modeleIndispo = new DefaultTableModel(new String[]{"Réf.", "Pilote", "Du", "Au", "Motif", "Agence"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel modeleAff = new DefaultTableModel(new String[]{"Vol", "Trajet", "Appareil", "Prise de service", "Fin de service", "Commandant", "Copilote"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    final JTable tableIndispo = new JTable(modeleIndispo);
    final JCheckBox partenaires = new JCheckBox("Inclure les indisponibilités des agences partenaires", true);
    private final JLabel metriques = new JLabel(" ");
    private final JTextArea journal = new JTextArea();
    private final Gantt gantt = new Gantt();
    private final List<Indisponibilite> indispos = new ArrayList<>();
    private final Map<String, Pilote> pilotes = new LinkedHashMap<>();
    private ResultatPlanning resultat;
    final JButton appliquer = Theme.bouton("Appliquer aux plans de vol", Theme.SUCCES);

    public PanneauPlanification(FenetrePrincipale f) {
        super(new BorderLayout(14, 14));
        this.fenetre = f;
        setBackground(Theme.FOND);
        setBorder(Theme.marge(22, 24, 22, 24));

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        JPanel titres = new JPanel(new BorderLayout());
        titres.setOpaque(false);
        titres.add(Theme.titre("Planification des équipages"), BorderLayout.NORTH);
        titres.add(Theme.sousTitre("Optimisation des plans de vol à partir de N vols et P pilotes, sous contraintes d'indisponibilité"), BorderLayout.SOUTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        partenaires.setOpaque(false);
        JButton optimiser = Theme.bouton("Lancer l'optimisation", Theme.PRIMAIRE);
        optimiser.addActionListener(e -> optimiser());
        appliquer.setEnabled(false);
        appliquer.addActionListener(e -> appliquer());
        actions.add(partenaires);
        actions.add(optimiser);
        actions.add(appliquer);
        haut.add(titres, BorderLayout.WEST);
        haut.add(actions, BorderLayout.EAST);

        // Colonne gauche : indisponibilités + journal
        JPanel gauche = new JPanel(new BorderLayout(0, 12));
        gauche.setOpaque(false);
        gauche.setPreferredSize(new Dimension(450, 10));
        JPanel cIndispo = Theme.carte(new BorderLayout(0, 8));
        JPanel tIndispo = new JPanel(new BorderLayout());
        tIndispo.setOpaque(false);
        tIndispo.add(Theme.libelle("INDISPONIBILITÉS DES PILOTES (RÉSEAU)"), BorderLayout.WEST);
        JPanel bI = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        bI.setOpaque(false);
        JButton ajouter = Theme.boutonSecondaire("+ Ajouter");
        ajouter.addActionListener(e -> creerDialogueIndisponibilite().setVisible(true));
        JButton supprimer = Theme.boutonSecondaire("Supprimer");
        supprimer.addActionListener(e -> supprimerIndispo());
        bI.add(ajouter);
        bI.add(supprimer);
        tIndispo.add(bI, BorderLayout.EAST);
        cIndispo.add(tIndispo, BorderLayout.NORTH);
        JScrollPane spI = Theme.tableau(tableIndispo);
        tableIndispo.setRowHeight(28);
        // la colonne « Réf. » reste dans le modèle (suppression) mais n'est pas affichée
        tableIndispo.removeColumn(tableIndispo.getColumnModel().getColumn(0));
        int[] lI = {120, 55, 55, 150, 55};
        for (int i = 0; i < lI.length; i++) tableIndispo.getColumnModel().getColumn(i).setPreferredWidth(lI[i]);
        cIndispo.add(spI, BorderLayout.CENTER);
        JPanel cJournal = Theme.carte(new BorderLayout(0, 8));
        cJournal.add(Theme.libelle("TRACE DE L'ALGORITHME"), BorderLayout.NORTH);
        journal.setEditable(false);
        journal.setLineWrap(true);
        journal.setWrapStyleWord(true);
        journal.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        journal.setForeground(Theme.TEXTE);
        JScrollPane spJ = new JScrollPane(journal);
        spJ.setBorder(BorderFactory.createLineBorder(Theme.BORDURE));
        cJournal.add(spJ, BorderLayout.CENTER);
        metriques.setFont(Theme.police(Font.PLAIN, 12));
        cJournal.add(metriques, BorderLayout.SOUTH);
        cJournal.setPreferredSize(new Dimension(10, 300));
        gauche.add(cIndispo, BorderLayout.CENTER);
        gauche.add(cJournal, BorderLayout.SOUTH);

        // Colonne droite : affectations + Gantt
        JPanel droite = new JPanel(new GridLayout(2, 1, 0, 12));
        droite.setOpaque(false);
        JPanel cAff = Theme.carte(new BorderLayout(0, 8));
        cAff.add(Theme.libelle("AFFECTATIONS PROPOSÉES"), BorderLayout.NORTH);
        JTable tAff = new JTable(modeleAff);
        JScrollPane spA = Theme.tableau(tAff);
        tAff.setRowHeight(26);
        int[] lA = {62, 120, 80, 95, 95, 125, 125};
        for (int i = 0; i < lA.length; i++) tAff.getColumnModel().getColumn(i).setPreferredWidth(lA[i]);
        cAff.add(spA, BorderLayout.CENTER);
        JPanel cGantt = Theme.carte(new BorderLayout(0, 8));
        cGantt.add(Theme.libelle("DIAGRAMME DE GANTT DES ÉQUIPAGES (14 → 19 DÉCEMBRE 2026)"), BorderLayout.NORTH);
        cGantt.add(gantt, BorderLayout.CENTER);
        droite.add(cAff);
        droite.add(cGantt);

        add(haut, BorderLayout.NORTH);
        add(gauche, BorderLayout.WEST);
        add(droite, BorderLayout.CENTER);
    }

    @Override public void rafraichir() {
        Taches.executer(() -> {
            Reponse rp = fenetre.connexion().envoyer(new Requete(TypeRequete.LISTE_PILOTES));
            if (rp.isSucces()) { pilotes.clear(); for (Pilote p : rp.<List<Pilote>>getDonnees()) pilotes.put(p.getMatricule(), p); }
            return fenetre.connexion().envoyer(new Requete(TypeRequete.LISTE_INDISPONIBILITES));
        }, r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            indispos.clear();
            indispos.addAll(r.getDonnees());
            modeleIndispo.setRowCount(0);
            for (Indisponibilite i : indispos) {
                Pilote p = pilotes.get(i.getMatricule());
                modeleIndispo.addRow(new Object[]{i.getId(), p == null ? i.getMatricule() : i.getMatricule() + " " + p.getNom(),
                        i.getDebut().format(DateTimeFormatter.ofPattern("dd/MM")), i.getFin().format(DateTimeFormatter.ofPattern("dd/MM")),
                        i.getMotif(), i.getAgence()});
            }
            gantt.repaint();
        });
    }

    void optimiser() {
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.OPTIMISER_PLANNING)
                .avec("consulterPartenaires", partenaires.isSelected())), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            resultat = r.getDonnees();
            modeleAff.setRowCount(0);
            for (Affectation a : resultat.getAffectations()) {
                modeleAff.addRow(new Object[]{a.getCodeVol(), a.getTrajet().replace("Abidjan → ", "ABJ → "), a.getTypeAvion(), a.getDebutService().format(HEURE),
                        a.getFinService().format(HEURE), nom(a.getCommandant()), nom(a.getCopilote())});
            }
            journal.setText(String.join("\n", resultat.getJournal()) + "\nAgences consultées : "
                    + String.join(", ", resultat.getAgencesConsultees()));
            journal.setCaretPosition(0);
            metriques.setText("<html><b>" + resultat.getAffectations().size() + "</b> vols couverts · <b>"
                    + resultat.getVolsNonCouverts().size() + "</b> non couvert(s) · écart-type des heures : <b>"
                    + resultat.getEcartTypeHeures() + " h</b><br>" + resultat.getNoeudsExplores() + " nœuds explorés en "
                    + resultat.getDureeCalculMs() + " ms · " + resultat.getIndisponibilitesPrises() + " indisponibilités prises en compte</html>");
            appliquer.setEnabled(!resultat.getAffectations().isEmpty());
            gantt.repaint();
            fenetre.majBarreEtat("Optimisation terminée : " + resultat.getAffectations().size() + " vols couverts");
        });
    }

    private String nom(String m) {
        Pilote p = pilotes.get(m);
        return p == null ? m : m + " " + p.getPrenom().charAt(0) + ". " + p.getNom();
    }

    void appliquer() {
        if (resultat == null) return;
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.APPLIQUER_PLANNING).avec("planning", resultat)), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            fenetre.majBarreEtat(r.getMessage());
            Taches.info(this, r.getMessage());
        });
    }

    private void supprimerIndispo() {
        int i = tableIndispo.getSelectedRow();
        if (i < 0) return;
        String id = (String) modeleIndispo.getValueAt(tableIndispo.convertRowIndexToModel(i), 0);
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.SUPPRIMER_INDISPONIBILITE).avec("id", id)), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            rafraichir();
        });
    }

    public DialogueIndisponibilite creerDialogueIndisponibilite() { return new DialogueIndisponibilite(); }

    /** Saisie d'une nouvelle indisponibilité. */
    public class DialogueIndisponibilite extends JDialog {
        final JComboBox<Pilote> pilote = new JComboBox<>();
        final JTextField debut = new JTextField("16/12/2026");
        final JTextField fin = new JTextField("17/12/2026");
        final JComboBox<String> motif = new JComboBox<>(new String[]{"Congé annuel", "Séance simulateur", "Visite médicale aéronautique",
                "Formation (CRM)", "Repos compensateur", "Raison personnelle"});
        final JLabel erreur = new JLabel(" ");

        DialogueIndisponibilite() {
            super(fenetre, "Nouvelle indisponibilité", true);
            for (Pilote p : pilotes.values()) pilote.addItem(p);
            motif.setEditable(true);
            JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
            form.setBackground(Color.WHITE);
            form.setBorder(BorderFactory.createEmptyBorder(16, 22, 8, 22));
            form.add(Theme.libelle("Pilote"));
            form.add(pilote);
            JPanel dates = new JPanel(new GridLayout(2, 2, 10, 4));
            dates.setOpaque(false);
            dates.add(Theme.libelle("Du (jj/mm/aaaa)"));
            dates.add(Theme.libelle("Au (jj/mm/aaaa)"));
            dates.add(debut);
            dates.add(fin);
            form.add(dates);
            form.add(Theme.libelle("Motif"));
            form.add(motif);
            erreur.setForeground(Theme.DANGER);
            form.add(erreur);
            JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
            boutons.setBackground(new Color(0xF8FAFC));
            JButton annuler = Theme.boutonSecondaire("Annuler");
            annuler.addActionListener(e -> dispose());
            JButton ok = Theme.bouton("Enregistrer", Theme.SUCCES);
            ok.addActionListener(e -> enregistrer());
            boutons.add(annuler);
            boutons.add(ok);
            getContentPane().add(Theme.bandeau("Indisponibilité d'un pilote",
                    "Déclarée dans " + fenetre.connexion().getAgence().getNom() + " — prise en compte par l'optimiseur",
                    Theme.ACCENT, new Color(0xC96A12)), BorderLayout.NORTH);
            getContentPane().add(form, BorderLayout.CENTER);
            getContentPane().add(boutons, BorderLayout.SOUTH);
            setSize(470, 420);
            setResizable(false);
            setLocationRelativeTo(fenetre);
        }

        void enregistrer() {
            LocalDate d1, d2;
            try {
                d1 = LocalDate.parse(debut.getText().trim(), JOUR);
                d2 = LocalDate.parse(fin.getText().trim(), JOUR);
            } catch (DateTimeParseException e) {
                erreur.setText("Format de date attendu : jj/mm/aaaa");
                return;
            }
            Pilote p = (Pilote) pilote.getSelectedItem();
            Requete r = new Requete(TypeRequete.AJOUTER_INDISPONIBILITE).avec("matricule", p.getMatricule())
                    .avec("debut", d1).avec("fin", d2).avec("motif", String.valueOf(motif.getSelectedItem()));
            Taches.executer(() -> fenetre.connexion().envoyer(r), rep -> {
                if (!rep.isSucces()) { erreur.setText(rep.getMessage()); return; }
                dispose();
                rafraichir();
            });
        }
    }

    /** Diagramme de Gantt : une ligne par pilote, services en barres, indisponibilités hachurées. */
    private class Gantt extends JComponent {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight(), gauche = 120, hautAxe = 18;
            LocalDateTime t0 = LocalDate.of(2026, 12, 14).atStartOfDay();
            double heuresTotal = 5 * 24 + 12;
            double ech = (w - gauche - 6) / heuresTotal;
            List<Pilote> ps = new ArrayList<>(pilotes.values());
            if (ps.isEmpty()) { g2.dispose(); return; }
            double lh = (h - hautAxe - 4) / (double) ps.size();
            g2.setFont(Theme.police(Font.PLAIN, 10));
            for (int j = 0; j <= 5; j++) {
                int x = (int) (gauche + j * 24 * ech);
                g2.setColor(new Color(0xE3E8EE));
                g2.drawLine(x, hautAxe, x, h);
                g2.setColor(Theme.TEXTE_SECONDAIRE);
                g2.drawString(t0.plusDays(j).format(DateTimeFormatter.ofPattern("EEE dd", Locale.FRENCH)), x + 3, 12);
            }
            for (int i = 0; i < ps.size(); i++) {
                Pilote p = ps.get(i);
                int y = (int) (hautAxe + i * lh);
                if (i % 2 == 0) { g2.setColor(new Color(0xF7F9FB)); g2.fillRect(0, y, w, (int) lh); }
                g2.setColor(Theme.TEXTE);
                g2.drawString(p.getMatricule() + " " + p.getNom() + " (" + p.getGrade() + ")", 4, y + (int) lh / 2 + 4);
                for (Indisponibilite ind : indispos) {
                    if (!ind.getMatricule().equals(p.getMatricule())) continue;
                    double x1 = gauche + Duration.between(t0, ind.getDebut().atStartOfDay()).toMinutes() / 60.0 * ech;
                    double x2 = gauche + Duration.between(t0, ind.getFin().plusDays(1).atStartOfDay()).toMinutes() / 60.0 * ech;
                    x1 = Math.max(gauche, x1);
                    g2.setColor(new Color(0xF6D5D5));
                    g2.fillRect((int) x1, y + 3, (int) (x2 - x1), (int) lh - 6);
                    g2.setColor(new Color(0xE2A3A3));
                    g2.setStroke(new BasicStroke(1f));
                    for (int k = (int) x1; k < x2; k += 7)
                        g2.drawLine(k, y + (int) lh - 3, (int) Math.min(x2, k + lh - 6), y + 3);
                }
                if (resultat == null) continue;
                for (Affectation a : resultat.getAffectations()) {
                    boolean cdt = p.getMatricule().equals(a.getCommandant()), opl = p.getMatricule().equals(a.getCopilote());
                    if (!cdt && !opl) continue;
                    double x1 = gauche + Duration.between(t0, a.getDebutService()).toMinutes() / 60.0 * ech;
                    double x2 = gauche + Duration.between(t0, a.getFinService()).toMinutes() / 60.0 * ech;
                    Color c = a.getTypeAvion().startsWith("A330") ? new Color(0x7B4FC9) : a.getTypeAvion().startsWith("B737") ? Theme.ACCENT : Theme.PRIMAIRE;
                    g2.setColor(c);
                    g2.fillRoundRect((int) x1, y + 4, Math.max(4, (int) (x2 - x1)), (int) lh - 8, 6, 6);
                    g2.setColor(Color.WHITE);
                    g2.setFont(Theme.police(Font.BOLD, 9));
                    String lib = a.getCodeVol() + (cdt ? " CDT" : " OPL");
                    if (g2.getFontMetrics().stringWidth(lib) + 6 > x2 - x1) lib = a.getCodeVol().substring(2);
                    if (g2.getFontMetrics().stringWidth(lib) + 4 <= x2 - x1)
                        g2.drawString(lib, (int) x1 + 3, y + (int) lh / 2 + 3);
                    g2.setFont(Theme.police(Font.PLAIN, 10));
                }
            }
            g2.dispose();
        }
    }

    public ResultatPlanning resultat() { return resultat; }
    public JComponent gantt() { return gantt; }
}
