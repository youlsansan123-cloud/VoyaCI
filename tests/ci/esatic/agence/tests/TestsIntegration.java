package ci.esatic.agence.tests;

import ci.esatic.agence.client.ConnexionServeur;
import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.OccupationSiege;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.Reservation;
import ci.esatic.agence.commun.ResultatPlanning;
import ci.esatic.agence.commun.ResultatRecherche;
import ci.esatic.agence.commun.Vol;
import ci.esatic.agence.serveur.ServeurAgence;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests d'intégration de bout en bout : trois serveurs d'agences démarrés dans la même JVM,
 * clients réels sur sockets. Chaque test affiche OK / ÉCHEC.
 */
public class TestsIntegration {

    static int ok = 0, ko = 0;

    static void verifier(String nom, boolean condition, String detail) {
        if (condition) ok++; else ko++;
        System.out.printf("%-4s | %-62s | %s%n", condition ? "OK" : "ÉCHEC", nom, detail);
    }

    static Requete reservation(String vol, String siege, String nom) {
        return new Requete(TypeRequete.CREER_RESERVATION).avec("codeVol", vol).avec("siege", siege).avec("nom", nom)
                .avec("prenom", "Test").avec("passeport", "CI000111").avec("nationalite", "Ivoirienne")
                .avec("email", "test@mail.ci").avec("telephone", "+225 07 00 00 00");
    }

    public static void main(String[] args) throws Exception {
        File dossier = new File(args.length > 0 ? args[0] : "donnees-tests");
        List<AgenceInfo> reseau = AgenceInfo.reseauParDefaut();
        List<ServeurAgence> serveurs = new ArrayList<>();
        for (AgenceInfo a : reseau) {
            ServeurAgence s = new ServeurAgence(a.getId(), reseau, dossier);
            s.journal().setConsole(false);
            s.demarrer();
            serveurs.add(s);
        }
        Thread.sleep(800);
        System.out.println("Persistance utilisée : " + serveurs.get(0).depot().description());
        System.out.println("-----+----------------------------------------------------------------+----------------------------");

        ConnexionServeur agent = new ConnexionServeur(reseau.get(0));
        verifier("T01 Connexion avec un mot de passe erroné", !agent.connecter("agent.plateau", "faux").isSucces(), "refusée");
        Reponse c = agent.connecter("agent.plateau", "agent123");
        verifier("T02 Connexion agent (Plateau)", c.isSucces(), c.getMessage());

        Reponse rv = agent.envoyer(new Requete(TypeRequete.LISTE_VOLS));
        List<Vol> vols = rv.getDonnees();
        verifier("T03 Liste des vols consolidée", rv.isSucces() && vols.size() == 13, vols.size() + " vols");

        Reponse ro = agent.envoyer(new Requete(TypeRequete.OCCUPATION_VOL).avec("codeVol", "VC501"));
        List<OccupationSiege> occ = ro.getDonnees();
        verifier("T04 Occupation consolidée VC501 (3 agences)", occ.size() == 162, occ.size() + " sièges décrits");

        // Siège libre du bloc Plateau
        String libre = null;
        for (OccupationSiege o : occ) if (o.getEtat() == OccupationSiege.Etat.LIBRE && o.getAgenceProprietaire().equals("PLT")) { libre = o.getSiege(); break; }
        Reponse cr = agent.envoyer(reservation("VC501", libre, "Kouassi"));
        verifier("T05 Création d'une réservation locale (" + libre + ")", cr.isSucces(), cr.getMessage());
        Reservation creee = cr.getDonnees();

        Reponse doublon = agent.envoyer(reservation("VC501", libre, "Konan"));
        verifier("T06 Refus de la double réservation du même siège", !doublon.isSucces(), doublon.getMessage());

        Reponse inval = agent.envoyer(reservation("VC501", "99Z", "Konan"));
        verifier("T07 Refus d'un siège inexistant", !inval.isSucces(), inval.getMessage());

        Reponse mail = agent.envoyer(reservation("VC501", "20A", "Konan").avec("email", "pas-un-mail"));
        verifier("T08 Validation de l'adresse e-mail", !mail.isSucces(), mail.getMessage());

        // Réservation d'un siège géré par une autre agence (relais)
        String distant = null;
        for (OccupationSiege o : occ) if (o.getEtat() == OccupationSiege.Etat.LIBRE && o.getAgenceProprietaire().equals("YAM")) { distant = o.getSiege(); break; }
        Reponse rel = agent.envoyer(reservation("VC501", distant, "Bamba"));
        verifier("T09 Réservation relayée vers Yamoussoukro (" + distant + ")", rel.isSucces()
                && ((Reservation) rel.getDonnees()).getAgence().equals("YAM"), rel.getMessage());

        Requete rm = new Requete(TypeRequete.MODIFIER_RESERVATION);
        rm.getParametres().putAll(reservation("VC501", libre, "Kouassi-Modifié").getParametres());
        rm.avec("id", creee.getId()).avec("passeport", "CI999888");
        Reponse mod = agent.envoyer(rm);
        verifier("T10 Modification d'une réservation", mod.isSucces() && ((Reservation) mod.getDonnees()).getNom().equals("Kouassi-Modifié"), mod.getMessage());

        // Accès restreint
        Reponse ip1 = agent.envoyer(new Requete(TypeRequete.INFOS_PASSAGER).avec("codeVol", "VC501").avec("siege", libre)
                .avec("login", "agent.plateau").avec("motDePasse", "mauvais"));
        verifier("T11 Infos passager : mot de passe faux refusé", !ip1.isSucces(), ip1.getMessage());
        Reponse ip2 = agent.envoyer(new Requete(TypeRequete.INFOS_PASSAGER).avec("codeVol", "VC501").avec("siege", libre)
                .avec("login", "agent.plateau").avec("motDePasse", "agent123"));
        verifier("T12 Infos passager : agent authentifié autorisé", ip2.isSucces(), ip2.isSucces() ? ((Reservation) ip2.getDonnees()).nomPassager() : ip2.getMessage());
        Reponse ip3 = agent.envoyer(new Requete(TypeRequete.INFOS_PASSAGER).avec("codeVol", "VC501").avec("siege", libre)
                .avec("login", "kouame.yao").avec("motDePasse", "client123"));
        verifier("T13 Infos passager : autre client refusé", !ip3.isSucces(), ip3.getMessage());
        Reponse ip4 = agent.envoyer(new Requete(TypeRequete.INFOS_PASSAGER).avec("codeVol", "VC501").avec("siege", libre)
                .avec("login", "pil.kone").avec("motDePasse", "pilote123"));
        verifier("T14 Infos passager : pilote refusé", !ip4.isSucces(), ip4.getMessage());

        // Concurrence : 20 postes tentent le même siège au même instant
        String cible = null;
        for (OccupationSiege o : occ) if (o.getEtat() == OccupationSiege.Etat.LIBRE && o.getAgenceProprietaire().equals("PLT") && !o.getSiege().equals(libre)) { cible = o.getSiege(); break; }
        final String siegeCible = cible;
        ExecutorService pool = Executors.newFixedThreadPool(20);
        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger succes = new AtomicInteger(), echecs = new AtomicInteger();
        for (int i = 0; i < 20; i++) {
            final int n = i;
            pool.submit(() -> {
                ConnexionServeur cx = new ConnexionServeur(reseau.get(n % 3));
                cx.connecter("agent." + (n % 3 == 0 ? "plateau" : n % 3 == 1 ? "cocody" : "yamoussoukro"), "agent123");
                try { depart.await(); } catch (InterruptedException ignore) { }
                Reponse r = cx.envoyer(reservation("VC501", siegeCible, "Concurrent" + n));
                if (r.isSucces()) succes.incrementAndGet(); else echecs.incrementAndGet();
                cx.deconnecter();
                return null;
            });
        }
        Thread.sleep(500);
        long t0 = System.nanoTime();
        depart.countDown();
        pool.shutdown();
        pool.awaitTermination(30, TimeUnit.SECONDS);
        verifier("T15 20 réservations simultanées du siège " + siegeCible, succes.get() == 1 && echecs.get() == 19,
                succes.get() + " succès / " + echecs.get() + " refus en " + (System.nanoTime() - t0) / 1_000_000 + " ms");

        // Recherche distribuée : classe affaires depuis Cocody (sièges affaires gérés par le Plateau)
        ConnexionServeur coc = new ConnexionServeur(reseau.get(1));
        coc.connecter("agent.cocody", "agent123");
        Reponse rr = coc.envoyer(new Requete(TypeRequete.CHERCHER_PLACE_LIBRE).avec("codeVol", "VC311")
                .avec("classe", "Affaires").avec("preference", "Hublot"));
        ResultatRecherche res = rr.getDonnees();
        verifier("T16 Recherche distribuée (Cocody → Plateau, Affaires)", rr.isSucces() && res.trouve() && res.getAgence().equals("PLT"),
                res.trouve() ? "siège " + res.getSiege() + " trouvé chez " + res.getAgence() : "aucun");

        // Plans de vol relayés vers la coordinatrice
        Reponse rp = coc.envoyer(new Requete(TypeRequete.LISTE_PLANS));
        verifier("T17 Plans de vol depuis une agence non coordinatrice (relais)", rp.isSucces(), rp.isSucces() ? ((List<?>) rp.getDonnees()).size() + " plans" : rp.getMessage());

        // Optimisation
        Reponse opt = agent.envoyer(new Requete(TypeRequete.OPTIMISER_PLANNING).avec("consulterPartenaires", true));
        ResultatPlanning pl = opt.getDonnees();
        verifier("T18 Optimisation N=13 vols / P=10 pilotes", opt.isSucces() && pl.getVolsNonCouverts().isEmpty(),
                pl.getAffectations().size() + " vols couverts, σ=" + pl.getEcartTypeHeures() + " h, " + pl.getNoeudsExplores() + " nœuds, " + pl.getDureeCalculMs() + " ms");
        verifier("T19 Indisponibilités des 3 agences prises en compte", pl.getIndisponibilitesPrises() == 4,
                pl.getIndisponibilitesPrises() + " indisponibilités, agences : " + pl.getAgencesConsultees());
        boolean respecte = true;
        for (ResultatPlanning.Affectation a : pl.getAffectations()) {
            if (a.getCodeVol().startsWith("VC40") || a.getCodeVol().equals("VC601") || a.getCodeVol().equals("VC521"))
                if ("P003".equals(a.getCommandant()) || "P003".equals(a.getCopilote())) respecte = false;
        }
        verifier("T20 Contrainte : P003 (congé 15-16/12) non affectée ces jours-là", respecte, "vérifié sur les vols du 15/12");

        // Relais modification et suppression vers Yamoussoukro (avant simulation de panne)
        Reservation relRes = rel.getDonnees();
        Requete rmDist = new Requete(TypeRequete.MODIFIER_RESERVATION);
        rmDist.getParametres().putAll(reservation("VC501", distant, "Bamba-Modifié").getParametres());
        rmDist.avec("id", relRes.getId());
        Reponse modDist = agent.envoyer(rmDist);
        verifier("T26 Modification relayée vers Yamoussoukro (" + relRes.getId() + ")",
                modDist.isSucces() && ((Reservation) modDist.getDonnees()).getNom().equals("Bamba-Modifié"), modDist.getMessage());
        Reponse supDist = agent.envoyer(new Requete(TypeRequete.SUPPRIMER_RESERVATION).avec("id", relRes.getId()));
        verifier("T27 Suppression relayée vers Yamoussoukro (" + relRes.getId() + ")", supDist.isSucces(), supDist.getMessage());

        // Panne d'une agence
        serveurs.get(2).arreter();
        Thread.sleep(300);
        Reponse ro2 = agent.envoyer(new Requete(TypeRequete.OCCUPATION_VOL).avec("codeVol", "VC501"));
        int hl = 0;
        for (OccupationSiege o : ro2.<List<OccupationSiege>>getDonnees()) if (o.getEtat() == OccupationSiege.Etat.HORS_LIGNE) hl++;
        verifier("T21 Panne de Yamoussoukro : mode dégradé", ro2.isSucces() && hl > 0, hl + " sièges marqués « hors ligne »");
        Reponse rk = agent.envoyer(reservation("VC501", distant.replaceAll("[A-Z]", "") + "C", "Panne"));
        verifier("T22 Réservation d'un siège d'une agence en panne refusée proprement", !rk.isSucces(), rk.getMessage());
        Reponse rLoc = agent.envoyer(new Requete(TypeRequete.LISTE_RESERVATIONS));
        verifier("T23 Les opérations locales continuent pendant la panne", rLoc.isSucces(), ((List<?>) rLoc.getDonnees()).size() + " réservations locales");

        Reponse sup = agent.envoyer(new Requete(TypeRequete.SUPPRIMER_RESERVATION).avec("id", creee.getId()));
        verifier("T24 Suppression d'une réservation", sup.isSucces(), sup.getMessage());

        ConnexionServeur cli = new ConnexionServeur(reseau.get(0));
        cli.connecter("kouame.yao", "client123");
        Reponse interdit = cli.envoyer(new Requete(TypeRequete.OPTIMISER_PLANNING));
        verifier("T25 Un client ne peut pas lancer la planification", !interdit.isSucces(), interdit.getMessage());

        System.out.println("-----+----------------------------------------------------------------+----------------------------");
        System.out.println("Bilan : " + ok + " réussis, " + ko + " échoués");
        for (int i = 0; i < 2; i++) serveurs.get(i).arreter();
        System.exit(ko == 0 ? 0 : 1);
    }
}
