package ci.esatic.agence.serveur;

import ci.esatic.agence.commun.Indisponibilite;
import ci.esatic.agence.commun.Pilote;
import ci.esatic.agence.commun.ResultatPlanning;
import ci.esatic.agence.commun.ResultatPlanning.Affectation;
import ci.esatic.agence.commun.Vol;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Optimisation des plans de vol à partir de N vols et P pilotes.
 *
 * <p>Chaque vol est une rotation (aller + escale + retour à Abidjan) qui exige un commandant de bord
 * (CDB) et un copilote (OPL ou CDB) qualifiés sur l'appareil. Contraintes dures :</p>
 * <ul>
 *   <li>C1 — qualification sur le type d'avion ;</li>
 *   <li>C2 — grade : le commandant doit être CDB ;</li>
 *   <li>C3 — indisponibilités déclarées (congés, simulateur, visite médicale…) ;</li>
 *   <li>C4 — pas de chevauchement et repos minimal de 10 h entre deux services ;</li>
 *   <li>C5 — au plus 36 h de vol sur la période planifiée.</li>
 * </ul>
 * <p>Méthode : recherche en profondeur avec retour arrière (backtracking), heuristique
 * « vol le plus contraint d'abord » et pilotes les moins chargés d'abord ; puis amélioration
 * locale de l'équité (réduction de l'écart-type des heures de vol).</p>
 */
public class OptimiseurPlanning {

    static final long REPOS_MIN_HEURES = 10;
    static final double MAX_HEURES_PERIODE = 36.0;
    private static final long LIMITE_NOEUDS = 500_000;

    /** Service d'équipage correspondant à la rotation d'un vol. */
    static class Service {
        final Vol vol;
        final LocalDateTime debut;
        final LocalDateTime fin;
        final double heuresVol;

        Service(Vol v) {
            this.vol = v;
            long duree = v.dureeMinutes();
            this.debut = v.getDepart().minusMinutes(60);
            this.fin = v.getArrivee().plusMinutes(60 + duree + 30);
            this.heuresVol = 2.0 * duree / 60.0;
        }
    }

    private List<Pilote> pilotes;
    private List<Indisponibilite> indisponibilites;
    private Map<String, List<Service>> planning;
    private Map<String, Double> heures;
    private Service[] ordre;
    private String[][] choix;      // [i] = {commandant, copilote}
    private String[][] meilleur;
    private int meilleurNonCouverts;
    private long noeuds;

    public ResultatPlanning optimiser(List<Vol> vols, List<Pilote> pilotes, List<Indisponibilite> indisponibilites) {
        long t0 = System.currentTimeMillis();
        this.pilotes = pilotes;
        this.indisponibilites = indisponibilites;
        this.planning = new HashMap<>();
        this.heures = new HashMap<>();
        for (Pilote p : pilotes) { planning.put(p.getMatricule(), new ArrayList<>()); heures.put(p.getMatricule(), 0.0); }

        ResultatPlanning res = new ResultatPlanning();
        res.setIndisponibilitesPrises(indisponibilites.size());
        res.getJournal().add("Données : " + vols.size() + " vols, " + pilotes.size() + " pilotes, "
                + indisponibilites.size() + " indisponibilités");

        // Heuristique MRV : on traite d'abord les vols ayant le moins d'équipages possibles
        List<Service> services = new ArrayList<>();
        for (Vol v : vols) services.add(new Service(v));
        Map<Service, Integer> candidats = new HashMap<>();
        for (Service s : services) {
            int c = 0, o = 0;
            for (Pilote p : pilotes) {
                if (!compatibleStatique(p, s)) continue;
                if (p.estCommandant()) c++;
                o++;
            }
            candidats.put(s, c * Math.max(0, o - 1));
        }
        services.sort(Comparator.comparingInt((Service s) -> candidats.get(s)).thenComparing(s -> s.debut));
        ordre = services.toArray(new Service[0]);
        res.getJournal().add("Ordre de traitement (vol le plus contraint d'abord) : "
                + String.join(", ", services.stream().map(s -> s.vol.getCode() + "[" + candidats.get(s) + "]").toArray(String[]::new)));

        choix = new String[ordre.length][2];
        meilleur = null;
        meilleurNonCouverts = Integer.MAX_VALUE;
        noeuds = 0;
        rechercher(0, 0);
        res.getJournal().add("Recherche arborescente : " + noeuds + " nœuds explorés, "
                + (ordre.length - meilleurNonCouverts) + "/" + ordre.length + " vols couverts");

        // Reconstruction de la meilleure solution
        reinitialiser();
        if (meilleur != null) {
            for (int i = 0; i < ordre.length; i++) {
                if (meilleur[i][0] != null) affecter(ordre[i], meilleur[i][0], meilleur[i][1]);
                choix[i] = meilleur[i].clone();
            }
        }
        int ameliorations = ameliorerEquite();
        res.getJournal().add("Amélioration locale de l'équité : " + ameliorations + " échange(s) appliqué(s)");

        // Construction du résultat trié chronologiquement
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < ordre.length; i++) idx.add(i);
        idx.sort(Comparator.comparing(i -> ordre[i].debut));
        for (int i : idx) {
            Service s = ordre[i];
            if (choix[i][0] == null) {
                res.getVolsNonCouverts().add(s.vol.getCode());
                res.getJournal().add("⚠ Vol " + s.vol.getCode() + " non couvert : aucun équipage compatible");
            } else {
                res.getAffectations().add(new Affectation(s.vol.getCode(), s.vol.libelleTrajet(), s.vol.getTypeAvion(),
                        s.debut, s.fin, choix[i][0], choix[i][1]));
            }
        }
        for (Pilote p : pilotes) {
            res.getHeuresParPilote().put(p.getMatricule(), Math.round(heures.get(p.getMatricule()) * 10) / 10.0);
            res.getNomsPilotes().put(p.getMatricule(), p.nomComplet() + " (" + p.getGrade() + ")");
        }
        res.setEcartTypeHeures(Math.round(ecartType() * 100) / 100.0);
        res.setNoeudsExplores(noeuds);
        res.setDureeCalculMs(System.currentTimeMillis() - t0);
        return res;
    }

    // ------------------------------------------------------------ contraintes
    private boolean indisponible(Pilote p, Service s) {
        for (Indisponibilite i : indisponibilites) {
            if (!i.getMatricule().equals(p.getMatricule())) continue;
            if (i.couvre(s.debut.toLocalDate()) || i.couvre(s.fin.toLocalDate())) return true;
        }
        return false;
    }

    /** Contraintes ne dépendant pas des autres affectations (C1, C3). */
    private boolean compatibleStatique(Pilote p, Service s) {
        return p.qualifiePour(s.vol.getTypeAvion()) && !indisponible(p, s);
    }

    /** Contraintes dynamiques (C4, C5) vis-à-vis des services déjà affectés. */
    private boolean compatible(Pilote p, Service s) {
        if (!compatibleStatique(p, s)) return false;
        if (heures.get(p.getMatricule()) + s.heuresVol > MAX_HEURES_PERIODE) return false;
        for (Service autre : planning.get(p.getMatricule())) {
            LocalDateTime finAutreRepos = autre.fin.plusHours(REPOS_MIN_HEURES);
            LocalDateTime finSRepos = s.fin.plusHours(REPOS_MIN_HEURES);
            boolean disjoint = !s.debut.isBefore(finAutreRepos) || !autre.debut.isBefore(finSRepos);
            if (!disjoint) return false;
        }
        return true;
    }

    private void affecter(Service s, String cdt, String opl) {
        planning.get(cdt).add(s);
        planning.get(opl).add(s);
        heures.merge(cdt, s.heuresVol, Double::sum);
        heures.merge(opl, s.heuresVol, Double::sum);
    }

    private void retirer(Service s, String cdt, String opl) {
        planning.get(cdt).remove(s);
        planning.get(opl).remove(s);
        heures.merge(cdt, -s.heuresVol, Double::sum);
        heures.merge(opl, -s.heuresVol, Double::sum);
    }

    private void reinitialiser() {
        for (Pilote p : pilotes) { planning.get(p.getMatricule()).clear(); heures.put(p.getMatricule(), 0.0); }
    }

    private List<Pilote> parCharge(List<Pilote> l) {
        List<Pilote> c = new ArrayList<>(l);
        c.sort(Comparator.comparingDouble(p -> heures.get(p.getMatricule())));
        return c;
    }

    // ------------------------------------------------------------ backtracking
    private boolean rechercher(int i, int nonCouverts) {
        noeuds++;
        if (noeuds > LIMITE_NOEUDS || nonCouverts >= meilleurNonCouverts) return false;
        if (i == ordre.length) {
            meilleurNonCouverts = nonCouverts;
            meilleur = new String[ordre.length][];
            for (int k = 0; k < ordre.length; k++) meilleur[k] = choix[k].clone();
            return nonCouverts == 0;
        }
        Service s = ordre[i];
        List<Pilote> cdts = new ArrayList<>(), opls = new ArrayList<>();
        for (Pilote p : pilotes) {
            if (!compatible(p, s)) continue;
            if (p.estCommandant()) cdts.add(p);
            opls.add(p);
        }
        // Copilotes : on préfère les OPL, puis les CDB les moins chargés
        List<Pilote> oplsTries = parCharge(opls);
        oplsTries.sort(Comparator.comparing(Pilote::estCommandant));
        for (Pilote c : parCharge(cdts)) {
            for (Pilote o : oplsTries) {
                if (o == c) continue;
                affecter(s, c.getMatricule(), o.getMatricule());
                choix[i][0] = c.getMatricule();
                choix[i][1] = o.getMatricule();
                boolean termine = rechercher(i + 1, nonCouverts);
                retirer(s, c.getMatricule(), o.getMatricule());
                if (termine) return true;
                if (noeuds > LIMITE_NOEUDS) return false;
            }
        }
        // Dernier recours : laisser ce vol non couvert
        choix[i][0] = null;
        choix[i][1] = null;
        return rechercher(i + 1, nonCouverts + 1);
    }

    // ----------------------------------------------------------- équité
    private double ecartType() {
        double somme = 0, n = 0;
        for (double h : heures.values()) { somme += h; n++; }
        double moyenne = somme / n, var = 0;
        for (double h : heures.values()) var += (h - moyenne) * (h - moyenne);
        return Math.sqrt(var / n);
    }

    /** Remplace un membre d'équipage par un pilote moins chargé tant que l'écart-type diminue. */
    private int ameliorerEquite() {
        int nb = 0;
        boolean progres = true;
        int tours = 0;
        while (progres && tours++ < 50) {
            progres = false;
            for (int i = 0; i < ordre.length; i++) {
                if (choix[i][0] == null) continue;
                for (int role = 0; role < 2; role++) {
                    double avant = ecartType();
                    String actuel = choix[i][role], autre = choix[i][1 - role];
                    Service s = ordre[i];
                    retirer(s, choix[i][0], choix[i][1]);
                    String meilleurRemplacant = null;
                    double meilleurEcart = avant - 1e-9;
                    for (Pilote p : pilotes) {
                        if (p.getMatricule().equals(actuel) || p.getMatricule().equals(autre)) continue;
                        if (role == 0 && !p.estCommandant()) continue;
                        if (!compatible(p, s)) continue;
                        String cdt = role == 0 ? p.getMatricule() : autre, opl = role == 0 ? autre : p.getMatricule();
                        affecter(s, cdt, opl);
                        double e = ecartType();
                        retirer(s, cdt, opl);
                        if (e < meilleurEcart) { meilleurEcart = e; meilleurRemplacant = p.getMatricule(); }
                    }
                    if (meilleurRemplacant != null) choix[i][role] = meilleurRemplacant;
                    affecter(s, choix[i][0], choix[i][1]);
                    if (meilleurRemplacant != null) { nb++; progres = true; }
                }
            }
        }
        return nb;
    }

    static long heuresEntre(LocalDateTime a, LocalDateTime b) { return Duration.between(a, b).toHours(); }
}
