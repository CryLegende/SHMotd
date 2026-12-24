package org.Cry_Legende.sHMotd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.Cry_Legende.socle.FichierYaml;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Textes de messages.yml. Une clé absente du fichier reprend le texte livré dans le jar. Codes couleur &amp;, et les
 * valeurs insérées par {nom} ne sont jamais lues comme des codes couleur.
 */
final class Textes {

    private static final String FICHIER = "messages.yml";
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final Map<String, String> textes;

    private Textes(Map<String, String> textes) {
        this.textes = textes;
    }

    /** Lit messages.yml, créé et complété depuis le jar. Un fichier illisible lève {@link FichierYaml.Illisible}. */
    static Textes charger(Path dossier, Logger logger) throws IOException {
        Map<String, String> fusion = duJar();
        fusion.putAll(aplatir(FichierYaml.charger(dossier, FICHIER, logger::info, logger::warn)));
        return new Textes(Map.copyOf(fusion));
    }

    /** Comme {@link #charger}, mais un fichier illisible donne les textes du jar (démarrage). */
    static Textes chargerOuDefaut(Path dossier, Logger logger) {
        try {
            return charger(dossier, logger);
        } catch (IOException e) {
            logger.error("Textes du jar utilisés jusqu'à /shmotd reload : {}", e.getMessage());
            return new Textes(Map.copyOf(duJar()));
        }
    }

    private static Map<String, String> duJar() {
        try {
            return aplatir(FichierYaml.lire(FICHIER, FichierYaml.duJar(FICHIER)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, String> aplatir(Map<String, Object> charge) {
        Map<String, String> sortie = new HashMap<>();
        charge.forEach((cle, valeur) -> {
            if (valeur != null) {
                sortie.put(cle, String.valueOf(valeur));
            }
        });
        return sortie;
    }

    /** Texte brut, codes couleur non appliqués. */
    String raw(String cle) {
        return textes.getOrDefault(cle, cle);
    }

    /** Message prêt à envoyer ; chaque paire de {@code valeurs} remplace {nom} par sa valeur. */
    Component get(String cle, String... valeurs) {
        Component message = LEGACY.deserialize(textes.getOrDefault(cle, cle));
        for (int i = 0; i + 1 < valeurs.length; i += 2) {
            message = message.replaceText(TextReplacementConfig.builder()
                .matchLiteral("{" + valeurs[i] + "}").replacement(valeurs[i + 1]).build());
        }
        return message;
    }
}
