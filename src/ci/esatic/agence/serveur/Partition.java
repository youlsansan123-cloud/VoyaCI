package ci.esatic.agence.serveur;

import ci.esatic.agence.commun.AgenceInfo;
import ci.esatic.agence.commun.ConfigurationCabine;

import java.util.List;

/**
 * Répartition des sièges entre agences. Chaque agence est propriétaire d'un bloc de rangs
 * contigus de chaque avion : elle seule peut y créer, modifier ou supprimer des réservations.
 * Cette règle évite toute double réservation sans verrou distribué.
 */
public final class Partition {
    private Partition() {}

    public static String proprietaire(String siege, ConfigurationCabine cfg, List<AgenceInfo> reseau) {
        int rang = ConfigurationCabine.rangDe(siege);
        int index = (rang - 1) * reseau.size() / cfg.totalRangs();
        return reseau.get(Math.min(index, reseau.size() - 1)).getId();
    }
}
