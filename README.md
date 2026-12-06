<div align="center">

# 🛡️ La Papeterie - EssentialsX

**Les commandes essentielles d'EssentialsX, réécrites pour Forge et Fabric : téléportation, homes, warps, outils d'admin, messages privés, modération... et un vrai système de rôles : aucune commande du mod n'est accessible sans permission.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A)
![Forge](https://img.shields.io/badge/Forge-47.x-E04E14)
![Fabric](https://img.shields.io/badge/Fabric-0.15%2B-DBD0B4)
![Java](https://img.shields.io/badge/Java-17-007396)
![Langue](https://img.shields.io/badge/langue-fran%C3%A7ais-1F3E8C)
![Côté](https://img.shields.io/badge/c%C3%B4t%C3%A9-serveur-555555)

</div>

---

## Sommaire

- [Fonctionnalités](#-fonctionnalités)
- [Installation](#-installation)
- [Prise en main](#-prise-en-main)
- [Rôles et permissions](#-rôles-et-permissions)
- [Commandes et configuration](#-commandes-et-configuration)
- [Fonctionnement technique](#-fonctionnement-technique)
- [Compiler depuis les sources](#-compiler-depuis-les-sources)
- [La suite La Papeterie](#-la-suite-la-papeterie)
- [Crédits et licence](#-crédits-et-licence)

## ✨ Fonctionnalités

### 🔒 Tout passe par les rôles
- **Chaque commande demande une permission** (`essentials.home`, `essentials.fly`...).
- Un joueur **sans la permission ne voit pas la commande** : elle n'est pas proposée dans l'autocomplétion et le jeu répond le message officiel *« Unknown or incomplete command »*, comme si elle n'existait pas.
- Les permissions sont données **uniquement par des rôles**. Par défaut, un joueur n'a **aucun rôle**, donc **aucune commande**. Seuls les **opérateurs** (`/op`, ou l'hôte en solo avec les cheats) ont tout d'office (désactivable).
- Les **commandes vanilla par défaut** (`/help`, `/me`, `/msg`, `/list`, `/trigger`...) restent accessibles à tous les joueurs, comme dans Minecraft de base. Un rôle peut en plus ouvrir une commande vanilla réservée aux op (`minecraft.command.give`...).
- Rôles avec **héritage**, **priorité**, **préfixe / suffixe** colorés (chat et Tab), jokers `*` / `essentials.*` et **négations** `-essentials.fly`.
- Tout se gère en jeu avec `/role` ou dans `roles.json`, **sans redémarrage**.

### 🧭 Téléportation
Homes multiples (nombre max réglable par rôle), warps, spawn, `/back` (y compris après la mort et après un `/tp` vanilla), demandes `/tpa` et `/tpahere` avec boutons **[Accepter] [Refuser]** cliquables, `/tptoggle`, téléportation admin, `/tpall`, `/rtp` aléatoire, `/top`. **Délai** de téléportation (annulé si le joueur bouge) et **temps de recharge** configurables.

### 🛠️ Joueur / admin
Soin, nourriture, vol, mode dieu, modes de jeu (`/gmc`, `/gms`...), vitesse, **vanish**, `/invsee` (inventaire en direct), coffre de l'End, établi portable, réparation, chapeau, `/more` (pile complète), `/suicide`, `/near`, `/seen`, `/list`, jour / nuit / soleil / orage.

### 💬 Chat
Format du chat avec le préfixe du rôle, **messages privés** et `/r`, **mails** hors ligne, `/broadcast`, **surnoms** colorés (et `/realname`), AFK manuel et automatique, `/ignore`, MOTD, règlement, `/helpop`, SocialSpy.

### 🚨 Modération
Expulsion (y compris `/kickall`), **bannissement définitif ou temporaire** (liste de bannis vanilla), **mute** temporaire, **prisons** (commandes bloquées, impossible de s'enfuir, libération automatique), **gel** d'un joueur, journal de modération pour l'équipe.

## 📦 Installation

**Forge**

1. Installer **Minecraft Forge 1.20.1** (47.x).
2. Placer `lapapeterie_essentials-1.0.1.jar` dans le dossier `mods/` **du serveur**.
   Les joueurs **n'ont pas besoin** de l'installer (mod 100 % serveur). Il fonctionne aussi en solo.
3. Lancer le serveur une première fois : les fichiers de configuration sont créés dans `config/lapapeterie_essentials/`.

**Fabric**

1. Installer **Fabric Loader** (0.15 ou plus) pour Minecraft 1.20.1, avec **[Fabric API](https://modrinth.com/mod/fabric-api)** et **[Forge Config API Port](https://modrinth.com/mod/forge-config-api-port)** (8.x).
2. Placer `lapapeterie_essentials-fabric-1.0.1.jar` dans le dossier `mods/` **du serveur**. Comme sur Forge, les joueurs n'ont pas besoin de l'installer.
3. Mêmes commandes, mêmes rôles, mêmes fichiers (`config/lapapeterie_essentials/`, données par monde) que la version Forge.

## 🎮 Prise en main

1. Mettez-vous **opérateur** (`op <votre_pseudo>` dans la console) : un opérateur a accès à toutes les commandes du mod. En solo, l'hôte a tout dès que les cheats sont activés.
2. Donnez le rôle de base à vos joueurs : `/role give <joueur> joueur`.
3. Placez le spawn (`/setspawn`), quelques warps (`/setwarp boutique`) et une prison (`/setjail prison`).
4. Adaptez les rôles : `/role add builder` pour créer un rôle, `/role builder permission add fly` pour lui donner `/fly`...

> 💡 Pour qu'un rôle soit donné **à tout le monde automatiquement**, ajoutez ses permissions au rôle `default` (ou faites hériter `default` d'un autre rôle). Il est vide par défaut.

## 🔑 Rôles et permissions

Les rôles sont définis dans `config/lapapeterie_essentials/roles.json`. Quatre rôles d'exemple sont fournis (**attribués à personne**) :

| Rôle | Priorité | Préfixe | Contenu |
|---|---|---|---|
| `default` | 0 | — | Vide : s'applique à **tous** les joueurs. |
| `joueur` | 10 | — | Homes (3), spawn, warps, `/back`, `/tpa`, messages, mails, AFK, `/ignore`, MOTD, règlement, `/list`, `/seen`. |
| `vip` | 20 | `[VIP]` | `joueur` + 10 homes, `/hat`, `/workbench`, `/enderchest`, `/nick`, couleurs dans le chat, `/rtp`, `/top`. |
| `moderateur` | 50 | `[Modo]` | `vip` + kick, mute, ban, tempban, prison, freeze, vanish, invsee, `/tp` vanilla, SocialSpy, notifications de modération. |
| `admin` | 100 | `[Admin]` | `*` (tout). |

### Règles
- **Nom des permissions** : `essentials.<commande>` (nom principal de la commande, pas l'alias). Ex. `/gmc` → `essentials.gamemode`, `/ec` → `essentials.enderchest`.
- Viser un **autre joueur** : `essentials.<commande>.others` (ex. `essentials.heal.others`).
- **Commandes vanilla** : les non-op gardent celles de Minecraft par défaut ; `minecraft.command.<nom>` en ouvre une autre (ex. `minecraft.command.give`).
- **Jokers** : `*` donne tout, `essentials.*` toutes les commandes du mod, `essentials.home.*` le home et ses sous-permissions.
- **Négation** : `-essentials.fly` retire la permission même si un autre rôle la donne.
- **Héritage** : un rôle reçoit les permissions des rôles listés dans `heritage`.
- **Priorité** : le préfixe / suffixe affiché est celui du rôle le plus prioritaire du joueur.
- La **console**, les **blocs de commande** et les **fonctions** ont toutes les permissions.

### Permissions spéciales

| Permission | Effet |
|---|---|
| `essentials.sethome.max.<n>` | Nombre maximum de homes (la plus grande valeur l'emporte). |
| `essentials.sethome.unlimited` | Homes illimités. |
| `essentials.home.others` | `/home joueur:nom` pour aller au home d'un autre (`/home joueur:` liste ses homes). |
| `essentials.warps.<nom>` | Accès à un warp précis (si `permission_par_warp = true`). |
| `essentials.back.ondeath` | `/back` ramène au lieu de la mort. |
| `essentials.teleport.timer.bypass` | Pas de délai de téléportation. |
| `essentials.teleport.cooldown.bypass` | Pas de temps de recharge. |
| `essentials.tptoggle.override` | Envoyer un `/tpa` même à un joueur qui les refuse. |
| `essentials.repair.all` | `/repair all`. |
| `essentials.invsee.modify` | Modifier l'inventaire vu avec `/invsee`. |
| `essentials.enderchest.modify` | Modifier le coffre de l'End d'un autre joueur. |
| `essentials.vanish.see` | Voir les joueurs en vanish. |
| `essentials.chat.color` | Couleurs `&` dans le chat et les messages privés. |
| `essentials.nick.color` | Couleurs `&` dans le surnom. |
| `essentials.mail.sendall` | `/mail sendall`. |
| `essentials.helpop.receive` | Recevoir les `/helpop`. |
| `essentials.notify` | Recevoir le journal de modération (kick, ban, mute, prison). |
| `essentials.seen.ip` | Voir la dernière IP avec `/seen`. |
| `essentials.afk.kickexempt` | Jamais expulsé pour inactivité. |
| `essentials.kick.exempt`, `.ban.exempt`, `.mute.exempt`, `.jail.exempt`, `.freeze.exempt`, `.ignore.exempt` | Protège contre l'action correspondante. |

## 💬 Commandes et configuration

### Commandes

`<obligatoire>` `[facultatif]` — la permission est `essentials.<nom>` sauf mention contraire.

#### Téléportation

| Commande | Alias | Effet |
|---|---|---|
| `/home [nom]` | | Va à un home (liste cliquable s'il y en a plusieurs). |
| `/homes` | | Liste vos homes. *(permission `essentials.home`)* |
| `/sethome [nom]` | `createhome` | Définit un home (`home` par défaut). |
| `/delhome <nom>` | `remhome`, `rmhome` | Supprime un home. |
| `/warp [nom] [joueur]` | `warps` | Va à un warp, ou liste les warps. |
| `/setwarp <nom>` / `/delwarp <nom>` | | Crée / supprime un warp. |
| `/spawn [joueur]` / `/setspawn` | | Va au spawn / le définit. |
| `/back [joueur]` | `return` | Retour à la position précédente. |
| `/tpa <joueur>` | `call`, `tpask` | Demande à aller vers un joueur. |
| `/tpahere <joueur>` | | Demande à un joueur de venir. |
| `/tpaccept` / `/tpdeny` | `tpyes` / `tpno` | Accepte / refuse la dernière demande. |
| `/tpacancel` | | Annule vos demandes envoyées. |
| `/tptoggle` | | Refuse / accepte les demandes. |
| `/tp`, `/teleport` | — | Commandes vanilla (non remplacées), ouvertes aux rôles par `minecraft.command.tp` / `minecraft.command.teleport` ; `/back` ramène au point de départ. |
| `/tphere <joueur>` | `s`, `tpohere` | Amène un joueur à vous. |
| `/tpall` | | Amène tout le monde à vous. |
| `/rtp` | `tpr`, `randomtp`, `wild` | Téléportation aléatoire. |
| `/top` | | Va au bloc le plus haut. |

#### Joueur / admin

| Commande | Alias | Effet |
|---|---|---|
| `/heal [joueur]` | | Soigne (vie, faim, feu, effets). |
| `/feed [joueur]` | `eat` | Rassasie. |
| `/fly [joueur]` | | Active / désactive le vol. |
| `/god [joueur]` | `tgm`, `godmode` | Mode dieu (invincible, sans faim). |
| `/gamemode <mode> [joueur]` | `gm` | Mode de jeu (remplace la commande vanilla). |
| `/gmc` `/gms` `/gma` `/gmsp [joueur]` | | Raccourcis. *(permission `essentials.gamemode`)* |
| `/speed [fly\|walk] <0-10> [joueur]` | | Vitesse de vol ou de marche (1 = normal). |
| `/vanish [joueur]` | `v` | Devient invisible (Tab, monde, `/list`, autocomplétion). |
| `/invsee <joueur>` | | Voir l'inventaire d'un joueur. |
| `/enderchest [joueur]` | `ec`, `echest` | Ouvre un coffre de l'End. |
| `/workbench` | `wb`, `craft` | Établi portable. |
| `/clearinventory [joueur]` | `ci`, `clearinvent` | Vide l'inventaire. |
| `/repair [all]` | `fix` | Répare l'objet en main (ou tout). |
| `/hat` | `head` | Met l'objet en main sur la tête. |
| `/more` | | Complète la pile en main. |
| `/near [rayon]` | `nearby` | Joueurs proches. |
| `/list` | `online`, `who`, `playerlist` | Joueurs connectés (remplace `/list`). |
| `/seen <joueur>` | | Dernière connexion. |
| `/suicide` | | Se tuer. |
| `/day` `/night` `/sun` `/storm` | `thunder` | Temps et météo. |

#### Chat

| Commande | Alias | Effet |
|---|---|---|
| `/msg <joueur> <message>` | `tell`, `w`, `m`, `t`, `pm`, `whisper` | Message privé (remplace `/msg` vanilla). |
| `/r <message>` | `reply` | Répond au dernier message. |
| `/mail [read\|clear]`, `/mail send <joueur> <message>`, `/mail sendall <message>` | | Mails, même hors ligne. |
| `/broadcast <message>` | `bc`, `bcast`, `announce` | Annonce à tout le serveur. |
| `/nick <surnom\|off>`, `/nick <joueur> <surnom>` | `nickname` | Surnom (couleurs `&` avec `essentials.nick.color`). |
| `/realname <surnom>` | | Retrouve le pseudo derrière un surnom. |
| `/afk [joueur]` | `away` | Passe AFK. |
| `/ignore [joueur]` | `unignore` | Ignore / n'ignore plus un joueur (sans argument : liste). |
| `/motd` / `/rules` | `regles` | Message du jour / règlement. |
| `/helpop <message>` | `ac`, `amsg` | Message à l'équipe. |

#### Modération

| Commande | Alias | Effet |
|---|---|---|
| `/kick <joueur> [raison]` | | Expulse (remplace `/kick`). |
| `/kickall [raison]` | | Expulse tout le monde. |
| `/ban <joueur> [raison]` | | Bannit définitivement (remplace `/ban`). |
| `/tempban <joueur> <durée> [raison]` | | Bannit temporairement. |
| `/unban <joueur>` | `pardon` | Débannit. |
| `/mute <joueur> [durée\|perm] [raison]` | `silence` | Rend muet (sans durée : bascule). |
| `/unmute <joueur>` | | Rend la parole. |
| `/setjail <nom>` / `/deljail <nom>` / `/jails` | | Gère les prisons. |
| `/jail <joueur> <prison> [durée]` | `togglejail`, `tjail` | Envoie en prison. |
| `/unjail <joueur>` | | Libère. |
| `/freeze <joueur>` | `gel` | Gèle / dégèle. |
| `/socialspy` | | Voir tous les messages privés. |

Durées : `30s`, `10m`, `2h`, `1d` (ou `1j`), `1w`, `1mo`, `1a`, combinables : `1d12h`.

#### Rôles et administration

| Commande | Effet |
|---|---|
| `/role list` | Liste des rôles. |
| `/role add <role>` | Crée un rôle (vide). |
| `/role <role>` | Détail d'un rôle (priorité, préfixe, héritage, permissions). |
| `/role <role> permission add <commande>` | Donne une commande au rôle : `/role vip permission add fly`. |
| `/role <role> permission remove <commande>` | Retire une commande au rôle. |
| `/role <role> permission list` | Permissions du rôle. |
| `/role <role> delete` | Supprime le rôle. |
| `/role <role> prefix <texte\|off>` / `/role <role> suffix <texte\|off>` | Préfixe / suffixe (couleurs `&`). |
| `/role <role> priority <nombre>` | Priorité d'affichage. |
| `/role <role> parent add\|remove <role>` | Héritage. |
| `/role give <joueur> <role>` / `/role take <joueur> <role>` | Donne / retire un rôle à un joueur (même hors ligne). |
| `/role player <joueur>` | Rôles d'un joueur. |
| `/role check <joueur> <commande>` | Teste si un joueur a accès à une commande. |
| `/essentials reload` | Recharge config, messages et rôles. *(alias `ess`)* |
| `/essentials version` | Version du mod. |

Pour `permission add/remove` et `check`, on peut donner :
- **un nom de commande** (l'autocomplétion les propose tous) : `fly`, `tpa`, `home`… Les alias marchent aussi (`gmc` → `essentials.gamemode`), ainsi que les commandes vanilla (`give` → `minecraft.command.give`) ;
- **une permission complète** pour les cas spéciaux : `essentials.sethome.max.5`, `essentials.heal.others`, `essentials.*`, `*` ;
- **une négation** avec `-` : `-fly` retire `/fly` même si un autre rôle le donne.

`/role` demande `essentials.role` (alias `roles`, `rank`), `/essentials` demande `essentials.essentials`. Les noms `list`, `add`, `give`, `take`, `player` et `check` ne peuvent pas être utilisés comme nom de rôle.

### Configuration

Tout est dans `config/lapapeterie_essentials/` :

| Fichier | Contenu |
|---|---|
| `config.toml` | Réglages (commenté) : permissions, délais de téléportation, homes, `/rtp`, AFK, format du chat, MOTD, règlement, commandes bloquées pour les muets et les prisonniers... Rechargé automatiquement à la modification. |
| `roles.json` | Définition des rôles. Modifiable à la main puis `/essentials reload`. |
| `messages.json` | **Tous les textes** du mod (couleurs `&`, valeurs `{0}`, `{1}`...). Les nouveaux messages sont ajoutés automatiquement lors des mises à jour. |

Principaux réglages de `config.toml` :

| Section | Option | Défaut | Effet |
|---|---|---|---|
| `permissions` | `operateurs_toutes_permissions` | `true` | Les opérateurs (niveau 4) ont tout sans rôle. `false` = même les opérateurs passent par les rôles. |
| | `controler_commandes_vanilla` | `true` | Permet d'ouvrir des commandes vanilla d'op aux non-op avec `minecraft.command.<nom>`. Les commandes vanilla par défaut restent accessibles à tous. |
| | `commandes_desactivees` | `[]` | Commandes du mod à ne pas charger (la version vanilla est alors gardée). |
| `teleportation` | `delai` / `temps_recharge` | `0` / `0` | En secondes. |
| | `annuler_si_mouvement` | `true` | Annule la téléportation si le joueur bouge. |
| | `expiration_tpa` | `120` | Durée de validité d'un `/tpa`. |
| | `homes_max` | `1` | Homes par défaut (augmentable par rôle). |
| | `permission_par_warp` | `false` | Un warp = une permission. |
| | `back_a_la_mort` | `true` | `/back` après la mort. |
| | `spawn_premiere_connexion` / `reapparition_au_spawn` | `true` / `true` | Utilisation du `/setspawn`. |
| | `rtp_distance_min` / `rtp_distance_max` | `500` / `5000` | Zone de `/rtp`. |
| `joueur` | `afk_automatique` / `afk_expulsion` | `300` / `0` | En secondes, 0 = désactivé. |
| `chat` | `format_active` / `format` | `true` / `{prefixe}{nom}{suffixe}&r: {message}` | Format du chat. |
| | `prefixe_tab` | `true` | Préfixe du rôle dans la liste Tab. |
| | `surnom_prefixe` / `surnom_longueur_max` | `~` / `16` | Surnoms. |
| | `motd` / `regles` / `motd_a_la_connexion` | | Textes de `/motd` et `/rules`. |
| `moderation` | `commandes_bloquees_muet` | `msg`, `r`, `mail`, `me`... | Interdites aux muets. |
| | `commandes_autorisees_prison` | `helpop`, `rules` | Seules commandes possibles en prison. |
| | `rayon_prison` | `5` | Distance avant d'être ramené en cellule. |

## 🔧 Fonctionnement technique

- **Mod serveur uniquement** : aucun objet, bloc ni paquet réseau personnalisé ; les clients vanilla ou moddés se connectent sans l'installer.
- Les commandes sans permission sont **retirées de l'arbre de commandes envoyé au client** (Brigadier `requires`) : c'est le client qui affiche « Unknown or incomplete command ». L'arbre est renvoyé immédiatement quand les rôles d'un joueur changent.
- Les commandes vanilla remplacées (`gamemode`, `msg`/`tell`/`w`, `kick`, `ban`, `pardon`, `list`) sont retirées puis réenregistrées, en gardant leurs droits vanilla (tout le monde garde `/msg`, `/tell`, `/w` et `/list`) ; les autres commandes vanilla peuvent en plus être ouvertes par `minecraft.command.<nom>` (la console garde ses droits).
- Données par monde dans `<monde>/lapapeterie_essentials/` : `joueurs/<uuid>.json` (homes, surnom, mails, mute, prison...), `warps.json`, `prisons.json`, `spawn.json`, `roles_joueurs.json`.
- Les bannissements utilisent la **liste de bannis vanilla** (`banned-players.json`), avec date d'expiration pour `/tempban`.
- Le vanish est géré côté serveur : retrait de la liste Tab et de l'entité chez les joueurs qui n'ont pas `essentials.vanish.see`.
- **Forge et Fabric** partagent le même code (`src/main/java`) : le sous-projet `fabric/` le compile en remplaçant seulement le point d'entrée, les événements et l'enregistrement des commandes ; les événements absents de la Fabric API (commandes bloquées, `/tp` pour `/back`, surnoms, liste Tab, vanish) passent par des mixins.
- Inspiré d'[EssentialsX](https://github.com/EssentialsX/Essentials) (plugin Bukkit/Spigot) ; code entièrement réécrit pour Forge et Fabric. Voir les [crédits](#-crédits-et-licence).

## 🛠️ Compiler depuis les sources

Prérequis : un JDK 17 ou plus récent (Gradle télécharge automatiquement un JDK 17 si besoin).

```bash
./gradlew build             # Forge  → build/libs/lapapeterie_essentials-1.0.1.jar
./gradlew -p fabric build   # Fabric → fabric/build/libs/lapapeterie_essentials-fabric-1.0.1.jar
./gradlew runServer         # lancer un serveur de test (Forge)
```

## 🧩 La suite La Papeterie

La Papeterie est une suite de mods développée par **Bready**, en collaboration avec **Yahiito**. Les projets restent indépendants : leurs dépendances sont indiquées dans chaque dépôt.

| Mod | Auteur | Description |
|---|---|---|
| [La Papeterie - ArchitectureCraft](https://github.com/Bready214/LaPapeterie-ArchitectureCraft) | Bready | Portage 1.20.1 d'ArchitectureCraft : toits, colonnes, arches, fenêtres, escaliers… |
| [La Papeterie - Casino](https://github.com/Bready214/LaPapeterie-Casino) | Bready | Jetons de casino et caisse de change pour MineVegas Casino. |
| [La Papeterie - CinemaTV](https://github.com/Bready214/LaPapeterie-CinemaTV) | Bready | Écrans de cinéma et télévisions avec un OS intégré et un navigateur web. |
| [La Papeterie - ColonyLife](https://github.com/Bready214/LaPapeterie-ColonyLife) | Bready | Citoyens MineColonies vivants : discussions par IA, mémoire, affinité. |
| [La Papeterie - EarthHudFix](https://github.com/Bready214/LaPapeterie-EarthHudFix) | Bready | Masque les lignes de debug d'Earth Platform quand l'écran F3 est fermé. |
| [La Papeterie - Économie](https://github.com/Yahiito/LaPapeterie-Economie) | Yahiito | Euros, comptes bancaires, cartes bancaires avec code, distributeurs. |
| [La Papeterie - Electricity](https://github.com/Bready214/LaPapeterie-Electricity) | Bready | Électricité réaliste : volts, ampères, câbles, générateurs, batteries et machines. |
| [La Papeterie - EssentialsX](https://github.com/Yahiito/LaPapeterie-EssentialsX) | Yahiito | Commandes essentielles (téléportation, admin, chat, modération) avec rôles et permissions. |
| [La Papeterie - FlenixRoads](https://github.com/Bready214/LaPapeterie-FlenixRoads) | Bready | Portage 1.20.1 de FlenixRoads : routes à hauteur variable, peintures au sol, trottoirs. |
| [La Papeterie - MalisisDoors](https://github.com/Bready214/LaPapeterie-MalisisDoors) | Bready | Portage 1.20.1 de MalisisDoors : portes animées et coulissantes, rideaux, digicode… |
| [La Papeterie - MinePhone](https://github.com/Bready214/LaPapeterie-MinePhone) | Bready | Téléphones fonctionnels : carte SIM, appels, messages, photos, store d'applications, MineChats. |
| [La Papeterie - MTR](https://github.com/Yahiito/LaPapeterie-MTR) | Yahiito | Addon Minecraft Transit Railway : rails tout droit et rapides, styles de voie, rames, écrans et annonces de gare. |
| [La Papeterie - NoCraft](https://github.com/Yahiito/LaPapeterie-NoCraft) | Yahiito | Désactivation des recettes de craft en jeu, par recette ou par mod. |
| [La Papeterie - PersoManager](https://github.com/Bready214/LaPapeterie-PersoManager) | Bready | Création et personnalisation du personnage (taille, carrure, tête, couleur, nom RP). |
| [La Papeterie - Qualité](https://github.com/Yahiito/LaPapeterie-Qualite) | Yahiito | Un seul écran pour choisir la qualité des textures de chaque mod, de 16x16 à 512x512. |
| [La Papeterie - Temps](https://github.com/Yahiito/LaPapeterie-Temps) | Yahiito | Durée des journées réglable, soleil qui se couche plus tard l'été, calendrier du monde commun aux mods. |
| [La Papeterie - Véhicules](https://github.com/Yahiito/LaPapeterie-Vehicules) | Yahiito | Addon Immersive Vehicles : stations-service, radars, avis de contravention, cartes grises. |
| [La Papeterie - WorldGuard](https://github.com/Yahiito/LaPapeterie-WorldGuard) | Yahiito | Régions protégées avec flags, membres et règles pour chaque mod installé. |

## 📄 Crédits et licence

Ce mod est une adaptation pour Forge du célèbre plugin **[EssentialsX](https://essentialsx.net)** (Bukkit / Spigot / Paper).
Toutes les idées de commandes, leurs noms, leurs alias et leur fonctionnement viennent de leur travail :

- **[L'équipe EssentialsX et ses contributeurs](https://github.com/EssentialsX/Essentials/graphs/contributors)**, qui maintiennent [EssentialsX](https://github.com/EssentialsX/Essentials) (licence GPL-3.0) ;
- les **auteurs du plugin Essentials d'origine**, dont EssentialsX est la suite.

Merci à eux ! 💛

*La Papeterie - EssentialsX n'est ni affilié à l'équipe EssentialsX ni soutenu par elle. Le code a été entièrement réécrit pour Forge, sans réutiliser celui du plugin. Pour un problème avec ce mod, ouvrez une issue [ici](https://github.com/Yahiito/LaPapeterie-EssentialsX/issues), pas chez EssentialsX.*

### Licence

© Yahiito — Tous droits réservés (code de ce mod). EssentialsX appartient à ses auteurs respectifs.
