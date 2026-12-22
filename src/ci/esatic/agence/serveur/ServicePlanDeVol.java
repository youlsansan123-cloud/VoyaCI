package ci.esatic.agence.serveur;

import ci.esatic.agence.commun.Aeroport;
import ci.esatic.agence.commun.ConfigurationCabine;
import ci.esatic.agence.commun.Pilote;
import ci.esatic.agence.commun.PlanDeVol;
import ci.esatic.agence.commun.PlanDeVol.PointRoute;
import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Utilisateur;
import ci.esatic.agence.commun.Vol;
import ci.esatic.agence.serveur.ServiceAuthentification.Session;
import ci.esatic.agence.serveur.donnees.Depot;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Plans de vol des pilotes : génération de la route (orthodromie découpée en points de report),
 * niveau de croisière, durée et carburant ; affectation de l'équipage ; acceptation par le commandant.
 */
public class ServicePlanDeVol {

    private static final double RAYON_TERRE_KM = 6371.0;
    private static final String[] NOMS_POINTS = {"ABIRA", "KONAM", "SASSA", "GUIRO", "BOUAK", "TIEMA", "LOKAP",
            "NIAKA", "DABOU", "KANGA", "SEGUE", "TOUBA", "MOPTI", "ROSSO", "AGDEZ", "TIRIS", "SOLEM", "AMLIR"};

    private final Depot depot;
    private final Journal journal;

    public ServicePlanDeVol(Depot depot, Journal journal) {
        this.depot = depot;
        this.journal = journal;
    }

    /** Distance orthodromique (formule de haversine). */
    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RAYON_TERRE_KM * Math.asin(Math.sqrt(a));
    }

    /** Point intermédiaire de l'orthodromie à la fraction f (0 = départ, 1 = arrivée). */
    private static double[] pointIntermediaire(double lat1, double lon1, double lat2, double lon2, double f) {
        double p1 = Math.toRadians(lat1), l1 = Math.toRadians(lon1), p2 = Math.toRadians(lat2), l2 = Math.toRadians(lon2);
        double d = distanceKm(lat1, lon1, lat2, lon2) / RAYON_TERRE_KM;
        double a = Math.sin((1 - f) * d) / Math.sin(d), b = Math.sin(f * d) / Math.sin(d);
        double x = a * Math.cos(p1) * Math.cos(l1) + b * Math.cos(p2) * Math.cos(l2);
        double y = a * Math.cos(p1) * Math.sin(l1) + b * Math.cos(p2) * Math.sin(l2);
        double z = a * Math.sin(p1) + b * Math.sin(p2);
        return new double[]{Math.toDegrees(Math.atan2(z, Math.sqrt(x * x + y * y))), Math.toDegrees(Math.atan2(y, x))};
    }

    /** Génère un plan de vol initial pour un vol. */
    public PlanDeVol generer(Vol v) {
        Aeroport o = Aeroport.parCode(v.getOrigine()), d = Aeroport.parCode(v.getDestination());
        ConfigurationCabine cfg = v.configuration();
        PlanDeVol p = new PlanDeVol(v.getCode());
        double dist = distanceKm(o.getLatitude(), o.getLongitude(), d.getLatitude(), d.getLongitude());
        int nbPoints = Math.max(1, (int) Math.round(dist / 550.0));
        List<PointRoute> route = new ArrayList<>();
        route.add(new PointRoute(o.getCode(), o.getLatitude(), o.getLongitude(), true));
        int graine = Math.abs(v.getCode().hashCode());
        for (int i = 1; i <= nbPoints; i++) {
            double[] pt = pointIntermediaire(o.getLatitude(), o.getLongitude(), d.getLatitude(), d.getLongitude(), i / (double) (nbPoints + 1));
            route.add(new PointRoute(NOMS_POINTS[(graine + i * 7) % NOMS_POINTS.length], pt[0], pt[1], false));
        }
        route.add(new PointRoute(d.getCode(), d.getLatitude(), d.getLongitude(), true));
        p.setRoute(route);
        p.setDistanceKm((int) Math.round(dist));
        recalculer(p, cfg, dist < 600 ? 250 : dist < 1500 ? 330 : dist < 3000 ? 370 : 390);
        p.setDateMaj(LocalDateTime.now());
        return p;
    }

    /** Recalcule durée et carburant pour un niveau de vol donné. */
    public static void recalculer(PlanDeVol p, ConfigurationCabine cfg, int niveauVol) {
        p.setNiveauVol(niveauVol);
        // Vitesse effective : légèrement meilleure en altitude, pénalité montée/descente de 25 min
        double facteur = 0.86 + (niveauVol - 250) / 1400.0;
        double vitesse = cfg.getVitesseCroisiereKmh() * Math.min(1.0, facteur);
        int duree = (int) Math.round(p.getDistanceKm() / vitesse * 60 + 25);
        p.setDureeMinutes(duree);
        double conso = cfg.getConsommationKgH() * (1.08 - (niveauVol - 250) / 2500.0);
        // délestage + 5 % de réserve de route + 30 min de réserve finale + 200 kg de roulage
        int carburant = (int) Math.round(conso * duree / 60.0 * 1.05 + cfg.getConsommationKgH() * 0.5 + 200);
        p.setCarburantKg((carburant + 49) / 50 * 50);
    }

    public PlanDeVol planDuVol(String codeVol) {
        PlanDeVol p = depot.planDeVol(codeVol);
        if (p == null) {
            Vol v = depot.vol(codeVol);
            if (v == null) throw new IllegalArgumentException("Vol inconnu : " + codeVol);
            p = generer(v);
            depot.enregistrerPlanDeVol(p);
        }
        return p;
    }

    /** Agents : tous les plans. Pilotes : uniquement les vols où ils sont affectés. */
    public List<PlanDeVol> plans(Session s) {
        Utilisateur u = s.getUtilisateur();
        List<PlanDeVol> l = new ArrayList<>();
        for (Vol v : depot.vols()) {
            PlanDeVol p = planDuVol(v.getCode());
            if (u.getRole() == Role.AGENT) l.add(p);
            else if (u.getRole() == Role.PILOTE && (u.getMatriculePilote().equals(p.getCommandant())
                    || u.getMatriculePilote().equals(p.getCopilote()))) l.add(p);
        }
        if (u.getRole() == Role.CLIENT) throw new SecurityException("Les plans de vol ne sont pas accessibles aux clients.");
        return l;
    }

    /** Mise à jour par le personnel : niveau de vol, équipage, remarques. */
    public PlanDeVol mettreAJour(String codeVol, Integer niveauVol, String commandant, String copilote,
                                 String remarques, Session s) {
        if (s.getUtilisateur().getRole() != Role.AGENT)
            throw new SecurityException("Seul le personnel de l'agence peut modifier un plan de vol.");
        Vol v = depot.vol(codeVol);
        PlanDeVol p = planDuVol(codeVol);
        if (commandant != null && commandant.equals(copilote))
            throw new IllegalArgumentException("Le commandant et le copilote doivent être deux personnes différentes.");
        for (String m : new String[]{commandant, copilote}) {
            if (m == null || m.isEmpty()) continue;
            Pilote pil = pilote(m);
            if (pil == null) throw new IllegalArgumentException("Pilote inconnu : " + m);
            if (!pil.qualifiePour(v.getTypeAvion()))
                throw new IllegalArgumentException(pil.nomComplet() + " n'est pas qualifié(e) sur " + v.getTypeAvion() + ".");
        }
        if (commandant != null && !commandant.isEmpty() && !pilote(commandant).estCommandant())
            throw new IllegalArgumentException("Le commandant de bord doit avoir le grade CDB.");
        if (niveauVol != null) {
            if (niveauVol < 150 || niveauVol > 410) throw new IllegalArgumentException("Niveau de vol hors plage (FL150 à FL410).");
            recalculer(p, v.configuration(), niveauVol);
        }
        p.setCommandant(commandant == null || commandant.isEmpty() ? null : commandant);
        p.setCopilote(copilote == null || copilote.isEmpty() ? null : copilote);
        if (remarques != null) p.setRemarques(remarques);
        p.setStatut(p.getCommandant() != null && p.getCopilote() != null ? PlanDeVol.PROPOSE : PlanDeVol.BROUILLON);
        p.setDateMaj(LocalDateTime.now());
        depot.enregistrerPlanDeVol(p);
        journal.info("Plan de vol " + codeVol + " mis à jour (FL" + p.getNiveauVol() + ", équipage "
                + p.getCommandant() + "/" + p.getCopilote() + ")");
        return p;
    }

    public PlanDeVol accepter(String codeVol, Session s) {
        Utilisateur u = s.getUtilisateur();
        PlanDeVol p = planDuVol(codeVol);
        if (u.getRole() != Role.PILOTE || !u.getMatriculePilote().equals(p.getCommandant()))
            throw new SecurityException("Seul le commandant de bord affecté peut accepter ce plan de vol.");
        p.setStatut(PlanDeVol.ACCEPTE);
        p.setDateMaj(LocalDateTime.now());
        depot.enregistrerPlanDeVol(p);
        journal.info("Plan de vol " + codeVol + " accepté par " + u.getMatriculePilote());
        return p;
    }

    public Pilote pilote(String matricule) {
        for (Pilote p : depot.pilotes()) if (p.getMatricule().equals(matricule)) return p;
        return null;
    }
}
