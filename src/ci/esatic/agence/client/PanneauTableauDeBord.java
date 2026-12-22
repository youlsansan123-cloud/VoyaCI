package ci.esatic.agence.client;

import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.ResultatRecherche.TableauDeBord;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.Map;

/** Tableau de bord du personnel : indicateurs clés et remplissage consolidé des vols. */
public class PanneauTableauDeBord extends JPanel implements FenetrePrincipale.Ecran {

    private final FenetrePrincipale fenetre;
    private final JLabel[] valeurs = new JLabel[4];
    private final JLabel[] details = new JLabel[4];
    private final Graphique graphique = new Graphique();
    private final JPanel operations = new JPanel(new GridLayout(0, 1, 0, 4));

    public PanneauTableauDeBord(FenetrePrincipale f) {
        super(new BorderLayout(0, 16));
        this.fenetre = f;
        setBackground(Theme.FOND);
        setBorder(Theme.marge(22, 24, 22, 24));
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(Theme.titre("Tableau de bord"), BorderLayout.NORTH);
        haut.add(Theme.sousTitre("Vue consolidée sur les trois agences du réseau — semaine du 14 au 18 décembre 2026"), BorderLayout.SOUTH);

        JPanel tuiles = new JPanel(new GridLayout(1, 4, 14, 0));
        tuiles.setOpaque(false);
        String[] titres = {"Vols programmés", "Taux de remplissage", "Réservations de l'agence", "Agences en ligne"};
        Color[] couleurs = {Theme.PRIMAIRE, Theme.SUCCES, Theme.ACCENT, new Color(0x7B4FC9)};
        for (int i = 0; i < 4; i++) {
            JPanel t = Theme.carte(new BorderLayout(0, 4));
            JLabel ti = Theme.libelle(titres[i].toUpperCase());
            valeurs[i] = new JLabel("—");
            valeurs[i].setFont(Theme.police(Font.BOLD, 30));
            valeurs[i].setForeground(couleurs[i]);
            details[i] = Theme.sousTitre(" ");
            t.add(ti, BorderLayout.NORTH);
            t.add(valeurs[i], BorderLayout.CENTER);
            t.add(details[i], BorderLayout.SOUTH);
            tuiles.add(t);
        }

        JPanel bas = new JPanel(new BorderLayout(14, 0));
        bas.setOpaque(false);
        JPanel cGraph = Theme.carte(new BorderLayout(0, 8));
        cGraph.add(Theme.libelle("TAUX DE REMPLISSAGE PAR VOL (TOUTES AGENCES)"), BorderLayout.NORTH);
        cGraph.add(graphique, BorderLayout.CENTER);
        JPanel cOps = Theme.carte(new BorderLayout(0, 8));
        cOps.setPreferredSize(new Dimension(380, 10));
        cOps.add(Theme.libelle("DERNIÈRES OPÉRATIONS DE L'AGENCE"), BorderLayout.NORTH);
        operations.setOpaque(false);
        JPanel conteneur = new JPanel(new BorderLayout());
        conteneur.setOpaque(false);
        conteneur.add(operations, BorderLayout.NORTH);
        cOps.add(conteneur, BorderLayout.CENTER);
        bas.add(cGraph, BorderLayout.CENTER);
        bas.add(cOps, BorderLayout.EAST);

        JPanel centre = new JPanel(new BorderLayout(0, 16));
        centre.setOpaque(false);
        centre.add(tuiles, BorderLayout.NORTH);
        centre.add(bas, BorderLayout.CENTER);
        add(haut, BorderLayout.NORTH);
        add(centre, BorderLayout.CENTER);
    }

    @Override public void rafraichir() {
        Taches.executer(() -> fenetre.connexion().envoyer(new Requete(TypeRequete.TABLEAU_DE_BORD)), r -> {
            if (!r.isSucces()) { Taches.erreur(this, r.getMessage()); return; }
            TableauDeBord t = r.getDonnees();
            valeurs[0].setText(String.valueOf(t.nbVols));
            details[0].setText(t.placesTotales + " sièges au total");
            valeurs[1].setText(Math.round(100.0 * t.placesOccupees / Math.max(1, t.placesTotales)) + " %");
            details[1].setText(t.placesOccupees + " sièges réservés sur le réseau");
            valeurs[2].setText(String.valueOf(t.nbReservationsLocales));
            details[2].setText("CA : " + Theme.fcfa(t.chiffreAffairesLocal));
            valeurs[3].setText(t.agencesEnLigne + " / " + t.agencesTotal);
            details[3].setText(t.plansTotal > 0 ? t.plansAcceptes + " / " + t.plansTotal + " plans de vol acceptés" : "Réseau opérationnel");
            graphique.donnees = t.tauxRemplissageParVol;
            graphique.repaint();
            operations.removeAll();
            if (t.dernieresOperations.isEmpty()) operations.add(Theme.sousTitre("Aucune opération depuis le démarrage du serveur."));
            for (String op : t.dernieresOperations) {
                JLabel l = new JLabel(op);
                l.setFont(Theme.police(Font.PLAIN, 12));
                l.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, Theme.PRIMAIRE),
                        BorderFactory.createEmptyBorder(4, 8, 4, 4)));
                operations.add(l);
            }
            operations.revalidate();
            fenetre.majBarreEtat("Tableau de bord actualisé");
        });
    }

    /** Histogramme simple dessiné avec Java2D. */
    private static class Graphique extends JComponent {
        Map<String, Integer> donnees;

        @Override protected void paintComponent(Graphics g) {
            if (donnees == null || donnees.isEmpty()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight(), gauche = 40, bas = 30, haut = 10;
            int zoneH = h - bas - haut;
            g2.setFont(Theme.police(Font.PLAIN, 11));
            for (int p = 0; p <= 100; p += 25) {
                int y = haut + zoneH - zoneH * p / 100;
                g2.setColor(new Color(0xEDF1F5));
                g2.drawLine(gauche, y, w - 6, y);
                g2.setColor(Theme.TEXTE_SECONDAIRE);
                g2.drawString(p + "%", 4, y + 4);
            }
            int n = donnees.size(), i = 0;
            double pas = (w - gauche - 10) / (double) n;
            for (Map.Entry<String, Integer> e : donnees.entrySet()) {
                int bh = zoneH * e.getValue() / 100;
                int x = (int) (gauche + i * pas + pas * 0.18), bw = (int) (pas * 0.64);
                Color c = e.getValue() >= 75 ? Theme.DANGER : e.getValue() >= 55 ? Theme.ACCENT : Theme.SUCCES;
                g2.setColor(c);
                g2.fillRoundRect(x, haut + zoneH - bh, bw, bh, 6, 6);
                g2.setColor(Theme.TEXTE);
                String v = e.getValue() + "%";
                g2.drawString(v, x + bw / 2 - g2.getFontMetrics().stringWidth(v) / 2, haut + zoneH - bh - 4);
                g2.setColor(Theme.TEXTE_SECONDAIRE);
                g2.drawString(e.getKey(), x + bw / 2 - g2.getFontMetrics().stringWidth(e.getKey()) / 2, h - 10);
                i++;
            }
            g2.dispose();
        }
    }
}
