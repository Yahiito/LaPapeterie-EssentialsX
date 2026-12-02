package fr.lapapeterie.essentials.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * config/lapapeterie_essentials/config.toml
 * Les messages sont dans messages.json et les rôles dans roles.json (même dossier).
 */
public final class EssConfig {
    public static final ForgeConfigSpec SPEC;

    // Permissions
    public static final ForgeConfigSpec.BooleanValue OPS_ALL_PERMISSIONS;
    public static final ForgeConfigSpec.BooleanValue VANILLA_PERMISSIONS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISABLED_COMMANDS;

    // Téléportation
    public static final ForgeConfigSpec.IntValue TELEPORT_DELAY;
    public static final ForgeConfigSpec.IntValue TELEPORT_COOLDOWN;
    public static final ForgeConfigSpec.BooleanValue TELEPORT_CANCEL_ON_MOVE;
    public static final ForgeConfigSpec.IntValue TPA_TIMEOUT;
    public static final ForgeConfigSpec.IntValue HOMES_MAX;
    public static final ForgeConfigSpec.BooleanValue WARP_PER_PERMISSION;
    public static final ForgeConfigSpec.BooleanValue BACK_ON_DEATH;
    public static final ForgeConfigSpec.BooleanValue SPAWN_ON_FIRST_JOIN;
    public static final ForgeConfigSpec.BooleanValue RESPAWN_AT_SPAWN;
    public static final ForgeConfigSpec.IntValue RTP_MIN;
    public static final ForgeConfigSpec.IntValue RTP_MAX;

    // Joueur
    public static final ForgeConfigSpec.IntValue NEAR_RADIUS;
    public static final ForgeConfigSpec.IntValue AFK_AUTO;
    public static final ForgeConfigSpec.IntValue AFK_KICK;

    // Chat
    public static final ForgeConfigSpec.BooleanValue CHAT_FORMAT_ENABLED;
    public static final ForgeConfigSpec.ConfigValue<String> CHAT_FORMAT;
    public static final ForgeConfigSpec.BooleanValue TAB_PREFIX;
    public static final ForgeConfigSpec.IntValue NICK_MAX_LENGTH;
    public static final ForgeConfigSpec.ConfigValue<String> NICK_PREFIX;
    public static final ForgeConfigSpec.BooleanValue MOTD_ON_JOIN;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MOTD;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> RULES;

    // Modération
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MUTE_BLOCKED_COMMANDS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> JAIL_ALLOWED_COMMANDS;
    public static final ForgeConfigSpec.IntValue JAIL_RADIUS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Permissions.",
                "Les permissions sont données UNIQUEMENT par les rôles (fichier roles.json, ou la commande /role).",
                "Par défaut, un joueur n'a aucun rôle : il n'a donc accès à aucune commande du mod.",
                "Une commande sans permission n'est pas proposée au joueur et répond « Unknown or incomplete command ».",
                "Exception : les opérateurs (/op, ou l'hôte en solo avec les cheats) ont tout, voir ci-dessous.")
                .push("permissions");
        OPS_ALL_PERMISSIONS = b.comment("Si true, les opérateurs (niveau 4 : /op, ou l'hôte d'une partie solo avec les cheats)",
                        "ont toutes les permissions, sans avoir besoin de rôle. Mettre false pour que même les opérateurs passent par les rôles.")
                .define("operateurs_toutes_permissions", true);
        VANILLA_PERMISSIONS = b.comment("Les commandes vanilla gardent toujours leurs droits d'origine : les non-op gardent /help, /me, /msg, /list...",
                        "et les opérateurs gardent /give, /time... Si true, un rôle peut EN PLUS ouvrir une commande vanilla",
                        "à un joueur non-op avec minecraft.command.<nom> (ex. minecraft.command.give). Nécessite un redémarrage.")
                .define("controler_commandes_vanilla", true);
        DISABLED_COMMANDS = b.comment("Commandes du mod à ne pas enregistrer (nom principal, ex. \"rtp\", \"nick\").",
                        "Si une commande remplace une commande vanilla (tp, gamemode, msg, kick, ban, list), la version vanilla est conservée. Nécessite un redémarrage.")
                .defineListAllowEmpty(List.of("commandes_desactivees"), List::of, o -> o instanceof String);
        b.pop();

        b.comment("Téléportation : /home, /warp, /spawn, /back, /tpa, /rtp...").push("teleportation");
        TELEPORT_DELAY = b.comment("Délai (secondes) avant une téléportation. 0 = immédiat. Ignoré avec essentials.teleport.timer.bypass")
                .defineInRange("delai", 0, 0, 3600);
        TELEPORT_COOLDOWN = b.comment("Temps d'attente (secondes) entre deux téléportations. 0 = aucun. Ignoré avec essentials.teleport.cooldown.bypass")
                .defineInRange("temps_recharge", 0, 0, 86400);
        TELEPORT_CANCEL_ON_MOVE = b.comment("Annuler la téléportation si le joueur bouge pendant le délai.")
                .define("annuler_si_mouvement", true);
        TPA_TIMEOUT = b.comment("Durée de validité (secondes) d'une demande /tpa.")
                .defineInRange("expiration_tpa", 120, 5, 3600);
        HOMES_MAX = b.comment("Nombre de homes par défaut. Un rôle peut l'augmenter avec essentials.sethome.max.<nombre>",
                        "(ex. essentials.sethome.max.10) ou le retirer avec essentials.sethome.unlimited.")
                .defineInRange("homes_max", 1, 0, 1000);
        WARP_PER_PERMISSION = b.comment("Si true, chaque warp demande la permission essentials.warps.<nom> (ou essentials.warps.*).")
                .define("permission_par_warp", false);
        BACK_ON_DEATH = b.comment("Enregistrer le lieu de mort pour /back (le joueur doit avoir essentials.back.ondeath).")
                .define("back_a_la_mort", true);
        SPAWN_ON_FIRST_JOIN = b.comment("Téléporter les nouveaux joueurs au /setspawn lors de leur première connexion.")
                .define("spawn_premiere_connexion", true);
        RESPAWN_AT_SPAWN = b.comment("Faire réapparaître au /setspawn les joueurs morts qui n'ont pas de lit.")
                .define("reapparition_au_spawn", true);
        RTP_MIN = b.comment("/rtp : distance minimale (blocs) depuis le point d'apparition du monde.")
                .defineInRange("rtp_distance_min", 500, 0, 30_000_000);
        RTP_MAX = b.comment("/rtp : distance maximale (blocs) depuis le point d'apparition du monde.")
                .defineInRange("rtp_distance_max", 5000, 1, 30_000_000);
        b.pop();

        b.comment("Commandes joueur et admin.").push("joueur");
        NEAR_RADIUS = b.comment("Rayon par défaut de /near.").defineInRange("rayon_near", 200, 1, 10000);
        AFK_AUTO = b.comment("Passer AFK automatiquement après X secondes d'inactivité. 0 = désactivé.")
                .defineInRange("afk_automatique", 300, 0, 86400);
        AFK_KICK = b.comment("Expulser après X secondes d'inactivité. 0 = désactivé. Ignoré avec essentials.afk.kickexempt")
                .defineInRange("afk_expulsion", 0, 0, 86400);
        b.pop();

        b.comment("Chat, messages privés, surnoms, MOTD.").push("chat");
        CHAT_FORMAT_ENABLED = b.comment("Mettre en forme le chat (préfixe du rôle, surnom, couleurs) et appliquer /ignore au chat public.")
                .define("format_active", true);
        CHAT_FORMAT = b.comment("Format du chat. Variables : {prefixe} {suffixe} {nom} {pseudo} {message}. Couleurs avec & (ex. &6).",
                        "Les joueurs ayant essentials.chat.color peuvent utiliser les couleurs & dans leurs messages.")
                .define("format", "{prefixe}{nom}{suffixe}&r: {message}");
        TAB_PREFIX = b.comment("Afficher le préfixe du rôle et le surnom dans la liste des joueurs (Tab).")
                .define("prefixe_tab", true);
        NICK_MAX_LENGTH = b.comment("Longueur maximale d'un surnom (sans les codes couleur).")
                .defineInRange("surnom_longueur_max", 16, 1, 64);
        NICK_PREFIX = b.comment("Texte ajouté devant les surnoms (comme le « ~ » d'EssentialsX). Vide = rien.")
                .define("surnom_prefixe", "~");
        MOTD_ON_JOIN = b.comment("Afficher le MOTD à la connexion (le joueur doit avoir essentials.motd).")
                .define("motd_a_la_connexion", true);
        MOTD = b.comment("Message du jour (/motd). Variables : {joueur} {connectes} {max}.")
                .defineListAllowEmpty(List.of("motd"), () -> List.of(
                        "&6Bienvenue, {joueur}&6 !",
                        "&7Joueurs connectés : &f{connectes}&7/&f{max}",
                        "&7Tapez &f/rules &7pour lire le règlement."), o -> o instanceof String);
        RULES = b.comment("Règlement (/rules).")
                .defineListAllowEmpty(List.of("regles"), () -> List.of(
                        "&6--- Règlement ---",
                        "&f1. &7Respectez les autres joueurs.",
                        "&f2. &7Pas de triche ni d'exploitation de bug.",
                        "&f3. &7Pas de spam ni de publicité."), o -> o instanceof String);
        b.pop();

        b.comment("Modération.").push("moderation");
        MUTE_BLOCKED_COMMANDS = b.comment("Commandes interdites aux joueurs rendus muets.")
                .defineListAllowEmpty(List.of("commandes_bloquees_muet"), () -> List.of(
                        "msg", "tell", "w", "m", "t", "pm", "whisper", "r", "reply", "mail", "me", "say",
                        "teammsg", "tm", "helpop", "broadcast", "bc", "nick"), o -> o instanceof String);
        JAIL_ALLOWED_COMMANDS = b.comment("Seules commandes autorisées aux joueurs en prison.")
                .defineListAllowEmpty(List.of("commandes_autorisees_prison"), () -> List.of("helpop", "rules"), o -> o instanceof String);
        JAIL_RADIUS = b.comment("Distance maximale (blocs) qu'un prisonnier peut parcourir avant d'être ramené.")
                .defineInRange("rayon_prison", 5, 1, 1000);
        b.pop();

        SPEC = b.build();
    }

    private EssConfig() {}
}
