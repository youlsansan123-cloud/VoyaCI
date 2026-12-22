package ci.esatic.agence.client;

import ci.esatic.agence.commun.ConfigurationCabine;
import ci.esatic.agence.commun.Modeles;
import ci.esatic.agence.commun.OccupationSiege;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.ResultatRecherche;
import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Vol;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.List;

/** Écran « Plan de cabine » : choix du vol, graphique interactif, légende et actions. */
public class PanneauPlanCabine extends JPanel implements FenetrePrincipale.Ecran {

    private final FenetrePrincipale fenetre;
    final JComboBox<Vol> choixVol = new JComboBox<>();
    final PanneauCabine cabine = new PanneauCabine();
    private final JLabel infoVol = Theme.sousTitre(" ");
    private final JLabel detailSiege = new JLabel();
    private final JLabel compteurs = new JLabel();
    final JButton reserver = Theme.bouton("Réserver ce siège", Theme.SUCCES);
    final JButton voirPassager = Theme.bouton("Voir le passager", Theme.PRIMAIRE);
    final JComboBox<String> classeRecherche = new JComboBox<>(new String[]{Modeles.CLASSE_ECO, Modeles.CLASSE_AFFAIRES});
    final JComboBox<String> preference = new JComboBox<>(new String[]{"Hublot", "Couloir", "Indifférent"});
    private boolean chargement;

    public PanneauPlanCabine(FenetrePrincipale f) {
        super(new BorderLayout(0, 14));
        this.fenetre = f;
        setBackground(Theme.FOND);
        setBorder(Theme.marge(22, 24, 22, 24));

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        JPanel titres = new JPanel(new BorderLayout());
        titres.setOpaque(false);
        titres.add(Theme.titre("Composition de l'avion"), BorderLayout.NORTH);
        titres.add(infoVol, BorderLayout.SOUTH);
        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        droite.setOpaque(false);
        choixVol.setPreferredSize(new Dimension(300, 36));
        choixVol.addActionListener(e -> { if (!chargement) chargerVol(); });
        droite.add(Theme.libelle("Vol :"));
        droite.add(choixVol);
        JButton actualiser = Theme.boutonSecondaire("Actualiser");
        actualiser.addActionListener(e -> chargerVol());
        droite.add(actualiser);
        haut.add(titres, BorderLayout.WEST);
        haut.add(droite, BorderLayout.EAST);

        JPanel carteAvion = Theme.carte(new BorderLayout());
        carteAvion.add(cabine, BorderLayout.CENTER);
        compteurs.setFont(Theme.police(Font.PLAIN, 12));
        compteurs.setForeground(Theme.TEXTE_SECONDAIRE);
        compteurs.setBorder(Theme.marge(8, 4, 0, 4));
        carteAvion.add(compteurs, BorderLayout.SOUTH);

        add(haut, BorderLayout.NORTH);
        add(carteAvion, BorderLayout.CENTER);
        add(panneauLateral(), BorderLayout.EAST);

        cabine.setEcouteur(this::clicSiege);
        reserver.addActionListener(e -> ouvrirReservation());
        voirPassager.addActionListener(e -> demanderInfosPassager());
        majDetail(null, null);
    }

    private JComponent panneauLateral() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setPreferredSize(new Dimension(270, 10));

        JPanel legende = Theme.carte(new GridLayout(0, 1, 0, 2));
        legende.add(Theme.libelle("LÉGENDE"));
        legende.add(ligneLegende(Theme.SIEGE_LIBRE, "Libre — classe économique"));
        legende.add(ligneLegende(Theme.SIEGE_LIBRE_AFFAIRES, "Libre — classe affaires"));
        legende.add(ligneLegende(Theme.SIEGE_OCCUPE, "Occupée (accès restreint)"));
        legende.add(ligneLegende(Theme.SIEGE_MOI, "Réservée par vous"));
        legende.add(ligneLegende(Theme.SIEGE_HORS_LIGNE, "Agence hors ligne"));
        JLabel agences = new JLabel("<html>Bande au-dessus des rangs : agence propriétaire<br>"
                + "<font color='#0B6BB3'>■</font> Plateau &nbsp; <font color='#7B4FC9'>■</font> Cocody &nbsp; "
                + "<font color='#0E9F9A'>■</font> Yamoussoukro</html>");
        agences.setFont(Theme.police(Font.PLAIN, 11));
        agences.setForeground(Theme.TEXTE_SECONDAIRE);
        legende.add(agences);
        legende.setAlignmentX(Component.LEFT_ALIGNMENT);
        legende.setMaximumSize(new Dimension(270, 205));

        JPanel siege = Theme.carte(new BorderLayout(0, 10));
        siege.add(Theme.libelle("SIÈGE SÉLECTIONNÉ"), BorderLayout.NORTH);
        detailSiege.setFont(Theme.police(Font.PLAIN, 13));
        detailSiege.setVerticalAlignment(JLabel.TOP);
        siege.add(detailSiege, BorderLayout.CENTER);
        JPanel boutons = new JPanel(new GridLayout(0, 1, 0, 6));
        boutons.setOpaque(false);
        if (fenetre.utilisateur().getRole() != Role.PILOTE) boutons.add(reserver);
        boutons.add(voirPassager);
        siege.add(boutons, BorderLayout.SOUTH);
        siege.setAlignmentX(Component.LEFT_ALIGNMENT);
        siege.setMaximumSize(new Dimension(270, 215));
        siege.setPreferredSize(new Dimension(270, 215));

        JPanel auto = Theme.carte(new GridLayout(0, 1, 0, 6));
        auto.add(Theme.libelle("PLACE AUTOMATIQUE (RÉSEAU)"));
        auto.add(classeRecherche);
        auto.add(preference);
        JButton chercher = Theme.boutonSecondaire("Trouver une place libre");
        chercher.addActionListener(e -> chercherPlace());
        auto.add(chercher);
        auto.setAlignmentX(Component.LEFT_ALIGNMENT);
        auto.setMaximumSize(new Dimension(270, 150));

        p.add(legende);
        p.add(Box.createVerticalStrut(12));
        p.add(siege);
        p.add(Box.createVerticalStrut(12));
        p.add(auto);
        p.add(Box.createVerticalGlue());
        return p;
    }

    private static JComponent ligneLegende(Color c, String texte) {
        JLabel l = new JLabel(texte) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(c);
                g2.fillRoundRect(0, 2, 22, 16, 6, 6);
                super.paintComponent(g);
            }
        };
        l.setBorder(BorderFactory.createEmptyBorder(0, 32, 0, 0));
        l.setFont(Theme.police(Font.PLAIN, 12));
        return l;
    }

    @Override public void rafraichir() {
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.LISTE_VOLS)), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            List<Vol> vols = r.getDonnees();
            Vol sel = (Vol) choixVol.getSelectedItem();
            chargement = true;
            choixVol.removeAllItems();
            for (Vol v : vols) choixVol.addItem(v);
            if (sel != null) selectionnerSansCharger(sel.getCode());
            chargement = false;
            chargerVol();
        });
    }

    private void selectionnerSansCharger(String code) {
        for (int i = 0; i < choixVol.getItemCount(); i++)
            if (choixVol.getItemAt(i).getCode().equals(code)) choixVol.setSelectedIndex(i);
    }

    public void selectionnerVol(String code) {
        chargement = true;
        selectionnerSansCharger(code);
        chargement = false;
        chargerVol();
    }

    void chargerVol() {
        Vol v = (Vol) choixVol.getSelectedItem();
        if (v == null) return;
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.OCCUPATION_VOL).avec("codeVol", v.getCode())), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            List<OccupationSiege> occ = r.getDonnees();
            cabine.charger(v, occ);
            cabine.setSelection(null);
            majDetail(null, null);
            int libres = 0, occupes = 0, horsLigne = 0, mes = 0;
            for (OccupationSiege o : occ) {
                if (o.getEtat() == OccupationSiege.Etat.LIBRE) libres++;
                else if (o.getEtat() == OccupationSiege.Etat.OCCUPE) { occupes++; if (o.isReserveParMoi()) mes++; }
                else horsLigne++;
            }
            infoVol.setText(v.getCode() + " · " + v.libelleTrajet() + " · " + v.getTypeAvion() + " · départ "
                    + v.getDepart().format(PanneauVols.FORMAT));
            compteurs.setText("Places libres : " + libres + "    ·    Occupées : " + occupes
                    + (mes > 0 ? "  (dont " + mes + " à vous)" : "") + (horsLigne > 0 ? "    ·    Indisponibles (agence hors ligne) : " + horsLigne : "")
                    + "    ·    Cliquez sur une place occupée pour consulter le passager (authentification requise)");
            fenetre.majBarreEtat("Plan de cabine du vol " + v.getCode() + " chargé (vue consolidée)");
        });
    }

    private void majDetail(String siege, OccupationSiege o) {
        if (siege == null) {
            detailSiege.setText("<html><span style='color:#66768A'>Cliquez sur une place du plan.</span></html>");
            reserver.setEnabled(false);
            voirPassager.setEnabled(false);
            return;
        }
        Vol v = (Vol) choixVol.getSelectedItem();
        ConfigurationCabine cfg = v.configuration();
        String etat = o.getEtat() == OccupationSiege.Etat.LIBRE ? "<font color='#2E9E5B'><b>Libre</b></font>"
                : o.getEtat() == OccupationSiege.Etat.OCCUPE ? "<font color='#D64545'><b>Occupée</b></font>"
                : "<font color='#7A828C'><b>Indisponible</b></font>";
        String pos = cfg.estHublot(siege) ? "Hublot" : cfg.estCouloir(siege) ? "Couloir" : "Milieu";
        detailSiege.setText("<html><span style='font-size:20px'><b>" + siege + "</b></span><br>" + o.getClasse() + " · " + pos
                + "<br>État : " + etat + "<br>Tarif : " + Theme.fcfa(v.prixPour(o.getClasse()))
                + "<br>Agence : " + o.getAgenceProprietaire() + "</html>");
        reserver.setEnabled(o.getEtat() == OccupationSiege.Etat.LIBRE);
        voirPassager.setEnabled(o.getEtat() == OccupationSiege.Etat.OCCUPE);
    }

    private void clicSiege(String siege, OccupationSiege o) {
        cabine.setSelection(siege);
        majDetail(siege, o);
        if (o != null && o.getEtat() == OccupationSiege.Etat.OCCUPE && !Taches.synchrone) demanderInfosPassager();
        if (o != null && o.getEtat() == OccupationSiege.Etat.HORS_LIGNE)
            Taches.info(this, "Ce siège est géré par l'agence " + o.getAgenceProprietaire()
                    + ", actuellement injoignable. Il sera de nouveau disponible dès son retour en ligne.");
    }

    /** Sélectionne un siège par programme (utilisé par la recherche automatique et les tests). */
    public void selectionner(String siege) {
        cabine.setSelection(siege);
        majDetail(siege, cabine.getOccupation().get(siege));
    }

    public DialogueReservation creerDialogueReservation() {
        Vol v = (Vol) choixVol.getSelectedItem();
        String siege = cabine.getSelection();
        return new DialogueReservation(fenetre, v, siege, null, this::chargerVol);
    }

    private void ouvrirReservation() {
        if (cabine.getSelection() == null) return;
        creerDialogueReservation().setVisible(true);
    }

    public DialogueAuthentification creerDialogueAuthentification() {
        Vol v = (Vol) choixVol.getSelectedItem();
        return new DialogueAuthentification(fenetre, v.getCode(), cabine.getSelection());
    }

    /** Place occupée : authentification obligatoire avant d'afficher les données du passager. */
    private void demanderInfosPassager() {
        Vol v = (Vol) choixVol.getSelectedItem();
        String siege = cabine.getSelection();
        if (v == null || siege == null) return;
        DialogueAuthentification d = creerDialogueAuthentification();
        d.setVisible(true);
        if (!d.estValide()) return;
        Taches.executer(() -> demanderInfos(v.getCode(), siege, d.login(), d.motDePasse()), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            new DialogueInfoPassager(fenetre, r.getDonnees()).setVisible(true);
        });
    }

    public Reponse demanderInfos(String codeVol, String siege, String login, String mdp) {
        return fenetre.connexion().envoyer(new Requete(TypeRequete.INFOS_PASSAGER).avec("codeVol", codeVol)
                .avec("siege", siege).avec("login", login).avec("motDePasse", mdp));
    }

    /** Recherche distribuée d'une place libre puis sélection sur le plan. */
    void chercherPlace() {
        Vol v = (Vol) choixVol.getSelectedItem();
        if (v == null) return;
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.CHERCHER_PLACE_LIBRE)
                .avec("codeVol", v.getCode()).avec("classe", classeRecherche.getSelectedItem())
                .avec("preference", preference.getSelectedItem())), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            ResultatRecherche res = r.getDonnees();
            if (!res.trouve()) { Taches.info(this, String.join("\n", res.getTrace())); return; }
            selectionner(res.getSiege());
            fenetre.majBarreEtat("Place " + res.getSiege() + " proposée par l'agence " + res.getAgence());
        });
    }

    public Vol volSelectionne() { return (Vol) choixVol.getSelectedItem(); }

    public static String resume(Reservation r) { return r.getId() + " — " + r.nomPassager(); }
}
