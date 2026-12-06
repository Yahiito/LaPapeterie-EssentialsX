package fr.lapapeterie.essentials;

import com.mojang.logging.LogUtils;
import fr.lapapeterie.essentials.config.EssConfig;
import fr.lapapeterie.essentials.command.FabricCommands;
import fr.lapapeterie.essentials.fabric.FabricEvents;
import fr.lapapeterie.essentials.perm.Perms;
import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;
import fuzs.forgeconfigapiport.api.config.v2.ModConfigEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Point d'entrée Fabric : même rôle que la classe du même nom côté Forge. */
public class LaPapeterieEssentials implements ModInitializer {
    public static final String MODID = "lapapeterie_essentials";
    public static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        try {
            Files.createDirectories(configDir());
        } catch (IOException e) {
            LOGGER.error("Impossible de créer le dossier de configuration", e);
        }
        ForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.COMMON, EssConfig.SPEC, MODID + "/config.toml");
        // config.toml modifié pendant que le serveur tourne : on renvoie les commandes autorisées aux joueurs.
        ModConfigEvents.reloading(MODID).register(config -> {
            if (config.getSpec() != EssConfig.SPEC) return;
            var server = FabricEvents.server();
            if (server != null) server.execute(() -> Perms.refreshAll(server));
        });
        FabricEvents.register();
        FabricCommands.register();
    }

    /** config/lapapeterie_essentials/ */
    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir().resolve(MODID);
    }
}
