package org.Cry_Legende.sHMotd;

import org.junit.jupiter.api.Test;

import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CompteurTest {

    private static Reglages r(int max, double pct, boolean depasser) {
        return new Reglages(true, ZoneId.of("Europe/Paris"), max, pct, depasser);
    }

    @Test
    void trentePourCentArrondiAuDessus() {
        Reglages prod = r(500, 30, false);
        assertEquals(0, Compteur.calculer(0, 1, prod).affiches());
        assertEquals(2, Compteur.calculer(1, 1, prod).affiches());
        assertEquals(3, Compteur.calculer(2, 2, prod).affiches());
        assertEquals(13, Compteur.calculer(10, 10, prod).affiches());
        assertEquals(130, Compteur.calculer(100, 100, prod).affiches());
        assertEquals(500, Compteur.calculer(1, 1, prod).maximum());
    }

    @Test
    void leMaximumDuProxyQuandLeReglageEstA0() {
        Compteur c = Compteur.calculer(40, 250, r(0, 30, false));
        assertEquals(52, c.affiches());
        assertEquals(250, c.maximum());
    }

    @Test
    void leNombreNeDepassePasLeMaximumSauSiDemande() {
        assertEquals(500, Compteur.calculer(450, 450, r(500, 30, false)).affiches());
        assertEquals(585, Compteur.calculer(450, 450, r(500, 30, true)).affiches());
    }

    @Test
    void sansPourcentageLeNombreEstLeVrai() {
        assertEquals(7, Compteur.calculer(7, 7, r(100, 0, false)).affiches());
    }
}
