package org.Cry_Legende.sHMotd;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Map;

/**
 * Réglages de config.yml.
 *
 * @param actif              false : la liste des serveurs reste celle de Velocity
 * @param fuseau             fuseau des dates {@code du} et {@code au} de motds.yml
 * @param maximum            nombre maximum de joueurs affiché ; 0 garde celui du proxy
 * @param fictifsPourcentage joueurs fictifs ajoutés au nombre de joueurs affiché, en pourcentage des joueurs réels
 * @param depasserMaximum    false : le nombre de joueurs affiché ne dépasse jamais le maximum affiché
 */
record Reglages(boolean actif, ZoneId fuseau, int maximum, double fictifsPourcentage, boolean depasserMaximum) {

    static Reglages depuis(Map<?, ?> racine) {
        Map<?, ?> joueurs = racine.get("joueurs") instanceof Map<?, ?> m ? m : Map.of();
        ZoneId fuseau;
        String nom = String.valueOf(get(racine, "fuseau", "Europe/Paris"));
        try {
            fuseau = ZoneId.of(nom);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("fuseau inconnu : " + nom);
        }
        return new Reglages(
            Boolean.parseBoolean(String.valueOf(get(racine, "actif", "true"))),
            fuseau,
            Math.max(0, entier(get(joueurs, "maximum", 0), "joueurs.maximum")),
            Math.max(0, decimal(get(joueurs, "fictifs-pourcentage", 0), "joueurs.fictifs-pourcentage")),
            Boolean.parseBoolean(String.valueOf(get(joueurs, "depasser-maximum", "false"))));
    }

    private static Object get(Map<?, ?> map, String cle, Object defaut) {
        Object valeur = map.get(cle);
        return valeur != null ? valeur : defaut;
    }

    private static int entier(Object valeur, String chemin) {
        if (valeur instanceof Number n) {
            return n.intValue();
        }
        throw new IllegalArgumentException(chemin + " doit etre un nombre");
    }

    private static double decimal(Object valeur, String chemin) {
        if (valeur instanceof Number n) {
            return n.doubleValue();
        }
        throw new IllegalArgumentException(chemin + " doit etre un nombre");
    }
}
