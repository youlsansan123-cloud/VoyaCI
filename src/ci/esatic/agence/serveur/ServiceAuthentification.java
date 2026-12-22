package ci.esatic.agence.serveur;

import ci.esatic.agence.commun.Utilisateur;
import ci.esatic.agence.serveur.donnees.Depot;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Authentification par login / mot de passe (empreinte SHA-256 salée) et gestion des sessions
 * par jeton aléatoire avec expiration après inactivité. Les sessions sont stockées dans une table
 * concurrente.
 */
public class ServiceAuthentification {

    private static final Duration TTL_SESSION = Duration.ofHours(2);

    /** Session ouverte par un poste client. */
    public static class Session {
        private final String jeton;
        private final Utilisateur utilisateur;
        private final LocalDateTime ouverture = LocalDateTime.now();
        private volatile LocalDateTime derniereActivite = LocalDateTime.now();
        private final String adresse;

        public Session(String jeton, Utilisateur utilisateur, String adresse) {
            this.jeton = jeton;
            this.utilisateur = utilisateur;
            this.adresse = adresse;
        }

        public String getJeton() { return jeton; }
        public Utilisateur getUtilisateur() { return utilisateur; }
        public LocalDateTime getOuverture() { return ouverture; }
        public String getAdresse() { return adresse; }

        boolean estExpiree(LocalDateTime maintenant) {
            return Duration.between(derniereActivite, maintenant).compareTo(TTL_SESSION) > 0;
        }

        void toucher() { this.derniereActivite = LocalDateTime.now(); }
    }

    private static final SecureRandom ALEA = new SecureRandom();

    private final Depot depot;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public ServiceAuthentification(Depot depot) { this.depot = depot; }

    public static String nouveauSel() {
        byte[] b = new byte[16];
        ALEA.nextBytes(b);
        return hex(b);
    }

    public static String empreinte(String motDePasse, String sel) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest((sel + motDePasse).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    /** Vérifie les identifiants ; renvoie l'utilisateur (avec empreinte) ou null. */
    public Utilisateur verifier(String login, String motDePasse) {
        if (login == null || motDePasse == null) return null;
        Utilisateur u = depot.utilisateur(login.trim().toLowerCase());
        if (u == null) return null;
        String attendu = u.getEmpreinteMdp();
        String calcule = empreinte(motDePasse, u.getSel());
        return MessageDigest.isEqual(attendu.getBytes(StandardCharsets.US_ASCII),
                calcule.getBytes(StandardCharsets.US_ASCII)) ? u : null;
    }

    public Session ouvrir(Utilisateur u, String adresse) {
        purgerExpirees();
        Session s = new Session(UUID.randomUUID().toString(), u.versionPublique(), adresse);
        sessions.put(s.getJeton(), s);
        return s;
    }

    /** Session temporaire pour une requête relayée par une agence partenaire. */
    public Session sessionRelais(String login, String agence) {
        Utilisateur u = depot.utilisateur(login);
        return u == null ? null : new Session("relais-" + agence, u.versionPublique(), "agence " + agence);
    }

    public Session session(String jeton) {
        if (jeton == null) return null;
        Session s = sessions.get(jeton);
        if (s == null) return null;
        if (s.estExpiree(LocalDateTime.now())) {
            sessions.remove(jeton, s);
            return null;
        }
        s.toucher();
        return s;
    }

    public void fermer(String jeton) { if (jeton != null) sessions.remove(jeton); }

    public Collection<Session> sessionsOuvertes() {
        purgerExpirees();
        return sessions.values();
    }

    private void purgerExpirees() {
        LocalDateTime maintenant = LocalDateTime.now();
        sessions.entrySet().removeIf(e -> e.getValue().estExpiree(maintenant));
    }
}
