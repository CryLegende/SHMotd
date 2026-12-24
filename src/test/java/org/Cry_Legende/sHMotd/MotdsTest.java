package org.Cry_Legende.sHMotd;

import org.Cry_Legende.socle.FusionYaml;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotdsTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final java.util.List<String> avis = new java.util.ArrayList<>();

    private static Motds lire(String yaml) {
        return Motds.depuis((Map<?, ?>) new Yaml().load(yaml), PARIS, avis::add);
    }

    private static Instant a(String dateHeureParis) {
        return java.time.LocalDateTime.parse(dateHeureParis).atZone(PARIS).toInstant();
    }

    private static final String NOEL = """
        motds:
          noel:
            du: "2026-12-01"
            au: "2027-01-04 06:00"
            icone: Noel
            ligne1: "<red>A"
            ligne2: "<red>B"
          habituel:
            icone: Neutre
            ligne1: "<white>C"
            ligne2: "<white>D"
        """;

    @Test
    void leTexteDatePasseAvantLHabituelPuisIlRevient() {
        Motds m = lire(NOEL);
        assertEquals("habituel", m.choisir(a("2026-11-30T23:59:59")).nom());
        assertEquals("noel", m.choisir(a("2026-12-01T00:00:00")).nom());
        assertEquals("noel", m.choisir(a("2027-01-04T05:59:59")).nom());
        assertEquals("habituel", m.choisir(a("2027-01-04T06:00:00")).nom());
    }

    @Test
    void unJourSansHeureCompteEnEntierPourAu() {
        Motds m = lire("motds:\n  x:\n    au: \"2027-01-04\"\n    ligne1: a\n    ligne2: b\n");
        assertNotNull(m.choisir(a("2027-01-04T23:59:59")));
        assertNull(m.choisir(a("2027-01-05T00:00:00")));
    }

    @Test
    void uneDateSansGuillemetsEstComprise() {
        Motds m = lire("motds:\n  x:\n    du: 2026-12-01\n    au: 2027-01-04\n    ligne1: a\n    ligne2: b\n");
        assertNull(m.choisir(a("2026-11-30T23:00:00")));
        assertNotNull(m.choisir(a("2026-12-01T00:30:00")));
        assertNotNull(m.choisir(a("2027-01-04T12:00:00")));
        assertNull(m.choisir(a("2027-01-05T00:30:00")));
    }

    @Test
    void aucunTexteQuiSAppliqueDonneNull() {
        assertNull(lire("motds: {}").choisir(Instant.now()));
        assertNull(lire("rien: 1").choisir(Instant.now()));
    }

    @Test
    void desDatesIncoherentesOuIllisiblesSontRefusees() {
        assertThrows(IllegalArgumentException.class,
            () -> lire("motds:\n  x:\n    du: \"2027-01-04\"\n    au: \"2026-12-01\"\n    ligne1: a\n    ligne2: b\n"));
        assertThrows(IllegalArgumentException.class,
            () -> lire("motds:\n  x:\n    du: \"demain\"\n    ligne1: a\n    ligne2: b\n"));
    }

    @Test
    void lesJoueursSontEcritsSeulementQuandLesLignesLeDemandent() {
        Motds m = lire("""
            motds:
              fixe:
                ligne1: "<red>x"
                ligne2: "y"
              vivant:
                ligne1: "<red>x"
                ligne2: "<online_players>/<max_players>"
            """);
        assertNotNull(m.entrees().get(0).fixe());
        assertNull(m.entrees().get(1).fixe());
        String texte = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
            .serialize(m.entrees().get(1).composant(7, 500));
        assertTrue(texte.endsWith("7/500"), texte);
    }

    @Test
    void uneLigneFausseEstRefuseeAuChargementMemeAvecLesJoueurs() {
        var erreur = assertThrows(IllegalArgumentException.class,
            () -> lire("motds:\n  x:\n    ligne1: \"§cSkyHand\"\n    ligne2: \"<online_players> joueurs\"\n"));
        assertTrue(erreur.getMessage().startsWith("motds.x : ") && erreur.getMessage().contains("<red>"), erreur.getMessage());
    }

    @Test
    void uneOptionInconnueEstDite() {
        avis.clear();
        lire("motds:\n  x:\n    fin: \"2026-12-31\"\n    ligne1: a\n    ligne2: b\n");
        assertEquals(1, avis.size());
        assertTrue(avis.getFirst().contains("motds.x") && avis.getFirst().contains("« fin »"), avis::toString);
    }

    @Test
    void uneValeurDuMauvaisGenrePrendCelleDuJar() {
        Reglages r = Reglages.depuis(new java.util.HashMap<>(Map.of("actif", "oui", "joueurs", Map.of("maximum", "cent"))));
        assertTrue(r.actif());
        assertEquals(100, r.maximum());
        assertThrows(IllegalArgumentException.class, () -> Reglages.depuis(new java.util.HashMap<>(Map.of("fuseau", "Mars/Nord"))));
        // « fuseau: » laissé vide : la liste des serveurs ne retombe pas sur celle de Velocity
        Map<String, Object> vide = new java.util.HashMap<>();
        vide.put("fuseau", null);
        assertEquals(PARIS, Reglages.depuis(vide).fuseau());
    }

    @Test
    void plusieursTextesPossiblesSontTousChoisisUnJour() {
        Motds m = lire("motds:\n  a:\n    ligne1: a\n    ligne2: a\n  b:\n    ligne1: b\n    ligne2: b\n");
        java.util.Set<String> vus = new java.util.HashSet<>();
        for (int i = 0; i < 200; i++) {
            vus.add(m.choisir(Instant.now()).nom());
        }
        assertEquals(java.util.Set.of("a", "b"), vus);
    }

    /** SnakeYAML lit par tranches de 1024 caractères : un émoji coupé au bout d'une tranche rendait le fichier illisible. */
    @Test
    void unEmojiSeLitOuQuIlTombeDansLeFichier() {
        for (int decalage = 990; decalage < 1030; decalage++) {
            String texte = "#" + "x".repeat(decalage) + "\nmotds:\n  fete:\n    ligne1: \"🎃🎃🎃 fête\"\n    ligne2: \"b\"\n";
            Object lu = new org.yaml.snakeyaml.Yaml().load(FusionYaml.lecteur(texte));
            assertEquals("🎃🎃🎃 fête", Motds.depuis((java.util.Map<?, ?>) lu, PARIS, avis::add).entrees().get(0).ligne1());
        }
    }
}
