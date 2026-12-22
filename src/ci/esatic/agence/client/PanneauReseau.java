package ci.esatic.agence.client;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.Modeles;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.ResultatRecherche;
import ci.esatic.agence.commun.Vol;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.List;

/** Supervision du réseau d'agences et démonstration de la recherche distribuée d'une place libre. */
public class PanneauReseau extends JPanel implements FenetrePrincipale.Ecran {

    private final FenetrePrincipale fenetre;
    private final JPanel cartes = new JPanel(new GridLayout(1, 3, 14, 0));
    final JComboBox<Vol> vol = new JComboBox<>();
    final JComboBox<String> classe = new JComboBox<>(new String[]{Modeles.CLASSE_AFFAIRES, Modeles.CLASSE_ECO});
    final JComboBox<String> preference = new JComboBox<>(new String[]{"Hublot", "Couloir", "Indifférent"});
    private final DefaultListModel<String> trace = new DefaultListModel<>();
    private final JLabel resultat = new JLabel(" ");
    final JButton reserver = Theme.bouton("Réserver cette place", Theme.SUCCES);
    private ResultatRecherche dernier;

    public PanneauReseau(FenetrePrincipale f) {
        super(new BorderLayout(0, 16));
        this.fenetre = f;
        setBackground(Theme.FOND);
        setBorder(Theme.marge(22, 24, 22, 24));

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        JPanel titres = new JPanel(new BorderLayout());
        titres.setOpaque(false);
        titres.add(Theme.titre("Réseau d'agences"), BorderLayout.NORTH);
        titres.add(Theme.sousTitre("Trois agences, un seul aéroport : chaque agence gère un bloc de rangs de chaque avion"), BorderLayout.SOUTH);
        JButton tester = Theme.boutonSecondaire("Tester le réseau");
        tester.addActionListener(e -> rafraichir());
        JPanel d = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        d.setOpaque(false);
        d.add(tester);
        haut.add(titres, BorderLayout.WEST);
        haut.add(d, BorderLayout.EAST);

        cartes.setOpaque(false);
        cartes.setPreferredSize(new Dimension(10, 170));

        JPanel recherche = Theme.carte(new BorderLayout(0, 12));
        JPanel ligne = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        ligne.setOpaque(false);
        ligne.add(Theme.libelle("RECHERCHE DISTRIBUÉE D'UNE PLACE LIBRE   "));
        vol.setPreferredSize(new Dimension(280, 34));
        ligne.add(new JLabel("Vol"));
        ligne.add(vol);
        ligne.add(new JLabel("Classe"));
        ligne.add(classe);
        ligne.add(new JLabel("Préférence"));
        ligne.add(preference);
        JButton chercher = Theme.bouton("Lancer la recherche", Theme.PRIMAIRE);
        chercher.addActionListener(e -> chercher());
        ligne.add(chercher);
        recherche.add(ligne, BorderLayout.NORTH);

        JList<String> l = new JList<>(trace);
        l.setFont(Theme.police(Font.PLAIN, 13));
        l.setFixedCellHeight(30);
        l.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JScrollPane sp = new JScrollPane(l);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDURE));
        recherche.add(sp, BorderLayout.CENTER);
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        resultat.setFont(Theme.police(Font.BOLD, 14));
        bas.add(resultat, BorderLayout.CENTER);
        reserver.setEnabled(false);
        reserver.addActionListener(e -> reserver());
        bas.add(reserver, BorderLayout.EAST);
        recherche.add(bas, BorderLayout.SOUTH);

        JPanel centre = new JPanel(new BorderLayout(0, 16));
        centre.setOpaque(false);
        centre.add(cartes, BorderLayout.NORTH);
        centre.add(recherche, BorderLayout.CENTER);
        add(haut, BorderLayout.NORTH);
        add(centre, BorderLayout.CENTER);
    }

    @Override public void rafraichir() {
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.ETAT_RESEAU)), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            cartes.removeAll();
            for (AgenceInfo a : r.<List<AgenceInfo>>getDonnees()) cartes.add(carteAgence(a));
            cartes.revalidate();
            cartes.repaint();
        });
        if (vol.getItemCount() == 0) {
            Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.LISTE_VOLS)), r -> {
                if (!r.isSucces()) return;
                for (Vol v : r.<List<Vol>>getDonnees()) vol.addItem(v);
            });
        }
    }

    private JComponent carteAgence(AgenceInfo a) {
        boolean locale = a.getId().equals(fenetre.connexion().getAgence().getId());
        JPanel c = Theme.carte(new BorderLayout(0, 6));
        JPanel t = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        t.setOpaque(false);
        t.add(new Voyant(a.isEnLigne() ? Theme.SUCCES : Theme.DANGER));
        JLabel nom = new JLabel(a.getNom());
        nom.setFont(Theme.police(Font.BOLD, 16));
        nom.setForeground(Theme.couleurAgence(a.getId()));
        t.add(nom);
        if (locale) t.add(Theme.badge("Vous êtes ici", Theme.PRIMAIRE));
        if (a.getId().equals(fenetre.connexion().getCoordinatrice())) t.add(Theme.badge("Coordinatrice", Theme.ACCENT));
        c.add(t, BorderLayout.NORTH);
        JLabel det = new JLabel("<html>Adresse : <b>" + a.getHote() + ":" + a.getPort() + "</b><br>"
                + "État : <b><font color='" + (a.isEnLigne() ? "#2E9E5B'>En ligne" : "#D64545'>Hors ligne (mode dégradé)") + "</font></b><br>"
                + "Latence : <b>" + (locale ? "—" : a.getLatenceMs() < 0 ? "—" : a.getLatenceMs() + " ms") + "</b><br>"
                + "Réservations stockées : <b>" + (a.getNbReservations() < 0 ? "—" : a.getNbReservations()) + "</b><br>"
                + "Dernière vérification : " + (locale ? "—" : a.getDerniereVerification()) + "</html>");
        det.setFont(Theme.police(Font.PLAIN, 13));
        c.add(det, BorderLayout.CENTER);
        return c;
    }

    void chercher() {
        Vol v = (Vol) vol.getSelectedItem();
        if (v == null) return;
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.CHERCHER_PLACE_LIBRE).avec("codeVol", v.getCode())
                .avec("classe", classe.getSelectedItem()).avec("preference", preference.getSelectedItem())), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            dernier = r.getDonnees();
            trace.clear();
            for (String s : dernier.getTrace()) trace.addElement(s);
            if (dernier.trouve()) {
                resultat.setForeground(Theme.SUCCES);
                resultat.setText("Place " + dernier.getSiege() + " (" + dernier.getClasse() + ", " + Theme.fcfa(dernier.getPrix())
                        + ") proposée par l'agence " + dernier.getAgence());
            } else {
                resultat.setForeground(Theme.DANGER);
                resultat.setText("Aucune place disponible pour ces critères.");
            }
            reserver.setEnabled(dernier.trouve());
        });
    }

    public DialogueReservation creerDialogueReservation() {
        return new DialogueReservation(fenetre, (Vol) vol.getSelectedItem(), dernier.getSiege(), null, () -> {
            reserver.setEnabled(false);
            resultat.setText("Réservation enregistrée — le siège est désormais occupé.");
        });
    }

    private void reserver() {
        if (dernier == null || !dernier.trouve()) return;
        creerDialogueReservation().setVisible(true);
    }

    public void selectionnerVol(String code) {
        for (int i = 0; i < vol.getItemCount(); i++) if (vol.getItemAt(i).getCode().equals(code)) vol.setSelectedIndex(i);
    }

    private static class Voyant extends JComponent {
        private final Color c;
        Voyant(Color c) { this.c = c; setPreferredSize(new Dimension(14, 14)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 60));
            g2.fillOval(0, 0, 14, 14);
            g2.setColor(c);
            g2.fillOval(3, 3, 8, 8);
        }
    }
}
