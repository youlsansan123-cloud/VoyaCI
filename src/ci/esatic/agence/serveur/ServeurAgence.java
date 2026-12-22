package ci.esatic.agence.serveur;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.serveur.donnees.Depot;
import ci.esatic.agence.serveur.donnees.DonneesInitiales;
import ci.esatic.agence.serveur.donnees.FabriqueDepot;

import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Serveur concurrent d'une agence : un thread d'écoute accepte les connexions et confie chaque
 * client à un pool de threads ({@link GestionnaireClient}). Usage :
 * <pre>java -cp "classes:lib/*" ci.esatic.agence.serveur.ServeurAgence PLT [--gui]</pre>
 */
public class ServeurAgence {

    private final AgenceInfo info;
    private final Journal journal;
    private final Depot depot;
    private final ServiceAuthentification auth;
    private final ReseauAgences reseau;
    private final ServiceReservation reservations;
    private final ServicePlanDeVol plans;
    private final Dispatcheur dispatcheur;
    private final ExecutorService pool = Executors.newFixedThreadPool(32);
    private final Set<Socket> clients = ConcurrentHashMap.newKeySet();
    private final AtomicInteger connexionsActives = new AtomicInteger();
    private final AtomicLong requetesTraitees = new AtomicLong();
    private volatile ServerSocket ecoute;
    private volatile boolean actif;

    public ServeurAgence(String id, List<AgenceInfo> agences, File dossierDonnees) {
        AgenceInfo trouvee = null;
        for (AgenceInfo a : agences) if (a.getId().equals(id)) trouvee = a;
        if (trouvee == null) throw new IllegalArgumentException("Agence inconnue : " + id);
        this.info = trouvee;
        this.journal = new Journal(id);
        this.depot = FabriqueDepot.ouvrir(id, dossierDonnees);
        if (depot.estVide()) {
            journal.info("Base vide : chargement du jeu de données initial");
            DonneesInitiales.peupler(depot, id, agences);
        }
        this.auth = new ServiceAuthentification(depot);
        this.reseau = new ReseauAgences(id, agences, journal);
        this.reservations = new ServiceReservation(id, depot, reseau, journal);
        this.plans = new ServicePlanDeVol(depot, journal);
        this.dispatcheur = new Dispatcheur(this);
    }

    /** Démarre l'écoute TCP dans un thread dédié. */
    public void demarrer() throws IOException {
        ecoute = new ServerSocket(info.getPort());
        actif = true;
        journal.info(info.getNom() + " à l'écoute sur le port " + info.getPort()
                + (reseau.estCoordinatrice() ? " — agence coordinatrice (plans de vol)" : ""));
        journal.info("Persistance : " + depot.description() + " — " + depot.vols().size() + " vols, "
                + reservations.nombreReservationsLocales() + " réservations locales");
        Thread t = new Thread(this::boucleAcceptation, "ecoute-" + info.getId());
        t.start();
        reseau.demarrerBattement();
    }

    private void boucleAcceptation() {
        while (actif) {
            try {
                Socket s = ecoute.accept();
                clients.add(s);
                pool.submit(new GestionnaireClient(s));
            } catch (IOException e) {
                if (actif) journal.erreur("Erreur d'acceptation : " + e.getMessage());
            }
        }
    }

    /** Arrête le serveur (utilisé aussi pour simuler une panne d'agence). */
    public void arreter() {
        actif = false;
        reseau.arreter();
        try { if (ecoute != null) ecoute.close(); } catch (IOException ignore) { }
        for (Socket s : clients) { try { s.close(); } catch (IOException ignore) { } }
        pool.shutdownNow();
        depot.fermer();
        journal.alerte(info.getNom() + " arrêtée");
    }

    /** Traite les requêtes d'une connexion (poste client ou agence partenaire). */
    private class GestionnaireClient implements Runnable {
        private final Socket socket;

        GestionnaireClient(Socket socket) { this.socket = socket; }

        @Override public void run() {
            String adresse = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
            connexionsActives.incrementAndGet();
            try (Socket s = socket;
                 ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream())) {
                out.flush();
                ObjectInputStream in = new ObjectInputStream(s.getInputStream());
                while (actif) {
                    Requete req = (Requete) in.readObject();
                    Reponse rep = dispatcheur.traiter(req, adresse);
                    requetesTraitees.incrementAndGet();
                    out.writeObject(rep);
                    out.reset();   // évite que le flux renvoie des objets mis en cache périmés
                    out.flush();
                }
            } catch (EOFException | SocketException fin) {
                // fermeture normale de la connexion par le client
            } catch (IOException | ClassNotFoundException e) {
                journal.alerte("Connexion " + adresse + " interrompue : " + e.getMessage());
            } finally {
                clients.remove(socket);
                connexionsActives.decrementAndGet();
            }
        }
    }

    public String id() { return info.getId(); }
    public AgenceInfo info() { return info; }
    public Journal journal() { return journal; }
    public Depot depot() { return depot; }
    public ServiceAuthentification auth() { return auth; }
    public ReseauAgences reseau() { return reseau; }
    public ServiceReservation reservations() { return reservations; }
    public ServicePlanDeVol plans() { return plans; }
    public int connexionsActives() { return connexionsActives.get(); }
    public long requetesTraitees() { return requetesTraitees.get(); }

    public static void main(String[] args) throws IOException {
        String id = args.length > 0 ? args[0].toUpperCase() : "PLT";
        boolean gui = args.length > 1 && "--gui".equals(args[1]);
        ServeurAgence s = new ServeurAgence(id, AgenceInfo.reseauParDefaut(), new File("donnees"));
        if (gui) MoniteurServeur.ouvrir(s);
        s.demarrer();
        Runtime.getRuntime().addShutdownHook(new Thread(s::arreter));
    }
}
