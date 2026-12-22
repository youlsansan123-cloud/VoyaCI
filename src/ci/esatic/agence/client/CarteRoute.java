package ci.esatic.agence.client;

import ci.esatic.agence.commun.Aeroport;
import ci.esatic.agence.commun.PlanDeVol;
import ci.esatic.agence.commun.PlanDeVol.PointRoute;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.List;

/** Carte simplifiée (projection équirectangulaire) affichant la route d'un plan de vol. */
public class CarteRoute extends JComponent {

    /** Trait de côte très simplifié (Afrique de l'Ouest, Maroc, péninsule ibérique, France). */
    private static final double[][] COTE = {
        {4.0, 9.7}, {4.3, 6.0}, {6.4, 3.4}, {6.4, 2.4}, {6.1, 1.2}, {5.6, -0.2}, {4.9, -1.8}, {5.1, -3.0},
        {5.3, -4.0}, {4.7, -6.6}, {4.4, -7.7}, {5.0, -9.0}, {6.3, -10.8}, {7.6, -12.9}, {8.5, -13.2}, {9.5, -13.7},
        {10.9, -15.0}, {12.4, -16.7}, {14.7, -17.4}, {16.0, -16.5}, {18.1, -16.0}, {20.8, -17.0}, {23.7, -15.9},
        {26.0, -14.5}, {27.7, -13.2}, {28.9, -11.0}, {30.4, -9.6}, {31.6, -9.7}, {33.6, -7.6}, {35.8, -5.8},
        {36.0, -5.6}, {37.0, -8.9}, {38.7, -9.5}, {41.1, -8.7}, {43.4, -8.2}, {43.5, -1.5}, {46.2, -1.2},
        {47.3, -2.5}, {48.4, -4.6}, {48.7, -1.6}, {49.6, -1.3}, {49.4, 0.2}, {50.0, 1.4}, {50.9, 1.6}, {51.1, 2.5}
    };

    private PlanDeVol plan;
    private double latMin, latMax, lonMin, lonMax;

    public CarteRoute() { setOpaque(true); }

    public void setPlan(PlanDeVol p) {
        this.plan = p;
        if (p != null && !p.getRoute().isEmpty()) {
            latMin = 90; latMax = -90; lonMin = 180; lonMax = -180;
            for (PointRoute r : p.getRoute()) {
                latMin = Math.min(latMin, r.getLatitude()); latMax = Math.max(latMax, r.getLatitude());
                lonMin = Math.min(lonMin, r.getLongitude()); lonMax = Math.max(lonMax, r.getLongitude());
            }
            double marge = Math.max(3.0, Math.max(latMax - latMin, lonMax - lonMin) * 0.25);
            latMin -= marge; latMax += marge; lonMin -= marge; lonMax += marge;
        }
        repaint();
    }

    private Point2D proj(double lat, double lon) {
        int w = getWidth(), h = getHeight();
        double sx = w / (lonMax - lonMin), sy = h / (latMax - latMin);
        double s = Math.min(sx, sy);
        double ox = (w - (lonMax - lonMin) * s) / 2, oy = (h - (latMax - latMin) * s) / 2;
        return new Point2D.Double(ox + (lon - lonMin) * s, oy + (latMax - lat) * s);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(new Color(0xDCEBF7));   // océan
        g2.fillRect(0, 0, getWidth(), getHeight());
        if (plan == null) { g2.dispose(); return; }

        // Terres : polygone fermé par l'est
        Path2D terre = new Path2D.Double();
        Point2D p0 = proj(COTE[0][0], COTE[0][1]);
        terre.moveTo(p0.getX(), p0.getY());
        for (double[] c : COTE) { Point2D p = proj(c[0], c[1]); terre.lineTo(p.getX(), p.getY()); }
        Point2D ne = proj(60, 40), se = proj(-10, 40);
        terre.lineTo(ne.getX(), ne.getY());
        terre.lineTo(se.getX(), se.getY());
        terre.closePath();
        g2.setColor(new Color(0xF4EFE3));
        g2.fill(terre);
        g2.setColor(new Color(0xC9BFA8));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(terre);

        // Graticule
        g2.setFont(Theme.police(Font.PLAIN, 10));
        g2.setStroke(new BasicStroke(0.6f));
        for (int lat = -10; lat <= 60; lat += 5) {
            Point2D a = proj(lat, lonMin), b = proj(lat, lonMax);
            g2.setColor(new Color(0, 0, 0, 22));
            g2.drawLine((int) a.getX(), (int) a.getY(), (int) b.getX(), (int) b.getY());
            g2.setColor(new Color(0, 0, 0, 90));
            g2.drawString(lat + "°" + (lat >= 0 ? "N" : "S"), 4, (int) a.getY() - 2);
        }
        for (int lon = -30; lon <= 40; lon += 5) {
            Point2D a = proj(latMin, lon), b = proj(latMax, lon);
            g2.setColor(new Color(0, 0, 0, 22));
            g2.drawLine((int) a.getX(), (int) a.getY(), (int) b.getX(), (int) b.getY());
        }
        // Aéroports du référentiel
        for (Aeroport a : Aeroport.tous().values()) {
            Point2D p = proj(a.getLatitude(), a.getLongitude());
            g2.setColor(new Color(0x8792A0));
            g2.fillOval((int) p.getX() - 3, (int) p.getY() - 3, 6, 6);
            g2.drawString(a.getCode(), (int) p.getX() + 5, (int) p.getY() + 12);
        }
        // Route
        List<PointRoute> r = plan.getRoute();
        Path2D chemin = new Path2D.Double();
        for (int i = 0; i < r.size(); i++) {
            Point2D p = proj(r.get(i).getLatitude(), r.get(i).getLongitude());
            if (i == 0) chemin.moveTo(p.getX(), p.getY()); else chemin.lineTo(p.getX(), p.getY());
        }
        g2.setColor(new Color(Theme.PRIMAIRE.getRed(), Theme.PRIMAIRE.getGreen(), Theme.PRIMAIRE.getBlue(), 60));
        g2.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(chemin);
        g2.setColor(Theme.PRIMAIRE);
        g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(chemin);
        g2.setFont(Theme.police(Font.BOLD, 11));
        for (PointRoute pt : r) {
            Point2D p = proj(pt.getLatitude(), pt.getLongitude());
            int x = (int) p.getX(), y = (int) p.getY();
            if (pt.isAeroport()) {
                g2.setColor(Theme.ACCENT);
                g2.fillOval(x - 7, y - 7, 14, 14);
                g2.setColor(Color.WHITE);
                g2.fillOval(x - 3, y - 3, 6, 6);
                g2.setColor(Theme.TEXTE);
                Aeroport a = Aeroport.parCode(pt.getNom());
                g2.drawString(a != null ? a.getVille() + " (" + a.getCode() + ")" : pt.getNom(), x + 10, y - 8);
            } else {
                g2.setColor(Color.WHITE);
                int[] xs = {x, x + 6, x, x - 6}, ys = {y - 7, y, y + 7, y};
                g2.fillPolygon(xs, ys, 4);
                g2.setColor(Theme.PRIMAIRE_FONCE);
                g2.drawPolygon(xs, ys, 4);
                g2.drawString(pt.getNom(), x + 9, y + 4);
            }
        }
        // Cartouche
        g2.setColor(new Color(255, 255, 255, 225));
        g2.fillRoundRect(10, getHeight() - 52, 250, 42, 10, 10);
        g2.setColor(Theme.TEXTE);
        g2.setFont(Theme.police(Font.BOLD, 12));
        g2.drawString("Route " + plan.getCodeVol() + " — FL" + plan.getNiveauVol(), 20, getHeight() - 34);
        g2.setFont(Theme.police(Font.PLAIN, 11));
        g2.drawString(plan.getDistanceKm() + " km · " + (r.size() - 2) + " points de report · fond de carte simplifié", 20, getHeight() - 18);
        g2.dispose();
    }
}
