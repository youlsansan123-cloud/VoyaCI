package ci.esatic.agence.client;

import ci.esatic.agence.commun.ConfigurationCabine;
import ci.esatic.agence.commun.OccupationSiege;
import ci.esatic.agence.commun.Vol;

import javax.swing.JComponent;
import javax.swing.ToolTipManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Graphique interactif de la composition de l'avion (vue de dessus, nez à gauche), dessiné avec
 * Java2D. Les places sont différenciées par des codes de couleur ; un clic sur une place notifie
 * l'écouteur avec le siège et son état.
 */
public class PanneauCabine extends JComponent {

    private static final int H_SIEGE = 23, L_ECO = 23, L_AFF = 30, PAS_ECO = 27, PAS_AFF = 38, ALLEE = 18;
    private static final int X0 = 168, Y0 = 112;
    private double echelle = 1.0;
    private double decalageX = 0, decalageY = 0;

    private Vol vol;
    private ConfigurationCabine cfg;
    private final Map<String, OccupationSiege> occupation = new HashMap<>();
    private final Map<String, Rectangle> zones = new LinkedHashMap<>();
    private final Map<Character, Integer> yLettre = new HashMap<>();
    private String selection;
    private BiConsumer<String, OccupationSiege> ecouteur;
    private int hauteurCabine;
    private int largeurTotale, hauteurTotale;
    private int largeurCabine;

    public PanneauCabine() {
        setBackground(Color.WHITE);
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                String s = siegeEn(e.getX(), e.getY());
                if (s != null && ecouteur != null) ecouteur.accept(s, occupation.get(s));
            }
        });
    }

    public void setEcouteur(BiConsumer<String, OccupationSiege> e) { this.ecouteur = e; }

    public void charger(Vol v, List<OccupationSiege> occ) {
        this.vol = v;
        this.cfg = v.configuration();
        occupation.clear();
        for (OccupationSiege o : occ) occupation.put(o.getSiege(), o);
        calculerGeometrie();
        revalidate();
        repaint();
    }

    public void setSelection(String s) { selection = s; repaint(); }
    public String getSelection() { return selection; }
    public Map<String, OccupationSiege> getOccupation() { return occupation; }

    private int pas(int rang) { return cfg.estAffaires(rang) ? PAS_AFF : PAS_ECO; }

    private void calculerGeometrie() {
        yLettre.clear();
        int y = Y0;
        for (char c : cfg.getDispositionEco().toCharArray()) {
            if (c == '|') { y += ALLEE; continue; }
            yLettre.put(c, y);
            y += H_SIEGE + 3;
        }
        hauteurCabine = y - Y0;
        zones.clear();
        int x = X0;
        for (int r = 1; r <= cfg.totalRangs(); r++) {
            if (r == cfg.getRangsAffaires() + 1) x += 26; // office (galley) entre les classes
            int l = cfg.estAffaires(r) ? L_AFF : L_ECO;
            for (char c : cfg.dispositionDuRang(r).toCharArray()) {
                if (c == '|') continue;
                zones.put(r + String.valueOf(c), new Rectangle(x, yLettre.get(c), l, H_SIEGE));
            }
            x += pas(r);
        }
        largeurCabine = x - X0;
        largeurTotale = X0 + largeurCabine + 175;
        hauteurTotale = Y0 * 2 + hauteurCabine + 24;
        setPreferredSize(new Dimension(600, 330));
    }

    private String siegeEn(int xe, int ye) {
        double x = (xe - decalageX) / echelle, y = (ye - decalageY) / echelle;
        for (Map.Entry<String, Rectangle> e : zones.entrySet()) if (e.getValue().contains(x, y)) return e.getKey();
        return null;
    }

    @Override public String getToolTipText(MouseEvent e) {
        String s = siegeEn(e.getX(), e.getY());
        if (s == null) return null;
        OccupationSiege o = occupation.get(s);
        String etat = o == null ? "?" : o.getEtat() == OccupationSiege.Etat.LIBRE ? "Libre"
                : o.getEtat() == OccupationSiege.Etat.OCCUPE ? (o.isReserveParMoi() ? "Votre réservation" : "Occupée") : "Agence hors ligne";
        return "<html><b>Siège " + s + "</b> — " + (o == null ? "" : o.getClasse()) + "<br>" + etat
                + (o == null ? "" : "<br>Géré par l'agence " + o.getAgenceProprietaire()) + "</html>";
    }

    public static Color couleur(OccupationSiege o) {
        if (o == null) return Theme.SIEGE_HORS_LIGNE;
        switch (o.getEtat()) {
            case LIBRE: return ci.esatic.agence.commun.Modeles.CLASSE_AFFAIRES.equals(o.getClasse()) ? Theme.SIEGE_LIBRE_AFFAIRES : Theme.SIEGE_LIBRE;
            case OCCUPE: return o.isReserveParMoi() ? Theme.SIEGE_MOI : Theme.SIEGE_OCCUPE;
            default: return Theme.SIEGE_HORS_LIGNE;
        }
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRect(0, 0, getWidth(), getHeight());
        if (cfg == null) { g2.dispose(); return; }
        // Mise à l'échelle pour que l'avion entier tienne dans la zone visible
        echelle = Math.min(1.15, Math.min(getWidth() / (double) largeurTotale, getHeight() / (double) hauteurTotale));
        decalageX = (getWidth() - largeurTotale * echelle) / 2;
        decalageY = (getHeight() - hauteurTotale * echelle) / 2;
        g2.translate(decalageX, decalageY);
        g2.scale(echelle, echelle);

        int haut = Y0 - 34, bas = Y0 + hauteurCabine + 22, milieu = (haut + bas) / 2;
        int debut = X0 - 40, fin = X0 + largeurCabine + 20;

        // Ailes (derrière le fuselage)
        int xAile = X0 + (int) (largeurCabine * 0.36), lAile = (int) (largeurCabine * 0.26);
        g2.setColor(new Color(0xD5DEE8));
        GeneralPath ailes = new GeneralPath();
        ailes.moveTo(xAile, haut + 4); ailes.lineTo(xAile + lAile * 0.75, haut - 70); ailes.lineTo(xAile + lAile * 1.05, haut - 70);
        ailes.lineTo(xAile + lAile, haut + 4); ailes.closePath();
        ailes.moveTo(xAile, bas - 4); ailes.lineTo(xAile + lAile * 0.75, bas + 70); ailes.lineTo(xAile + lAile * 1.05, bas + 70);
        ailes.lineTo(xAile + lAile, bas - 4); ailes.closePath();
        // empennage
        ailes.moveTo(fin + 30, haut + 10); ailes.lineTo(fin + 90, haut - 34); ailes.lineTo(fin + 108, haut - 34); ailes.lineTo(fin + 92, haut + 14); ailes.closePath();
        ailes.moveTo(fin + 30, bas - 10); ailes.lineTo(fin + 90, bas + 34); ailes.lineTo(fin + 108, bas + 34); ailes.lineTo(fin + 92, bas - 14); ailes.closePath();
        g2.fill(ailes);
        // réacteurs
        g2.setColor(new Color(0xBAC6D3));
        g2.fill(new RoundRectangle2D.Double(xAile + lAile * 0.18, haut - 44, 46, 18, 10, 10));
        g2.fill(new RoundRectangle2D.Double(xAile + lAile * 0.18, bas + 26, 46, 18, 10, 10));

        // Fuselage
        GeneralPath fus = new GeneralPath();
        fus.moveTo(debut, haut);
        fus.lineTo(fin, haut);
        fus.curveTo(fin + 70, haut, fin + 120, milieu - 8, fin + 128, milieu);
        fus.curveTo(fin + 120, milieu + 8, fin + 70, bas, fin, bas);
        fus.lineTo(debut, bas);
        fus.curveTo(debut - 70, bas, debut - 110, milieu + 30, debut - 112, milieu);
        fus.curveTo(debut - 110, milieu - 30, debut - 70, haut, debut, haut);
        fus.closePath();
        g2.setPaint(new GradientPaint(0, haut, new Color(0xF7F9FC), 0, bas, new Color(0xE9EEF4)));
        g2.fill(fus);
        g2.setColor(new Color(0x9AA8B8));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(fus);
        // poste de pilotage
        g2.setColor(new Color(0x9CC3E6));
        GeneralPath cockpit = new GeneralPath();
        cockpit.moveTo(debut - 78, milieu - 22); cockpit.quadTo(debut - 96, milieu, debut - 78, milieu + 22);
        cockpit.lineTo(debut - 62, milieu + 18); cockpit.quadTo(debut - 74, milieu, debut - 62, milieu - 18); cockpit.closePath();
        g2.fill(cockpit);
        g2.setColor(Theme.TEXTE_SECONDAIRE);
        g2.setFont(Theme.police(Font.BOLD, 10));
        g2.drawString("POSTE", debut - 50, milieu - 4);
        g2.drawString("PILOTAGE", debut - 56, milieu + 10);

        // Allées et office
        g2.setColor(new Color(0xFFFFFF));
        // libellés des rangs + bande de couleur de l'agence propriétaire
        g2.setFont(Theme.police(Font.BOLD, 10));
        for (int r = 1; r <= cfg.totalRangs(); r++) {
            Rectangle z = null;
            String proprio = null;
            for (char c : cfg.dispositionDuRang(r).toCharArray()) {
                if (c == '|') continue;
                z = zones.get(r + String.valueOf(c));
                OccupationSiege o = occupation.get(r + String.valueOf(c));
                if (o != null) proprio = o.getAgenceProprietaire();
                break;
            }
            if (z == null) continue;
            String t = String.valueOf(r);
            g2.setColor(Theme.TEXTE_SECONDAIRE);
            g2.drawString(t, z.x + z.width / 2 - g2.getFontMetrics().stringWidth(t) / 2, Y0 - 14);
            if (proprio != null) {
                g2.setColor(Theme.couleurAgence(proprio));
                g2.fillRect(z.x - 2, Y0 - 9, pas(r) - 2, 4);
            }
        }
        // lettres des colonnes
        for (Map.Entry<Character, Integer> e : yLettre.entrySet()) {
            g2.setColor(Theme.TEXTE_SECONDAIRE);
            g2.drawString(String.valueOf(e.getKey()), X0 - 22, e.getValue() + 16);
        }
        // séparation affaires / économique
        int xGalley = zones.get((cfg.getRangsAffaires() + 1) + "A").x - 18;
        g2.setColor(new Color(0xC9D3DE));
        g2.fillRoundRect(xGalley - 4, Y0 + 2, 10, hauteurCabine - 6, 6, 6);

        // Sièges
        g2.setFont(Theme.police(Font.BOLD, 10));
        for (Map.Entry<String, Rectangle> e : zones.entrySet()) {
            Rectangle z = e.getValue();
            OccupationSiege o = occupation.get(e.getKey());
            Color c = couleur(o);
            g2.setColor(c.darker());
            g2.fillRoundRect(z.x, z.y, 6, z.height, 6, 6);                  // dossier
            g2.setColor(c);
            g2.fillRoundRect(z.x + 3, z.y, z.width - 3, z.height, 8, 8);    // assise
            g2.setColor(Color.WHITE);
            String l = String.valueOf(ConfigurationCabine.lettreDe(e.getKey()));
            g2.drawString(l, z.x + 3 + (z.width - 3) / 2 - g2.getFontMetrics().stringWidth(l) / 2, z.y + 16);
            if (e.getKey().equals(selection)) {
                g2.setColor(new Color(0x111827));
                g2.setStroke(new BasicStroke(2.6f));
                g2.drawRoundRect(z.x - 3, z.y - 3, z.width + 6, z.height + 6, 10, 10);
            }
        }
        // libellés de classes
        g2.setFont(Theme.police(Font.BOLD, 11));
        g2.setColor(Theme.TEXTE_SECONDAIRE);
        g2.drawString("CLASSE AFFAIRES", X0, bas + 16 > getHeight() ? bas - 2 : bas - 4 + 0);
        g2.drawString("CLASSE ÉCONOMIQUE", xGalley + 20, bas - 4);
        g2.setFont(Theme.police(Font.PLAIN, 11));
        g2.drawString(vol.getTypeAvion() + " — " + cfg.nombreSieges() + " sièges", fin - 120, haut - 8);
        g2.dispose();
    }
}
