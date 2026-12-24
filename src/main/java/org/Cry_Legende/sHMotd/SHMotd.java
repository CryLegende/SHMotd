package org.Cry_Legende.sHMotd;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyPingEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.ServerPing;
import com.velocitypowered.api.util.Favicon;
import org.Cry_Legende.socle.FusionYaml;
import org.slf4j.Logger;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Plugin(
    id = "shmotd",
    name = "SHMotd",
    version = "1.0.0",
    description = "Liste des serveurs : texte à deux lignes, icône et nombre de joueurs, avec des textes qui s'allument et s'éteignent à des dates.",
    authors = {"Cry_Legende"}
)
public class SHMotd {

    private static final String ADMIN = "shmotd.admin";
    private static final List<String> SOUS_COMMANDES = List.of("status", "reload");

    /** Réglages, textes et icônes du dernier chargement valide, remplacés d'un bloc. */
    private record Etat(Reglages reglages, Motds motds, Icones icones) {
    }

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dossier;
    private volatile Etat etat;
    private volatile Textes textes;

    @Inject
    public SHMotd(ProxyServer proxy, Logger logger, @DataDirectory Path dossier) {
        this.proxy = proxy;
        this.logger = logger;
        this.dossier = dossier;
    }

    @Subscribe
    public void onInit(ProxyInitializeEvent event) {
        textes = Textes.chargerOuDefaut(dossier, logger);
        proxy.getCommandManager().register(
            proxy.getCommandManager().metaBuilder("shmotd").plugin(this).build(), new Commande());
        try {
            etat = lire();
            Etat e = etat;
            logger.info("{} texte(s), {} icone(s) ; liste des serveurs {}.", e.motds().entrees().size(),
                e.icones().nombre(), e.reglages().actif() ? "geree par SHMotd" : "laissee a Velocity (actif: false)");
        } catch (Illisible e) {
            logger.error("{} illisible ({}), la liste des serveurs reste celle de Velocity jusqu'a /shmotd reload",
                e.fichier, e.getMessage());
        }
    }

    /** Un fichier de configuration que le plugin n'a pas pu lire. */
    private static final class Illisible extends Exception {
        final String fichier;

        Illisible(String fichier, Throwable cause) {
            super(cause.getMessage(), cause);
            this.fichier = fichier;
        }
    }

    /** Lit config.yml, motds.yml et le dossier des icônes ; la moindre erreur annule tout. */
    private Etat lire() throws Illisible {
        Reglages reglages;
        try {
            Object config = new Yaml().load(FusionYaml.lecteur(Lecture.lire(dossier, "config.yml", logger)));
            reglages = Reglages.depuis(config instanceof Map<?, ?> m ? m : Map.of());
        } catch (IOException | RuntimeException e) {
            throw new Illisible("config.yml", e);
        }
        Motds motds;
        try {
            Object liste = new Yaml().load(FusionYaml.lecteur(Lecture.lire(dossier, "motds.yml", logger, "motds")));
            motds = Motds.depuis(liste instanceof Map<?, ?> m ? m : Map.of(), reglages.fuseau());
        } catch (IOException | RuntimeException e) {
            throw new Illisible("motds.yml", e);
        }
        Icones icones;
        try {
            icones = Icones.charger(dossier.resolve("icones"), logger);
        } catch (IOException | RuntimeException e) {
            throw new Illisible("icones/", e);
        }
        for (Motds.Entree e : motds.entrees()) {
            if (!e.icone().isEmpty() && !e.icone().equals("random") && !icones.existe(e.icone())) {
                logger.warn("motds.{} : l'icone « {} » n'existe pas dans icones/.", e.nom(), e.icone());
            }
        }
        return new Etat(reglages, motds, icones);
    }

    /** Résultat de /shmotd reload : le fichier illisible et l'erreur (rien n'a changé), ou l'état rechargé. */
    private record Rechargement(String fichier, String erreur) {
    }

    private Rechargement recharger() {
        Textes neufs;
        try {
            neufs = Textes.charger(dossier, logger);
        } catch (IOException | RuntimeException e) {
            return echec("messages.yml", e);
        }
        Etat neuf;
        try {
            neuf = lire();
        } catch (Illisible e) {
            return echec(e.fichier, e);
        }
        textes = neufs;
        etat = neuf;
        logger.info("Configuration rechargee : {} texte(s), {} icone(s).", neuf.motds().entrees().size(),
            neuf.icones().nombre());
        return new Rechargement(null, null);
    }

    private Rechargement echec(String fichier, Exception e) {
        String erreur = String.valueOf(e.getMessage()).replace("&", "").replaceAll("\\s+", " ").trim();
        logger.warn("{} illisible, configuration inchangee : {}", fichier, erreur);
        return new Rechargement(fichier, erreur);
    }

    /** Liste des serveurs : texte, icône et nombre de joueurs. Aucune lecture de fichier, aucun calcul lourd. */
    @Subscribe
    public void onPing(ProxyPingEvent event) {
        Etat e = etat;
        if (e == null || !e.reglages().actif()) {
            return;
        }
        ServerPing.Builder pong = event.getPing().asBuilder();
        Compteur compteur = Compteur.calculer(pong.getOnlinePlayers(), pong.getMaximumPlayers(), e.reglages());
        Motds.Entree motd = e.motds().choisir(Instant.now());
        if (motd != null) {
            pong.description(motd.composant(compteur.affiches(), compteur.maximum()));
            Favicon icone = e.icones().choisir(motd.icone());
            if (icone != null) {
                pong.favicon(icone);
            }
        }
        pong.onlinePlayers(compteur.affiches()).maximumPlayers(compteur.maximum());
        event.setPing(pong.build());
    }

    // ------------------------------------------------------------------ /shmotd

    private final class Commande implements SimpleCommand {

        @Override
        public void execute(Invocation invocation) {
            CommandSource source = invocation.source();
            String[] args = invocation.arguments();
            List<String> permises = permises(source);
            if (permises.isEmpty()) {
                source.sendMessage(textes.get("no-permission"));
                return;
            }
            String sous = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            if (!permises.contains(sous)) {
                source.sendMessage(textes.get("usage", "sous-commandes", String.join("|", permises)));
                return;
            }
            if (sous.equals("reload")) {
                Rechargement r = recharger();
                if (r.erreur() != null) {
                    source.sendMessage(textes.get("reload-erreur", "fichier", r.fichier(), "erreur", r.erreur()));
                } else {
                    Etat e = etat;
                    source.sendMessage(textes.get("reload-fait", "motds", String.valueOf(e.motds().entrees().size()),
                        "icones", String.valueOf(e.icones().nombre())));
                }
                return;
            }
            status(source);
        }

        private void status(CommandSource source) {
            Etat e = etat;
            if (e == null) {
                source.sendMessage(textes.get("status-illisible"));
                return;
            }
            if (!e.reglages().actif()) {
                source.sendMessage(textes.get("status-coupe"));
            }
            Instant maintenant = Instant.now();
            Motds.Entree choix = e.motds().choisir(maintenant);
            source.sendMessage(choix == null ? textes.get("status-aucun")
                : textes.get("status-affiche", "nom", choix.nom(), "icone", choix.icone().isEmpty() ? "random" : choix.icone()));
            for (Motds.Entree m : e.motds().entrees()) {
                String periode = !m.datee() ? textes.raw("periode-toujours")
                    : textes.raw("periode").replace("{du}", m.du() == null ? "-" : Motds.afficher(m.du(), e.reglages().fuseau()))
                        .replace("{au}", m.au() == null ? "-" : Motds.afficher(m.au(), e.reglages().fuseau()));
                source.sendMessage(textes.get(m.actif(maintenant) ? "status-ligne-active" : "status-ligne",
                    "nom", m.nom(), "periode", periode));
            }
            Compteur c = Compteur.calculer(proxy.getPlayerCount(), proxy.getConfiguration().getShowMaxPlayers(), e.reglages());
            source.sendMessage(textes.get("status-joueurs", "reels", String.valueOf(proxy.getPlayerCount()),
                "affiches", String.valueOf(c.affiches()), "maximum", String.valueOf(c.maximum()),
                "icones", e.icones().nombre() == 0 ? "-" : String.join(", ", e.icones().noms())));
        }

        private List<String> permises(CommandSource source) {
            List<String> liste = new ArrayList<>();
            for (String s : SOUS_COMMANDES) {
                if (source.hasPermission(ADMIN + "." + s) || source.hasPermission(ADMIN)) {
                    liste.add(s);
                }
            }
            return liste;
        }

        @Override
        public List<String> suggest(Invocation invocation) {
            String[] args = invocation.arguments();
            if (args.length > 1) {
                return List.of();
            }
            String debut = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            return permises(invocation.source()).stream().filter(s -> s.startsWith(debut)).toList();
        }

        @Override
        public boolean hasPermission(Invocation invocation) {
            return !permises(invocation.source()).isEmpty();
        }
    }
}
