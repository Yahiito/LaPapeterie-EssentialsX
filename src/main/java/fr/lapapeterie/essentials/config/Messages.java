package fr.lapapeterie.essentials.config;

import com.google.gson.reflect.TypeToken;
import fr.lapapeterie.essentials.LaPapeterieEssentials;
import fr.lapapeterie.essentials.data.Json;
import fr.lapapeterie.essentials.perm.Perms;
import fr.lapapeterie.essentials.util.Text;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tous les textes du mod : config/lapapeterie_essentials/messages.json.
 * Couleurs avec &amp; ; {0}, {1}... sont remplacés par les valeurs.
 * Les clés manquantes sont ajoutées automatiquement avec leur texte par défaut.
 */
public final class Messages {
    private static final Map<String, String> DEFAULTS = new LinkedHashMap<>();
    private static Map<String, String> messages = new LinkedHashMap<>();

    private Messages() {}

    private static void def(String key, String value) {
        DEFAULTS.put(key, value);
    }

    static {
        // Général
        def("pas_permission", "&cVous n'avez pas la permission.");
        def("joueur_introuvable", "&cJoueur introuvable : &f{0}");
        def("joueur_jamais_venu", "&cLe joueur &f{0}&c n'est jamais venu sur le serveur.");
        def("nom_invalide", "&cNom invalide (lettres, chiffres, _ et -, 32 caractères max).");
        def("duree_invalide", "&cDurée invalide : &f{0}&c (ex. 30m, 2h, 1d12h, 1w).");
        def("exempte", "&c{0}&c ne peut pas être visé par cette commande.");
        def("permanent", "définitif");
        def("version", "&6La Papeterie - EssentialsX &fv{0}");
        def("credits", "&7Adapté du plugin EssentialsX (essentialsx.net) : merci à l'équipe EssentialsX et à ses contributeurs.");
        def("reload_ok", "&aConfiguration, messages et rôles rechargés.");
        def("bouton_accepter", "Accepter");
        def("bouton_refuser", "Refuser");
        def("tag_afk", " &7[AFK]");
        def("tag_vanish", " &8[caché]");

        // Téléportation
        def("tp_recharge", "&cVous devez attendre &f{0}&c avant de vous téléporter à nouveau.");
        def("tp_delai", "&6Téléportation dans &f{0}&6 seconde(s)...");
        def("tp_delai_immobile", "&6Téléportation dans &f{0}&6 seconde(s), ne bougez pas...");
        def("tp_annule_mouvement", "&cTéléportation annulée : vous avez bougé.");
        def("tp_effectuee", "&6Téléportation effectuée.");
        def("tp_destination_invalide", "&cDestination introuvable (le monde n'existe plus ?).");
        def("tp_vers", "&6Téléporté vers &f{0}&6.");
        def("tp_autre", "&6{0}&6 a été téléporté vers &f{1}&6.");
        def("tp_position", "&6Téléporté en &f{0} {1} {2}&6.");
        def("tphere_ok", "&f{0}&6 a été téléporté jusqu'à vous.");
        def("tpall_recu", "&6Vous avez été téléporté vers &f{0}&6.");
        def("tpall_ok", "&f{0}&6 joueur(s) téléporté(s) jusqu'à vous.");
        def("home_aucun", "&cVous n'avez aucun home. Utilisez &f/sethome&c.");
        def("home_introuvable", "&cHome introuvable : &f{0}");
        def("home_tp", "&6Téléportation vers votre home &f{0}&6.");
        def("home_defini", "&6Home &f{0}&6 défini.");
        def("home_supprime", "&6Home &f{0}&6 supprimé.");
        def("home_max", "&cVous avez atteint le nombre maximum de homes (&f{0}&c).");
        def("homes_liste", "&6Homes : ");
        def("homes_liste_de", "&6Homes de &f{0}&6 : &f{1}");
        def("homes_compte", "&7({0}/{1} homes)");
        def("warp_aucun", "&cAucun warp disponible.");
        def("warps_liste", "&6Warps : ");
        def("warp_introuvable", "&cWarp introuvable : &f{0}");
        def("warp_tp", "&6Téléportation vers le warp &f{0}&6.");
        def("warp_autre", "&f{0}&6 a été envoyé au warp &f{1}&6.");
        def("warp_cree", "&6Warp &f{0}&6 créé.");
        def("warp_supprime", "&6Warp &f{0}&6 supprimé.");
        def("spawn_tp", "&6Téléportation au spawn.");
        def("spawn_autre", "&f{0}&6 a été envoyé au spawn.");
        def("spawn_defini", "&6Spawn défini à votre position.");
        def("back_aucun", "&cAucune position précédente enregistrée.");
        def("back_tp", "&6Retour à votre position précédente.");
        def("tpa_soi_meme", "&cVous ne pouvez pas vous envoyer une demande.");
        def("tpa_bloque", "&f{0}&c n'accepte pas les demandes de téléportation.");
        def("tpa_envoyee", "&6Demande envoyée à &f{0}&6. Elle expire dans &f{1}&6 secondes. &7(/tpacancel pour annuler)");
        def("tpa_recue", "&f{0}&6 demande à se téléporter jusqu'à vous.");
        def("tpahere_recue", "&f{0}&6 vous demande de vous téléporter jusqu'à lui/elle.");
        def("tpa_aucune", "&cVous n'avez aucune demande de téléportation en attente.");
        def("tpa_aucune_envoyee", "&cVous n'avez envoyé aucune demande de téléportation.");
        def("tpa_annulee", "&6Demande(s) de téléportation annulée(s).");
        def("tpa_acceptee", "&6Demande de téléportation acceptée.");
        def("tpa_acceptee_par", "&f{0}&6 a accepté votre demande de téléportation.");
        def("tpa_refusee", "&6Demande de téléportation refusée.");
        def("tpa_refusee_par", "&f{0}&c a refusé votre demande de téléportation.");
        def("tpa_demandeur_parti", "&cLe joueur qui a fait la demande n'est plus connecté.");
        def("tptoggle_on", "&6Vous acceptez à nouveau les demandes de téléportation.");
        def("tptoggle_off", "&6Vous refusez désormais les demandes de téléportation.");
        def("rtp_dimension", "&c/rtp n'est pas disponible dans cette dimension.");
        def("rtp_ok", "&6Téléportation aléatoire vers &f{0} {1} {2}&6.");
        def("rtp_echec", "&cAucun endroit sûr trouvé, réessayez.");
        def("top_ok", "&6Téléporté au sommet.");

        // Joueur / admin
        def("heal_ok", "&6Vous avez été soigné.");
        def("heal_autre", "&f{0}&6 a été soigné.");
        def("feed_ok", "&6Vous êtes rassasié.");
        def("feed_autre", "&f{0}&6 a été rassasié.");
        def("fly_on", "&6Vol &aactivé&6.");
        def("fly_off", "&6Vol &cdésactivé&6.");
        def("fly_on_autre", "&6Vol &aactivé&6 pour &f{0}&6.");
        def("fly_off_autre", "&6Vol &cdésactivé&6 pour &f{0}&6.");
        def("god_on", "&6Mode dieu &aactivé&6.");
        def("god_off", "&6Mode dieu &cdésactivé&6.");
        def("god_on_autre", "&6Mode dieu &aactivé&6 pour &f{0}&6.");
        def("god_off_autre", "&6Mode dieu &cdésactivé&6 pour &f{0}&6.");
        def("gamemode_invalide", "&cMode de jeu inconnu : &f{0}");
        def("gamemode_ok", "&6Mode de jeu : &f{0}&6.");
        def("gamemode_autre", "&6Mode de jeu de &f{0}&6 : &f{1}&6.");
        def("speed_vol", "vol");
        def("speed_marche", "marche");
        def("speed_ok", "&6Vitesse de {0} réglée sur &f{1}&6.");
        def("speed_autre", "&6Vitesse de {1} de &f{0}&6 réglée sur &f{2}&6.");
        def("vanish_on", "&6Vous êtes maintenant &acaché&6.");
        def("vanish_off", "&6Vous êtes maintenant &cvisible&6.");
        def("vanish_on_autre", "&f{0}&6 est maintenant caché.");
        def("vanish_off_autre", "&f{0}&6 est maintenant visible.");
        def("invsee_soi_meme", "&cUtilisez simplement votre inventaire.");
        def("invsee_titre", "Inventaire de {0}");
        def("enderchest_titre", "Coffre de l'End de {0}");
        def("ci_ok", "&6Votre inventaire a été vidé.");
        def("ci_autre", "&6Inventaire de &f{0}&6 vidé.");
        def("repair_impossible", "&cCet objet ne peut pas être réparé.");
        def("repair_ok", "&6Objet réparé.");
        def("repair_tout", "&f{0}&6 objet(s) réparé(s).");
        def("hat_vide", "&cVous devez tenir un objet en main.");
        def("hat_ok", "&6Profitez de votre nouveau chapeau !");
        def("more_vide", "&cVous devez tenir un objet en main.");
        def("more_ok", "&6Pile complétée.");
        def("near_aucun", "&6Personne dans un rayon de &f{0}&6 blocs.");
        def("near_liste", "&6Joueurs à moins de &f{0}&6 blocs : &f{1}");
        def("list_entete", "&6Il y a &f{0}&6 joueur(s) connecté(s) sur &f{1}&6 :");
        def("seen_en_ligne", "&f{0}&6 est &aen ligne&6 depuis &f{1}&6.");
        def("seen_hors_ligne", "&f{0}&6 est &chors ligne&6 depuis &f{1}&6 (&f{2}&6).");
        def("seen_premiere", "&6Première connexion : &f{0}");
        def("seen_ip", "&6Dernière IP : &f{0}");
        def("seen_muet", "&6 - &cmuet");
        def("seen_prison", "&6 - &cen prison ({0})");
        def("seen_banni", "&6 - &cbanni");
        def("suicide", "&f{0}&6 a mis fin à ses jours.");
        def("meteo_soleil", "&6Le soleil revient.");
        def("meteo_orage", "&6Un orage éclate.");
        def("temps_jour", "&6Il fait jour.");
        def("temps_nuit", "&6La nuit tombe.");

        // Chat
        def("r_personne", "&cPersonne à qui répondre.");
        def("r_parti", "&cCe joueur n'est plus connecté.");
        def("msg_soi_meme", "&cVous ne pouvez pas vous écrire à vous-même.");
        def("msg_envoye", "&6[&cmoi &6-> &f{0}&6]&r {1}");
        def("msg_recu", "&6[&f{0} &6-> &cmoi&6]&r {1}");
        def("msg_afk", "&7{0}&7 est AFK et ne répondra peut-être pas.");
        def("socialspy_format", "&7[Spy] {0} -> {1}: {2}");
        def("socialspy_on", "&6SocialSpy &aactivé&6.");
        def("socialspy_off", "&6SocialSpy &cdésactivé&6.");
        def("mail_aucun", "&6Vous n'avez aucun mail.");
        def("mail_entete", "&6--- Vos mails ({0}) ---");
        def("mail_ligne", "&7[{0}] &f{1}&7 : &r{2}");
        def("mail_pied", "&7/mail clear pour tout supprimer.");
        def("mail_vide", "&6Mails supprimés.");
        def("mail_envoye", "&6Mail envoyé à &f{0}&6.");
        def("mail_envoye_tous", "&6Mail envoyé à &f{0}&6 joueur(s).");
        def("mail_nouveau", "&6Vous avez &f{0}&6 mail(s) non lu(s). &7(/mail read)");
        def("broadcast_format", "&6[&4Annonce&6]&a ");
        def("nick_invalide", "&cSurnom invalide (lettres, chiffres, _ et -, {0} caractères max).");
        def("nick_pris", "&cLe surnom &f{0}&c est déjà utilisé.");
        def("nick_ok", "&6Votre surnom est maintenant &f{0}&6.");
        def("nick_autre", "&6Surnom de &f{0}&6 : &f{1}&6.");
        def("nick_retire", "&6Votre surnom a été retiré.");
        def("nick_retire_autre", "&6Surnom de &f{0}&6 retiré.");
        def("realname", "&f{0}&6 est &f{1}&6.");
        def("realname_aucun", "&cAucun joueur n'a de surnom contenant &f{0}&c.");
        def("afk_on", "&7* {0}&7 est maintenant AFK.");
        def("afk_off", "&7* {0}&7 n'est plus AFK.");
        def("afk_expulse", "Expulsé pour inactivité.");
        def("ignore_aucun", "&6Vous n'ignorez personne.");
        def("ignore_liste", "&6Joueurs ignorés : &f{0}");
        def("ignore_soi_meme", "&cVous ne pouvez pas vous ignorer vous-même.");
        def("ignore_impossible", "&cVous ne pouvez pas ignorer &f{0}&c.");
        def("ignore_on", "&6Vous ignorez maintenant &f{0}&6.");
        def("ignore_off", "&6Vous n'ignorez plus &f{0}&6.");
        def("helpop_format", "&4[HelpOp] &f{0}&4 : &r");
        def("helpop_envoye", "&6Votre message a été transmis à l'équipe.");

        // Modération
        def("staff_prefixe", "&7[Modération] ");
        def("kick_raison_defaut", "Expulsé par un modérateur.");
        def("kick_ecran", "&cVous avez été expulsé.\n\n&f{0}");
        def("kick_ok", "&f{0}&6 a expulsé &f{1}&6 : &f{2}");
        def("kickall_ok", "&f{0}&6 joueur(s) expulsé(s).");
        def("ban_raison_defaut", "Banni par un modérateur.");
        def("ban_ecran", "&cVous êtes banni définitivement.\n\n&f{0}");
        def("tempban_ecran", "&cVous êtes banni jusqu'au &f{1}&c.\n\n&f{0}");
        def("ban_ok", "&f{0}&6 a banni &f{1}&6 définitivement : &f{2}");
        def("tempban_ok", "&f{0}&6 a banni &f{1}&6 pour &f{2}&6 : &f{3}");
        def("unban_pas_banni", "&f{0}&c n'est pas banni.");
        def("unban_ok", "&f{0}&6 a débanni &f{1}&6.");
        def("mute_ok", "&f{0}&6 a rendu &f{1}&6 muet (&f{2}&6).");
        def("mute_recu", "&cVous êtes muet ({0}). Raison : &f{1}");
        def("mute_actif", "&cVous êtes muet. Fin : &f{0}&c.");
        def("mute_leve", "&6Vous pouvez de nouveau parler.");
        def("unmute_pas_muet", "&f{0}&c n'est pas muet.");
        def("unmute_ok", "&f{0}&6 a rendu la parole à &f{1}&6.");
        def("prison_creee", "&6Prison &f{0}&6 créée.");
        def("prison_supprimee", "&6Prison &f{0}&6 supprimée.");
        def("prison_introuvable", "&cPrison introuvable : &f{0}");
        def("prison_aucune", "&cAucune prison. Utilisez &f/setjail&c.");
        def("prisons_liste", "&6Prisons : &f{0}");
        def("prison_recu", "&cVous êtes en prison ({0}).");
        def("prison_commande", "&cVous ne pouvez pas utiliser cette commande en prison.");
        def("prison_ramene", "&cVous ne pouvez pas quitter la prison.");
        def("prison_liberation", "&aVous êtes libéré de prison.");
        def("jail_ok", "&f{0}&6 a envoyé &f{1}&6 en prison &f{2}&6 (&f{3}&6).");
        def("unjail_pas_prison", "&f{0}&c n'est pas en prison.");
        def("unjail_ok", "&f{0}&6 a libéré &f{1}&6.");
        def("freeze_on", "&cVous avez été gelé par un modérateur.");
        def("freeze_off", "&aVous n'êtes plus gelé.");
        def("freeze_on_autre", "&f{0}&6 est gelé.");
        def("freeze_off_autre", "&f{0}&6 n'est plus gelé.");

        // Rôles
        def("role_introuvable", "&cRôle introuvable : &f{0}");
        def("role_existe", "&cLe rôle &f{0}&c existe déjà.");
        def("role_cree", "&6Rôle &f{0}&6 créé.");
        def("role_supprime", "&6Rôle &f{0}&6 supprimé.");
        def("role_default_protege", "&cLe rôle « default » s'applique à tout le monde : il ne peut être ni supprimé ni donné.");
        def("role_liste_entete", "&6--- Rôles ---");
        def("role_liste_ligne", "&f{0} &7(priorité {1}, {3} permission(s)) {2}");
        def("role_info_entete", "&6--- Rôle {0} ---");
        def("role_info_detail", "&6Priorité : &f{0}&6 | Préfixe : &f{1}&6 | Suffixe : &f{2}&6 | Hérite de : &f{3}");
        def("role_info_perms", "&6Permissions : &f{0}");
        def("permission_inconnue", "&cCommande inconnue : &f{0}&c. Donnez un nom de commande (ex. fly, tpa, give) ou une permission complète (ex. essentials.sethome.max.5).");
        def("role_nom_invalide", "&cNom de rôle invalide (minuscules, chiffres, _ et -, 32 caractères max ; list, add, give, take, player et check sont réservés).");
        def("role_perm_deja", "&cLe rôle &f{0}&c a déjà &f{1}&c.");
        def("role_perm_absente", "&cLe rôle &f{0}&c n'a pas &f{1}&c.");
        def("role_perm_ajoutee", "&6Permission &f{0}&6 ajoutée au rôle &f{1}&6.");
        def("role_perm_retiree", "&6Permission &f{0}&6 retirée du rôle &f{1}&6.");
        def("role_prefixe", "&6Préfixe du rôle &f{0}&6 : &r{1}");
        def("role_suffixe", "&6Suffixe du rôle &f{0}&6 : &r{1}");
        def("role_priorite", "&6Priorité du rôle &f{0}&6 : &f{1}");
        def("role_parent_invalide", "&cHéritage invalide.");
        def("role_parent_ajoute", "&6Le rôle &f{0}&6 hérite maintenant de &f{1}&6.");
        def("role_parent_retire", "&6Le rôle &f{0}&6 n'hérite plus de &f{1}&6.");
        def("role_deja", "&f{0}&c a déjà le rôle &f{1}&c.");
        def("role_pas", "&f{0}&c n'a pas le rôle &f{1}&c.");
        def("role_donne", "&6Rôle &f{0}&6 donné à &f{1}&6.");
        def("role_retire", "&6Rôle &f{0}&6 retiré à &f{1}&6.");
        def("role_recu", "&6Vous avez reçu le rôle &f{0}&6.");
        def("role_perdu", "&6Vous avez perdu le rôle &f{0}&6.");
        def("role_joueur", "&6Rôles de &f{0}&6 : &f{1}");
        def("role_check_oui", "&f{0}&a a la permission &f{1}&a.");
        def("role_check_non", "&f{0}&c n'a pas la permission &f{1}&c.");
    }

    // ================================================================= chargement

    private static Path file() {
        return LaPapeterieEssentials.configDir().resolve("messages.json");
    }

    public static synchronized void load() {
        Map<String, String> loaded = Files.exists(file())
                ? Json.read(file(), new TypeToken<LinkedHashMap<String, String>>() {}.getType())
                : null;
        Map<String, String> merged = new LinkedHashMap<>();
        boolean changed = loaded == null;
        for (Map.Entry<String, String> e : DEFAULTS.entrySet()) {
            String v = loaded != null ? loaded.get(e.getKey()) : null;
            if (v == null) changed = true;
            merged.put(e.getKey(), v != null ? v : e.getValue());
        }
        messages = merged;
        if (changed && (loaded != null || !Files.exists(file()))) Json.write(file(), merged);
    }

    // ================================================================= accès

    /** Texte coloré, valeurs insérées (les valeurs ne sont pas recolorées). */
    public static String text(String key, Object... args) {
        String raw = messages.getOrDefault(key, DEFAULTS.getOrDefault(key, key));
        String s = Text.colorize(raw);
        for (int i = 0; i < args.length; i++) s = s.replace("{" + i + "}", String.valueOf(args[i]));
        return s;
    }

    public static Component comp(String key, Object... args) {
        return Component.literal(text(key, args));
    }

    public static void send(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(comp(key, args));
    }

    public static void send(CommandSourceStack s, String key, Object... args) {
        s.sendSystemMessage(comp(key, args));
    }

    /** Nom affiché d'un joueur (surnom compris). */
    public static String name(ServerPlayer p) {
        return p.getDisplayName().getString();
    }

    public static void broadcast(MinecraftServer server, String key, Object... args) {
        broadcastRaw(server, text(key, args));
    }

    public static void broadcastRaw(MinecraftServer server, String text) {
        Component c = Component.literal(text);
        server.sendSystemMessage(c);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.sendSystemMessage(c);
    }

    /** Message de modération : auteur de la commande + console + joueurs ayant essentials.notify. */
    public static void notifyStaff(CommandSourceStack source, String key, Object... args) {
        MinecraftServer server = source.getServer();
        Component c = Component.literal(text("staff_prefixe") + text(key, args));
        server.sendSystemMessage(c);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p == source.getEntity() || Perms.has(p, "essentials.notify")) p.sendSystemMessage(c);
        }
    }
}
