package org.Cry_Legende.sHMotd;

import com.velocitypowered.api.util.Favicon;
import org.Cry_Legende.socle.FichierYaml;
import org.slf4j.Logger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

/** Les icônes du dossier icones/ : des PNG de 64 x 64 pixels, désignées par leur nom sans « .png ». */
final class Icones {

    private final Map<String, Favicon> parNom;
    private final List<Favicon> toutes;

    private Icones(Map<String, Favicon> parNom) {
        this.parNom = Map.copyOf(parNom);
        this.toutes = List.copyOf(parNom.values());
    }

    int nombre() {
        return toutes.size();
    }

    boolean existe(String nom) {
        return parNom.containsKey(nom);
    }

    List<String> noms() {
        return new ArrayList<>(new TreeMap<>(parNom).keySet());
    }

    /**
     * L'icône de ce nom, une au hasard pour {@code random} ou un nom vide, {@code null} sans icône ou si le nom est
     * inconnu.
     */
    Favicon choisir(String nom) {
        if (toutes.isEmpty()) {
            return null;
        }
        if (nom == null || nom.isEmpty() || nom.equals("random")) {
            return toutes.size() == 1 ? toutes.get(0) : toutes.get(ThreadLocalRandom.current().nextInt(toutes.size()));
        }
        return parNom.get(nom);
    }

    /** Lit tout le dossier ; une image qui n'est pas en 64 x 64 est signalée et ignorée. */
    static Icones charger(Path dossier, Logger logger) throws IOException {
        Map<String, Favicon> icones = new TreeMap<>();
        if (!Files.isDirectory(dossier)) {
            Files.createDirectories(dossier);
            FichierYaml.commeLeDossier(dossier);
            return new Icones(icones);
        }
        try (Stream<Path> fichiers = Files.list(dossier)) {
            for (Path f : fichiers.filter(Files::isRegularFile).sorted().toList()) {
                String fichier = f.getFileName().toString();
                if (!fichier.toLowerCase(java.util.Locale.ROOT).endsWith(".png")) {
                    continue;
                }
                try (InputStream in = Files.newInputStream(f)) {
                    BufferedImage image = ImageIO.read(in);
                    if (image == null || image.getWidth() != 64 || image.getHeight() != 64) {
                        logger.warn("Icône {} ignorée : il faut une image PNG de 64 x 64 pixels.", fichier);
                        continue;
                    }
                    icones.put(fichier.substring(0, fichier.length() - 4), Favicon.create(image));
                } catch (IOException | RuntimeException e) {
                    logger.warn("Icône {} illisible : {}", fichier, e.getMessage());
                }
            }
        }
        return new Icones(icones);
    }
}
