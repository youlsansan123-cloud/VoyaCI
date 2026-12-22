package ci.esatic.agence.client;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.Protocole.Reponse;
import ci.esatic.agence.commun.Protocole.Requete;
import ci.esatic.agence.commun.Protocole.TypeRequete;
import ci.esatic.agence.commun.Utilisateur;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Map;

/**
 * Connexion d'un poste client à son serveur d'agence. Les envois sont synchronisés (une seule
 * requête en vol à la fois sur la socket) ; en cas de coupure, une reconnexion est tentée une fois.
 */
public class ConnexionServeur {

    private final AgenceInfo agence;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String jeton;
    private Utilisateur utilisateur;
    private String coordinatrice;
    private List<AgenceInfo> reseau;
    private String dernierLogin;
    private String dernierMdp;

    public ConnexionServeur(AgenceInfo agence) { this.agence = agence; }

    private void ouvrir() throws IOException {
        socket = new Socket();
        socket.connect(new InetSocketAddress(agence.getHote(), agence.getPort()), 3000);
        socket.setSoTimeout(20000);
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());
    }

    /** Ouvre la session. Renvoie la réponse du serveur (succès ou message d'erreur). */
    public synchronized Reponse connecter(String login, String motDePasse) {
        try {
            if (socket == null || socket.isClosed()) ouvrir();
            Reponse r = echanger(new Requete(TypeRequete.CONNEXION).avec("login", login).avec("motDePasse", motDePasse));
            if (r.isSucces()) {
                Map<String, Object> d = r.getDonnees();
                jeton = (String) d.get("jeton");
                utilisateur = (Utilisateur) d.get("utilisateur");
                coordinatrice = (String) d.get("coordinatrice");
                @SuppressWarnings("unchecked") List<AgenceInfo> l = (List<AgenceInfo>) d.get("reseau");
                reseau = l;
                dernierLogin = login;
                dernierMdp = motDePasse;
            }
            return r;
        } catch (IOException | ClassNotFoundException e) {
            fermerSocket();
            return Reponse.erreur("Impossible de joindre " + agence.getNom() + " (" + agence.getHote() + ":"
                    + agence.getPort() + "). Vérifiez que le serveur est démarré.");
        }
    }

    private Reponse echanger(Requete r) throws IOException, ClassNotFoundException {
        out.writeObject(r);
        out.reset();
        out.flush();
        return (Reponse) in.readObject();
    }

    /** Envoie une requête authentifiée ; tente une reconnexion transparente en cas de coupure. */
    public synchronized Reponse envoyer(Requete r) {
        r.jeton(jeton);
        try {
            if (socket == null || socket.isClosed()) throw new IOException("socket fermée");
            return echanger(r);
        } catch (IOException | ClassNotFoundException e) {
            fermerSocket();
            if (dernierLogin != null) {
                Reponse c = connecter(dernierLogin, dernierMdp);
                if (c.isSucces()) {
                    try { return echanger(r.jeton(jeton)); } catch (IOException | ClassNotFoundException ignore) { }
                }
            }
            return Reponse.erreur("Connexion perdue avec le serveur de l'agence. Réessayez dans un instant.");
        }
    }

    public synchronized void deconnecter() {
        if (jeton != null) envoyer(new Requete(TypeRequete.DECONNEXION));
        jeton = null;
        dernierLogin = null;
        fermerSocket();
    }

    private void fermerSocket() {
        try { if (socket != null) socket.close(); } catch (IOException ignore) { }
        socket = null;
    }

    public AgenceInfo getAgence() { return agence; }
    public Utilisateur getUtilisateur() { return utilisateur; }
    public String getCoordinatrice() { return coordinatrice; }
    public List<AgenceInfo> getReseau() { return reseau; }
}
