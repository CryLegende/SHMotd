package org.Cry_Legende.sHMotd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/** Les textes de la liste des serveurs (motds.yml) et le choix de celui qui s'affiche à un moment donné. */
final class Motds {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Set<String> OPTIONS = Set.of("du", "au", "icone", "ligne1", "ligne2");

    /**
     * Un texte : deux lignes (MiniMessage) et une icône.
     *
     * @param du        premier instant où le texte s'affiche, {@code null} : depuis toujours
     * @param au        premier instant où il ne s'affiche plus, {@code null} : pour toujours
     * @param icone     nom d'un fichier de icones/ sans « .png », {@code random} ou vide : une icône au hasard
     * @param fixe      le texte entier, construit une fois, quand il ne contient aucun joueur à écrire ; sinon null
     */
    record Entree(String nom, Instant du, Instant au, String icone, String ligne1, String ligne2, Component fixe) {

        boolean datee() {
            return du != null || au != null;
        }

        boolean actif(Instant maintenant) {
            return (du == null || !maintenant.isBefore(du)) && (au == null || maintenant.isBefore(au));
        }

        /** Le texte à envoyer : avec le nombre de joueurs et le maximum affichés si les lignes les demandent. */
        Component composant(int joueurs, int maximum) {
            return fixe != null ? fixe : texte(ligne1, ligne2, joueurs, maximum);
        }
    }

    private final List<Entree> entrees;

    private Motds(List<Entree> entrees) {
        this.entrees = List.copyOf(entrees);
    }

    List<Entree> entrees() {
        return entrees;
    }

    /**
     * Lit la section {@code motds} d'un motds.yml chargé. Dates au format {@code 2026-12-01} (le jour entier) ou
     * {@code 2026-12-01 18:30}, dans le fuseau des réglages ; {@code au} est le premier instant où le texte ne
     * s'affiche plus, et un jour sans heure compte en entier.
     *
     * @param avertir reçoit chaque option inconnue d'une entrée : sans ça, un « fin: » écrit pour « au: » laisserait le
     *                texte affiché pour toujours
     * @throws IllegalArgumentException une entrée est incomplète, ses dates ou ses lignes sont illisibles
     */
    static Motds depuis(Map<?, ?> racine, ZoneId fuseau, Consumer<String> avertir) {
        List<Entree> liste = new ArrayList<>();
        if (racine.get("motds") instanceof Map<?, ?> motds) {
            for (Map.Entry<?, ?> e : motds.entrySet()) {
                String nom = String.valueOf(e.getKey());
                if (!(e.getValue() instanceof Map<?, ?> m)) {
                    throw new IllegalArgumentException("motds." + nom + " doit contenir ligne1, ligne2 et icone");
                }
                for (Object option : m.keySet()) {
                    if (!OPTIONS.contains(String.valueOf(option))) {
                        avertir.accept("motds." + nom + " : l'option « " + option + " » n'existe pas (du, au, icone, ligne1, ligne2).");
                    }
                }
                Instant du = moment(m.get("du"), false, fuseau, nom, "du");
                Instant au = moment(m.get("au"), true, fuseau, nom, "au");
                if (du != null && au != null && !au.isAfter(du)) {
                    throw new IllegalArgumentException("motds." + nom + " : « au » doit venir après « du »");
                }
                String l1 = texte(m.get("ligne1"));
                String l2 = texte(m.get("ligne2"));
                String icone = texte(m.get("icone")).trim();
                Component modele;
                try {
                    // Lu une fois ici, même quand les joueurs restent à écrire : une ligne fausse se voit au chargement,
                    // pas à chaque rafraîchissement de la liste
                    modele = texte(l1, l2, 0, 0);
                } catch (RuntimeException ex) {
                    throw new IllegalArgumentException("motds." + nom + " : ligne1 ou ligne2 ne se lit pas"
                        + ((l1 + l2).indexOf('§') >= 0 ? ", les codes § s'écrivent <red>, <bold>…" : " en MiniMessage"));
                }
                Component fixe = demandeJoueurs(l1) || demandeJoueurs(l2) ? null : modele;
                liste.add(new Entree(nom, du, au, icone, l1, l2, fixe));
            }
        }
        return new Motds(liste);
    }

    /**
     * Le texte à afficher à {@code maintenant} : parmi les textes datés qui s'appliquent, un au hasard ; sans texte daté,
     * un des textes sans date. {@code null} si aucun texte ne s'applique.
     */
    Entree choisir(Instant maintenant) {
        List<Entree> datees = null;
        List<Entree> sansDate = null;
        for (Entree e : entrees) {
            if (!e.actif(maintenant)) {
                continue;
            }
            if (e.datee()) {
                if (datees == null) {
                    datees = new ArrayList<>(2);
                }
                datees.add(e);
            } else {
                if (sansDate == null) {
                    sansDate = new ArrayList<>(2);
                }
                sansDate.add(e);
            }
        }
        List<Entree> choix = datees != null ? datees : sansDate;
        if (choix == null) {
            return null;
        }
        return choix.size() == 1 ? choix.get(0) : choix.get(ThreadLocalRandom.current().nextInt(choix.size()));
    }

    /** « 01/12/2026 00:00 » : un instant tel que le staff l'écrit, dans le fuseau donné. */
    static String afficher(Instant instant, ZoneId fuseau) {
        return DATE_HEURE.format(instant.atZone(fuseau));
    }

    private static boolean demandeJoueurs(String ligne) {
        return ligne.contains("<online_players>") || ligne.contains("<max_players>")
            || ligne.contains("{onlinePlayers}") || ligne.contains("{maxPlayers}");
    }

    private static Component texte(String l1, String l2, int joueurs, int maximum) {
        return Component.textOfChildren(ligne(l1, joueurs, maximum), Component.newline(), ligne(l2, joueurs, maximum));
    }

    private static Component ligne(String modele, int joueurs, int maximum) {
        String j = Integer.toString(joueurs);
        String m = Integer.toString(maximum);
        return MINI.deserialize(modele.replace("{onlinePlayers}", j).replace("{maxPlayers}", m),
            TagResolver.resolver(Placeholder.unparsed("online_players", j), Placeholder.unparsed("max_players", m)));
    }

    private static String texte(Object valeur) {
        return valeur == null ? "" : String.valueOf(valeur);
    }

    private static Instant moment(Object valeur, boolean fin, ZoneId fuseau, String nom, String cle) {
        if (valeur == null || String.valueOf(valeur).isBlank()) {
            return null;
        }
        try {
            if (valeur instanceof Date d) {
                // Date écrite sans guillemets : SnakeYAML en fait une date UTC
                LocalDateTime t = LocalDateTime.ofInstant(d.toInstant(), ZoneOffset.UTC);
                return t.toLocalTime().equals(java.time.LocalTime.MIDNIGHT)
                    ? jour(t.toLocalDate(), fin, fuseau) : t.atZone(fuseau).toInstant();
            }
            String s = String.valueOf(valeur).trim().replace('T', ' ');
            if (s.length() <= 10) {
                return jour(LocalDate.parse(s), fin, fuseau);
            }
            return LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")).atZone(fuseau).toInstant();
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("motds." + nom + "." + cle + " : date illisible « " + valeur
                + " » (écrire 2026-12-01 ou 2026-12-01 18:30)");
        }
    }

    private static Instant jour(LocalDate jour, boolean fin, ZoneId fuseau) {
        return (fin ? jour.plusDays(1) : jour).atStartOfDay(fuseau).toInstant();
    }
}
