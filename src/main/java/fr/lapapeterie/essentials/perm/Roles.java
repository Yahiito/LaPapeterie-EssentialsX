package fr.lapapeterie.essentials.perm;

import com.google.gson.reflect.TypeToken;
import fr.lapapeterie.essentials.LaPapeterieEssentials;
import fr.lapapeterie.essentials.data.Json;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rôles et permissions.
 * <ul>
 *   <li>Définition des rôles : config/lapapeterie_essentials/roles.json (commun à tous les mondes).</li>
 *   <li>Rôles attribués aux joueurs : &lt;monde&gt;/lapapeterie_essentials/roles_joueurs.json.</li>
 * </ul>
 * Le rôle « default » s'applique à tout le monde ; il est vide par défaut.
 * Syntaxe des permissions : « essentials.home », jokers « essentials.* » / « * », négation « -essentials.fly ».
 */
public final class Roles {
    public static final String DEFAULT = "default";

    public static final class Role {
        public int priorite = 0;
        public String prefixe = "";
        public String suffixe = "";
        public List<String> heritage = new ArrayList<>();
        public List<String> permissions = new ArrayList<>();
    }

    private static final class RolesFile {
        List<String> _aide = new ArrayList<>();
        Map<String, Role> roles = new LinkedHashMap<>();
    }

    public static final class Assignment {
        public String nom = "";
        public List<String> roles = new ArrayList<>();
    }

    private static Map<String, Role> roles = new LinkedHashMap<>();
    private static Map<String, Assignment> assignments = new HashMap<>();
    private static Path assignmentsFile;
    private static final Map<UUID, Set<String>> CACHE = new ConcurrentHashMap<>();

    private Roles() {}

    // ------------------------------------------------------------------ chargement

    private static Path rolesFile() {
        return LaPapeterieEssentials.configDir().resolve("roles.json");
    }

    public static synchronized void loadRoles() {
        Path f = rolesFile();
        RolesFile file = Files.exists(f) ? Json.read(f, RolesFile.class) : null;
        if (file == null || file.roles == null) {
            if (Files.exists(f)) {
                LaPapeterieEssentials.LOGGER.error("roles.json illisible : les rôles par défaut sont utilisés (le fichier n'est pas écrasé).");
                roles = defaults().roles;
                CACHE.clear();
                return;
            }
            file = defaults();
        }
        roles = new LinkedHashMap<>();
        file.roles.forEach((k, v) -> roles.put(k.toLowerCase(Locale.ROOT), sanitize(v)));
        roles.computeIfAbsent(DEFAULT, k -> new Role());
        CACHE.clear();
        saveRoles();
    }

    private static Role sanitize(Role r) {
        if (r == null) r = new Role();
        if (r.prefixe == null) r.prefixe = "";
        if (r.suffixe == null) r.suffixe = "";
        if (r.heritage == null) r.heritage = new ArrayList<>();
        if (r.permissions == null) r.permissions = new ArrayList<>();
        return r;
    }

    public static synchronized void saveRoles() {
        RolesFile file = new RolesFile();
        file._aide = help();
        file.roles = roles;
        Json.write(rolesFile(), file);
    }

    public static synchronized void loadAssignments(Path worldDir) {
        assignmentsFile = worldDir.resolve("roles_joueurs.json");
        Map<String, Assignment> m = Files.exists(assignmentsFile)
                ? Json.read(assignmentsFile, new TypeToken<Map<String, Assignment>>() {}.getType())
                : null;
        assignments = m != null ? new HashMap<>(m) : new HashMap<>();
        CACHE.clear();
    }

    public static synchronized void saveAssignments() {
        if (assignmentsFile != null) Json.write(assignmentsFile, new TreeMap<>(assignments));
    }

    // ------------------------------------------------------------------ rôles

    public static synchronized Map<String, Role> all() {
        return Collections.unmodifiableMap(roles);
    }

    public static synchronized Role get(String name) {
        return roles.get(name.toLowerCase(Locale.ROOT));
    }

    public static synchronized boolean create(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        if (roles.containsKey(key)) return false;
        roles.put(key, new Role());
        changed();
        return true;
    }

    public static synchronized boolean delete(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        if (key.equals(DEFAULT) || roles.remove(key) == null) return false;
        roles.values().forEach(r -> r.heritage.removeIf(p -> p.equalsIgnoreCase(key)));
        assignments.values().forEach(a -> a.roles.removeIf(p -> p.equalsIgnoreCase(key)));
        saveAssignments();
        changed();
        return true;
    }

    /** À appeler après toute modification d'un rôle. */
    public static synchronized void changed() {
        CACHE.clear();
        saveRoles();
    }

    // ------------------------------------------------------------------ joueurs

    public static synchronized List<String> rolesOf(UUID id) {
        Assignment a = assignments.get(id.toString());
        return a == null ? List.of() : List.copyOf(a.roles);
    }

    public static synchronized boolean give(UUID id, String name, String role) {
        Assignment a = assignments.computeIfAbsent(id.toString(), k -> new Assignment());
        a.nom = name;
        String key = role.toLowerCase(Locale.ROOT);
        if (a.roles.contains(key)) return false;
        a.roles.add(key);
        CACHE.remove(id);
        saveAssignments();
        return true;
    }

    public static synchronized boolean take(UUID id, String role) {
        Assignment a = assignments.get(id.toString());
        if (a == null || !a.roles.remove(role.toLowerCase(Locale.ROOT))) return false;
        if (a.roles.isEmpty()) assignments.remove(id.toString());
        CACHE.remove(id);
        saveAssignments();
        return true;
    }

    public static synchronized void updateName(UUID id, String name) {
        Assignment a = assignments.get(id.toString());
        if (a != null && !name.equals(a.nom)) {
            a.nom = name;
            saveAssignments();
        }
    }

    /** Rôles effectifs (attribués + « default »), du plus prioritaire au moins prioritaire. */
    public static synchronized List<Role> effectiveRoles(UUID id) {
        List<String> names = new ArrayList<>(rolesOf(id));
        names.add(DEFAULT);
        List<Role> list = new ArrayList<>();
        for (String n : names) {
            Role r = roles.get(n);
            if (r != null && !list.contains(r)) list.add(r);
        }
        list.sort(Comparator.comparingInt((Role r) -> r.priorite).reversed());
        return list;
    }

    public static String prefix(UUID id) {
        for (Role r : effectiveRoles(id)) if (!r.prefixe.isEmpty()) return r.prefixe;
        return "";
    }

    public static String suffix(UUID id) {
        for (Role r : effectiveRoles(id)) if (!r.suffixe.isEmpty()) return r.suffixe;
        return "";
    }

    // ------------------------------------------------------------------ permissions

    public static Set<String> nodes(UUID id) {
        return CACHE.computeIfAbsent(id, Roles::computeNodes);
    }

    private static synchronized Set<String> computeNodes(UUID id) {
        Set<String> out = new LinkedHashSet<>();
        Set<String> visited = new HashSet<>();
        List<String> start = new ArrayList<>(rolesOf(id));
        start.add(DEFAULT);
        for (String r : start) collect(r, out, visited);
        return Collections.unmodifiableSet(out);
    }

    private static void collect(String role, Set<String> out, Set<String> visited) {
        String key = role.toLowerCase(Locale.ROOT);
        if (!visited.add(key)) return;
        Role r = roles.get(key);
        if (r == null) return;
        for (String p : r.permissions) out.add(p.trim().toLowerCase(Locale.ROOT));
        for (String parent : r.heritage) collect(parent, out, visited);
    }

    public static boolean has(UUID id, String node) {
        return check(nodes(id), node.toLowerCase(Locale.ROOT));
    }

    /** Les négations (-noeud) l'emportent toujours sur les autorisations. */
    static boolean check(Set<String> nodes, String node) {
        boolean allowed = false;
        for (String p : nodes) {
            if (p.startsWith("-")) {
                if (matches(p.substring(1), node)) return false;
            } else if (!allowed && matches(p, node)) {
                allowed = true;
            }
        }
        return allowed;
    }

    static boolean matches(String pattern, String node) {
        if (pattern.equals("*") || pattern.equals(node)) return true;
        if (pattern.endsWith(".*")) {
            String base = pattern.substring(0, pattern.length() - 2);
            return node.equals(base) || node.startsWith(base + ".");
        }
        return false;
    }

    /** Plus grande valeur numérique pour un préfixe (ex. essentials.sethome.max. → 5), ou -1. */
    public static int maxNumeric(UUID id, String prefix) {
        int best = -1;
        for (String p : nodes(id)) {
            if (p.startsWith(prefix)) {
                try {
                    best = Math.max(best, Integer.parseInt(p.substring(prefix.length())));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ fichier par défaut

    private static List<String> help() {
        return List.of(
                "Rôles de La Papeterie - EssentialsX. Modifiable à la main puis « /essentials reload », ou avec /role.",
                "Le rôle « default » s'applique à TOUS les joueurs : il est vide, donc par défaut aucune commande n'est accessible.",
                "Les autres rôles ne s'appliquent qu'aux joueurs à qui on les donne : /role give <joueur> <role> (ou depuis la console).",
                "En jeu : /role add <role> crée un rôle, /role <role> permission add <commande> (ex. fly, tpa, give) ajoute une permission.",
                "Permissions : essentials.<commande> (ex. essentials.home), essentials.<commande>.others pour viser un autre joueur.",
                "Commandes vanilla : minecraft.command.<nom> (ex. minecraft.command.give).",
                "Jokers : « * » = tout, « essentials.* » = tout le mod. Négation : « -essentials.fly » retire la permission.",
                "heritage : le rôle reçoit aussi les permissions des rôles listés. priorite : le préfixe du rôle le plus prioritaire est affiché.",
                "Couleurs des préfixes avec & (ex. &c[Admin] ).");
    }

    private static RolesFile defaults() {
        RolesFile f = new RolesFile();
        f._aide = help();

        Role def = new Role();
        f.roles.put(DEFAULT, def);

        Role joueur = new Role();
        joueur.priorite = 10;
        joueur.prefixe = "&7";
        joueur.permissions = new ArrayList<>(List.of(
                "essentials.home", "essentials.sethome", "essentials.delhome", "essentials.sethome.max.3",
                "essentials.spawn", "essentials.warp", "essentials.back",
                "essentials.tpa", "essentials.tpahere", "essentials.tpaccept", "essentials.tpdeny",
                "essentials.tpacancel", "essentials.tptoggle",
                "essentials.msg", "essentials.r", "essentials.mail", "essentials.ignore", "essentials.afk",
                "essentials.motd", "essentials.rules", "essentials.helpop", "essentials.list", "essentials.seen",
                "essentials.suicide", "essentials.realname",
                "minecraft.command.help", "minecraft.command.me", "minecraft.command.trigger",
                "minecraft.command.teammsg"));
        f.roles.put("joueur", joueur);

        Role vip = new Role();
        vip.priorite = 20;
        vip.prefixe = "&6[VIP] ";
        vip.heritage = new ArrayList<>(List.of("joueur"));
        vip.permissions = new ArrayList<>(List.of(
                "essentials.sethome.max.10", "essentials.hat", "essentials.workbench", "essentials.enderchest",
                "essentials.nick", "essentials.chat.color", "essentials.rtp", "essentials.top"));
        f.roles.put("vip", vip);

        Role modo = new Role();
        modo.priorite = 50;
        modo.prefixe = "&2[Modo] ";
        modo.heritage = new ArrayList<>(List.of("vip"));
        modo.permissions = new ArrayList<>(List.of(
                "essentials.kick", "essentials.mute", "essentials.unmute", "essentials.tempban", "essentials.ban",
                "essentials.unban", "essentials.jail", "essentials.unjail", "essentials.jails", "essentials.freeze",
                "essentials.socialspy", "essentials.vanish", "essentials.vanish.see", "essentials.invsee",
                "essentials.tp", "essentials.tphere", "essentials.helpop.receive", "essentials.near",
                "essentials.seen.ip", "essentials.back.ondeath", "essentials.teleport.cooldown.bypass",
                "essentials.teleport.timer.bypass", "essentials.kick.exempt", "essentials.mute.exempt",
                "essentials.ban.exempt", "essentials.afk.kickexempt", "essentials.notify"));
        f.roles.put("moderateur", modo);

        Role admin = new Role();
        admin.priorite = 100;
        admin.prefixe = "&c[Admin] ";
        admin.permissions = new ArrayList<>(List.of("*"));
        f.roles.put("admin", admin);
        return f;
    }
}
