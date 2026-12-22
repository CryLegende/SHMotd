package org.Cry_Legende.sHMotd;

/**
 * Nombre de joueurs montré dans la liste des serveurs.
 *
 * @param affiches joueurs affichés : les réels plus les fictifs
 * @param maximum  maximum affiché
 */
record Compteur(int affiches, int maximum) {

    /**
     * Les joueurs réels multipliés par {@code 1 + pourcentage / 100}, arrondis au-dessus. Le maximum affiché est celui
     * des réglages, ou celui du proxy s'il est à 0 ; sauf {@code depasserMaximum}, le nombre ne le dépasse pas.
     */
    static Compteur calculer(int reels, int maximumProxy, Reglages r) {
        int maximum = r.maximum() > 0 ? r.maximum() : maximumProxy;
        int affiches = (int) Math.ceil((1.0 + r.fictifsPourcentage() / 100.0) * reels);
        if (!r.depasserMaximum()) {
            affiches = Math.min(affiches, maximum);
        }
        return new Compteur(affiches, maximum);
    }
}
