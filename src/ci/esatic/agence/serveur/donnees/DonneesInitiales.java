package ci.esatic.agence.serveur.donnees;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.ConfigurationCabine;
import ci.esatic.agence.commun.Indisponibilite;
import ci.esatic.agence.commun.Pilote;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.Role;
import ci.esatic.agence.commun.Utilisateur;
import ci.esatic.agence.commun.Vol;
import ci.esatic.agence.serveur.Partition;
import ci.esatic.agence.serveur.ServiceAuthentification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Peuplement déterministe d'une base vide : 13 vols au départ d'Abidjan, comptes de démonstration
 * (agents, clients, pilotes), 10 pilotes, indisponibilités réparties sur les 3 agences et
 * réservations initiales dans le quota de sièges de l'agence.
 */
public final class DonneesInitiales {

    private static final String[] PRENOMS = {
            "Yao", "Aya", "Koffi", "Adjoua", "Kouadio", "Akissi", "Ibrahim", "Mariam",
            "Seydou", "Fatoumata", "Jean-Baptiste", "Marie-Laure", "Moussa", "Awa", "Serge", "Nadège",
            "Hervé", "Christelle", "Didier", "Grâce", "Abdoulaye", "Salimata", "Franck", "Estelle",
            "Wilfried", "Prisca", "Ousmane", "Aminata", "Lassina", "Rokia", "Junior", "Larissa"
    };

    private static final String[] NOMS = {
            "Kouassi", "Konan", "Koné", "Traoré", "Ouattara", "Bamba", "Coulibaly", "Yao",
            "N'Guessan", "Kouamé", "Diallo", "Touré", "Diabaté", "Sangaré", "Gnagne", "Aké",
            "Brou", "Assi", "Kacou", "Dosso", "Fofana", "Cissé", "Zadi", "Gbané",
            "Soro", "Tanoh", "Amon", "Loukou"
    };

    private static final String[] NATIONALITES = {
            "Ivoirienne", "Ivoirienne", "Ivoirienne", "Sénégalaise", "Burkinabè",
            "Malienne", "Ghanéenne", "Française", "Togolaise", "Béninoise"
    };

    private DonneesInitiales() {}

    public static void peupler(Depot depot, String idAgence, List<AgenceInfo> reseau) {
        LocalDateTime j0 = LocalDate.of(2026, 12, 14).atStartOfDay();
        Vol[] vols = {
                new Vol("VC501", "ABJ", "DKR", j0.plusHours(7).plusMinutes(30), j0.plusHours(10).plusMinutes(10), "A320neo", 185000.0, 420000.0),
                new Vol("VC703", "ABJ", "ACC", j0.plusHours(9).plusMinutes(15), j0.plusHours(10).plusMinutes(20), "B737-800", 78000.0, 185000.0),
                new Vol("VC311", "ABJ", "CDG", j0.plusHours(23), j0.plusDays(1).plusHours(6).plusMinutes(40), "A330-300", 650000.0, 1850000.0),
                new Vol("VC521", "ABJ", "LOS", j0.plusDays(1).plusHours(8), j0.plusDays(1).plusHours(9).plusMinutes(50), "B737-800", 115000.0, 290000.0),
                new Vol("VC405", "ABJ", "OUA", j0.plusDays(1).plusHours(11).plusMinutes(30), j0.plusDays(1).plusHours(13).plusMinutes(10), "A320neo", 140000.0, 330000.0),
                new Vol("VC601", "ABJ", "BKO", j0.plusDays(1).plusHours(15), j0.plusDays(1).plusHours(17).plusMinutes(5), "A320neo", 150000.0, 350000.0),
                new Vol("VC209", "ABJ", "CMN", j0.plusDays(2).plusHours(10).plusMinutes(30), j0.plusDays(2).plusHours(16), "A330-300", 420000.0, 1150000.0),
                new Vol("VC803", "ABJ", "LFW", j0.plusDays(2).plusHours(10), j0.plusDays(2).plusHours(11).plusMinutes(15), "A320neo", 90000.0, 210000.0),
                new Vol("VC811", "ABJ", "COO", j0.plusDays(2).plusHours(14).plusMinutes(30), j0.plusDays(2).plusHours(15).plusMinutes(55), "B737-800", 98000.0, 230000.0),
                new Vol("VC901", "ABJ", "DLA", j0.plusDays(3).plusHours(7), j0.plusDays(3).plusHours(9).plusMinutes(40), "A320neo", 175000.0, 400000.0),
                new Vol("VC503", "ABJ", "DKR", j0.plusDays(3).plusHours(16), j0.plusDays(3).plusHours(18).plusMinutes(40), "A320neo", 185000.0, 420000.0),
                new Vol("VC313", "ABJ", "CDG", j0.plusDays(3).plusHours(23), j0.plusDays(4).plusHours(6).plusMinutes(40), "A330-300", 650000.0, 1850000.0),
                new Vol("VC705", "ABJ", "CKY", j0.plusDays(4).plusHours(8).plusMinutes(30), j0.plusDays(4).plusHours(10).plusMinutes(45), "B737-800", 160000.0, 370000.0)
        };
        for (Vol v : vols) depot.insererVol(v);

        utilisateur(depot, "agent.plateau", "Aya KOUASSI", Role.AGENT, "PLT", null, "agent123");
        utilisateur(depot, "agent.cocody", "Serge N'GUESSAN", Role.AGENT, "COC", null, "agent123");
        utilisateur(depot, "agent.yamoussoukro", "Mariam TRAORÉ", Role.AGENT, "YAM", null, "agent123");
        utilisateur(depot, "kouame.yao", "Yao KOUAMÉ", Role.CLIENT, null, null, "client123");
        utilisateur(depot, "awa.diallo", "Awa DIALLO", Role.CLIENT, null, null, "client123");

        Pilote[] pilotes = {
                new Pilote("P001", "Koné", "Ibrahim", "CDB", Set.of("A320neo", "B737-800"), 9850),
                new Pilote("P002", "Assi", "Koffi", "CDB", Set.of("A330-300", "A320neo"), 12400),
                new Pilote("P003", "Bamba", "Fatou", "OPL", Set.of("A320neo"), 2100),
                new Pilote("P004", "Diby", "Jean-Marc", "OPL", Set.of("A320neo", "B737-800"), 3400),
                new Pilote("P005", "Ouattara", "Aminata", "CDB", Set.of("A320neo", "A330-300"), 8700),
                new Pilote("P006", "Yao", "Didier", "OPL", Set.of("A330-300"), 4100),
                new Pilote("P007", "Coulibaly", "Salimata", "OPL", Set.of("A320neo", "B737-800"), 1800),
                new Pilote("P008", "Kouadio", "Hervé", "CDB", Set.of("B737-800", "A320neo"), 7600),
                new Pilote("P009", "Tanoh", "Estelle", "OPL", Set.of("A330-300", "A320neo"), 3900),
                new Pilote("P010", "Konan", "Wilfried", "OPL", Set.of("A320neo", "B737-800"), 1250)
        };
        for (Pilote p : pilotes) {
            depot.insererPilote(p);
            String login = "pil." + p.getNom().toLowerCase().replace("é", "e").replace("'", "");
            String nomComplet = (p.estCommandant() ? "Cdt " : "") + p.getPrenom() + " " + p.getNom().toUpperCase();
            utilisateur(depot, login, nomComplet, Role.PILOTE, null, p.getMatricule(), "pilote123");
        }

        LocalDate d0 = LocalDate.of(2026, 12, 14);
        switch (idAgence) {
            case "PLT":
                depot.insererIndisponibilite(new Indisponibilite(depot.prochainIdentifiant("IND-PLT"),
                        "P003", d0.plusDays(1), d0.plusDays(2), "Congé annuel", "PLT"));
                depot.insererIndisponibilite(new Indisponibilite(depot.prochainIdentifiant("IND-PLT"),
                        "P008", d0.plusDays(3), d0.plusDays(4), "Contrôle en ligne (check)", "PLT"));
                break;
            case "COC":
                depot.insererIndisponibilite(new Indisponibilite(depot.prochainIdentifiant("IND-COC"),
                        "P002", d0.plusDays(2), d0.plusDays(2), "Séance simulateur", "COC"));
                break;
            default:
                depot.insererIndisponibilite(new Indisponibilite(depot.prochainIdentifiant("IND-YAM"),
                        "P006", d0, d0, "Visite médicale aéronautique", "YAM"));
                break;
        }

        for (Vol v : vols) {
            ConfigurationCabine cfg = v.configuration();
            Random rnd = new Random(v.getCode().hashCode() * 31L);
            double taux = 0.38 + rnd.nextDouble() * 0.42;
            LocalDateTime base = LocalDateTime.of(2026, 11, 20, 9, 0);
            for (String siege : cfg.tousLesSieges()) {
                boolean occupe = rnd.nextDouble() < taux;
                String prenom = PRENOMS[rnd.nextInt(PRENOMS.length)];
                String nom = NOMS[rnd.nextInt(NOMS.length)];
                String nat = NATIONALITES[rnd.nextInt(NATIONALITES.length)];
                int jours = rnd.nextInt(18);
                int minutes = rnd.nextInt(600);
                if (!occupe) continue;
                String prop = Partition.proprietaire(siege, cfg, reseau);
                if (!prop.equals(idAgence)) continue;
                String classe = cfg.classeDuRang(ConfigurationCabine.rangDe(siege));
                String id = depot.prochainIdentifiant("R-" + idAgence);
                String nomPropre = nom.toLowerCase().replace("'", "").replace("é", "e");
                String passeport = (nat.startsWith("Ivoir") ? "CI" : "XA")
                        + (100000 + Math.abs((siege + v.getCode()).hashCode()) % 899999);
                String email = prenom.toLowerCase().replace(" ", "") + "." + nomPropre + "@mail.ci";
                String tel = "+225 07 " + (10 + rnd.nextInt(89)) + " " + (10 + rnd.nextInt(89)) + " " + (10 + rnd.nextInt(89));
                depot.insererReservation(new Reservation(id, v.getCode(), siege, nom, prenom, passeport, nat,
                        email, tel, classe, v.prixPour(classe), base.plusDays(jours).plusMinutes(minutes),
                        idAgence, "agent." + nomAgence(idAgence)));
            }
        }
    }

    private static String nomAgence(String idAgence) {
        switch (idAgence) {
            case "PLT": return "plateau";
            case "COC": return "cocody";
            default: return "yamoussoukro";
        }
    }

    private static void utilisateur(Depot depot, String login, String nomComplet, Role role,
                                    String agence, String matriculePilote, String motDePasse) {
        Utilisateur u = new Utilisateur(login, nomComplet, role, agence, matriculePilote, login + "@voyaci.ci");
        String sel = ServiceAuthentification.nouveauSel();
        u.setSel(sel);
        u.setEmpreinteMdp(ServiceAuthentification.empreinte(motDePasse, sel));
        depot.insererUtilisateur(u);
    }
}
