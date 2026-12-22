package ci.esatic.agence.commun;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Protocole applicatif : un client (ou une agence partenaire) envoie une {@link Requete}
 * sérialisée sur la socket, le serveur répond par une {@link Reponse}.
 */
public final class Protocole {
    private Protocole() {}

    public enum TypeRequete {
        // --- requêtes des postes clients ---
        CONNEXION, DECONNEXION, PING,
        LISTE_VOLS, OCCUPATION_VOL,
        CREER_RESERVATION, MODIFIER_RESERVATION, SUPPRIMER_RESERVATION, LISTE_RESERVATIONS,
        INFOS_PASSAGER, CHERCHER_PLACE_LIBRE,
        PLAN_DE_VOL, LISTE_PLANS, MAJ_PLAN_DE_VOL, ACCEPTER_PLAN,
        LISTE_PILOTES, LISTE_INDISPONIBILITES, AJOUTER_INDISPONIBILITE, SUPPRIMER_INDISPONIBILITE,
        OPTIMISER_PLANNING, APPLIQUER_PLANNING,
        ETAT_RESEAU, TABLEAU_DE_BORD,
        // --- requêtes inter-agences (authentifiées par la clé réseau) ---
        PAIR_PING, PAIR_OCCUPATION, PAIR_RESERVER, PAIR_MODIFIER, PAIR_SUPPRIMER, PAIR_CHERCHER_PLACE,
        PAIR_INFOS_PASSAGER, PAIR_RESERVATIONS_UTILISATEUR, PAIR_INDISPONIBILITES
    }

    /** Message envoyé au serveur. */
    public static class Requete implements Serializable {
        private static final long serialVersionUID = 1L;
        private final TypeRequete type;
        private final Map<String, Object> parametres = new HashMap<>();
        private String jeton;
        private final int version = Modeles.VERSION_PROTOCOLE;

        public Requete(TypeRequete type) { this.type = type; }

        public Requete avec(String cle, Object valeur) { parametres.put(cle, valeur); return this; }

        public Requete jeton(String j) { this.jeton = j; return this; }

        public TypeRequete getType() { return type; }
        public String getJeton() { return jeton; }
        public int getVersion() { return version; }
        public Object get(String cle) { return parametres.get(cle); }
        public String texte(String cle) { Object o = parametres.get(cle); return o == null ? null : o.toString().trim(); }
        public Map<String, Object> getParametres() { return parametres; }
    }

    /** Réponse du serveur : succès ou échec, message lisible et charge utile éventuelle. */
    public static class Reponse implements Serializable {
        private static final long serialVersionUID = 1L;
        private final boolean succes;
        private final String message;
        private final Object donnees;

        private Reponse(boolean succes, String message, Object donnees) {
            this.succes = succes;
            this.message = message;
            this.donnees = donnees;
        }

        public static Reponse ok(Object donnees) { return new Reponse(true, "OK", donnees); }
        public static Reponse ok(String message, Object donnees) { return new Reponse(true, message, donnees); }
        public static Reponse erreur(String message) { return new Reponse(false, message, null); }

        public boolean isSucces() { return succes; }
        public String getMessage() { return message; }
        @SuppressWarnings("unchecked")
        public <T> T getDonnees() { return (T) donnees; }
    }
}
