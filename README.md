<div align="center">

<img src="assets/logo.png" alt="SkyHand" width="140">

# SHMotd

*Liste des serveurs : texte à deux lignes, icône et nombre de joueurs, avec des textes qui s'allument et s'éteignent à des dates.*

<img src="https://img.shields.io/badge/Velocity-3.5.1-f2a900?style=for-the-badge" alt="Velocity 3.5.1"> <img src="https://img.shields.io/badge/Java-25-e76f00?style=for-the-badge" alt="Java 25"> <img src="https://img.shields.io/badge/SkyHand-Proxy-3aa655?style=for-the-badge" alt="SkyHand Proxy">

</div>

---

## Présentation

Ce que le joueur lit dans la liste des serveurs de Minecraft avant de se connecter : le texte à deux lignes, l'icône et le nombre de joueurs.

- **Les textes** sont dans `motds.yml`, en MiniMessage (`<red>`, `<gradient:#FFFFFF:#7FD8FF>`, `<rainbow>`…), avec `<online_players>` et `<max_players>` si la ligne veut le nombre de joueurs.
- **Les dates** : une entrée avec `du` et/ou `au` ne s'affiche que dans cette période. Un texte d'évènement se prépare donc à l'avance, s'allume seul le premier jour et s'éteint seul au dernier : le texte habituel revient sans rien faire. Plusieurs textes possibles en même temps : un est tiré au sort à chaque rafraîchissement de la liste.
- **Les icônes** sont les PNG de 64 x 64 pixels du dossier `icones/`, choisies par nom pour chaque texte ou au hasard.
- **Le nombre de joueurs** : le maximum affiché, et des joueurs fictifs en pourcentage des joueurs réels (réels x (1 + pourcentage / 100), arrondi au-dessus, jamais au-dessus du maximum).
- Tout se relit à chaud avec `/shmotd reload` ; un fichier illisible annule le rechargement et l'ancienne configuration reste en place. Le travail à chaque rafraîchissement de la liste se résume à choisir une entrée et lire des valeurs déjà prêtes.

Utilisé sur : **Proxy**.

## Dépendances

Aucune. Le texte de version de la liste des serveurs n'est pas touché : il reste à son propre plugin.

## Commandes

| Commande | Alias | Description | Permission |
|---|---|---|---|
| `/shmotd status` | — | Le texte affiché maintenant, tous les textes avec leurs dates, le nombre de joueurs affiché et les icônes lues. | `shmotd.admin.status` |
| `/shmotd reload` | — | Relit `config.yml`, `motds.yml`, `messages.yml` et `icones/`. | `shmotd.admin.reload` |

`/shmotd` marche aussi depuis la console, qui n'a besoin d'aucune permission.

## Permissions

Velocity ne déclare pas de permissions : elles s'accordent avec le plugin de permissions du proxy (LuckPerms).

| Permission | Description | Par défaut |
|---|---|---|
| `shmotd.admin` | Toute l'administration (donne les deux permissions suivantes). | `false` |
| `shmotd.admin.status` | `/shmotd status`. | `false` |
| `shmotd.admin.reload` | `/shmotd reload`. | `false` |

## Configuration

Fichiers par défaut, avec des valeurs d'exemple. Cliquez sur un fichier pour l'ouvrir :

<pre>
plugins/shmotd/
├── <a href="src/main/resources/config.yml">config.yml</a>     actif, fuseau des dates, maximum et joueurs fictifs
├── <a href="src/main/resources/motds.yml">motds.yml</a>      les textes, leurs icônes et leurs dates
├── <a href="src/main/resources/messages.yml">messages.yml</a>   textes des commandes
└── icones/          les icônes (PNG de 64 x 64 pixels)
</pre>

## Compilation

Java 25 et Maven :

```bash
mvn clean package
```

Le pom parent et les classes communes viennent de [SHSocle](https://github.com/CryLegende/SHSocle) : `mvn install` dans son dossier avant la première compilation.

Le jar est généré dans `target/`.

---

<div align="center">

<sub>Développé par <b>Cry_Legende</b> pour le serveur <b>SkyHand</b> · Tous droits réservés</sub>

</div>
