package net.minecraftforge.fml;

import net.fabricmc.loader.api.FabricLoader;

import java.util.Optional;

/**
 * Équivalent Fabric du seul appel à ModList fait par le code commun (RoleCommands : version du mod).
 * shortcut: ne couvre que getModContainerById(..).getModInfo().getVersion(), à étendre si le code commun en utilise plus.
 */
public final class ModList {
    private static final ModList INSTANCE = new ModList();

    public static ModList get() {
        return INSTANCE;
    }

    public Optional<Container> getModContainerById(String id) {
        return FabricLoader.getInstance().getModContainer(id).map(c -> new Container(c.getMetadata().getVersion().getFriendlyString()));
    }

    public record Container(String version) {
        public Container getModInfo() {
            return this;
        }

        public String getVersion() {
            return version;
        }
    }
}
