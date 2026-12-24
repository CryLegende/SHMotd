package org.Cry_Legende.sHMotd;

import org.Cry_Legende.socle.FichierYaml;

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

    /** Une valeur absente ou du mauvais genre prend celle du jar : le socle l'a déjà dit dans la console. */
    static Reglages depuis(Map<String, Object> racine) {
        Object nom = racine.get("fuseau");
        ZoneId fuseau;
        try {
            fuseau = ZoneId.of(nom == null ? "Europe/Paris" : String.valueOf(nom));
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("fuseau inconnu : " + nom);
        }
        return new Reglages(vrai(racine, "actif", true), fuseau,
            Math.max(0, nombre(racine, "joueurs.maximum", 100).intValue()),
            Math.max(0, nombre(racine, "joueurs.fictifs-pourcentage", 0).doubleValue()),
            vrai(racine, "joueurs.depasser-maximum", false));
    }

    private static boolean vrai(Map<String, Object> racine, String chemin, boolean duJar) {
        return FichierYaml.valeur(racine, chemin) instanceof Boolean b ? b : duJar;
    }

    private static Number nombre(Map<String, Object> racine, String chemin, int duJar) {
        return FichierYaml.valeur(racine, chemin) instanceof Number n ? n : duJar;
    }
}
