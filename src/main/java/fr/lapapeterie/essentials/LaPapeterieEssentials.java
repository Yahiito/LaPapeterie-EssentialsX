package fr.lapapeterie.essentials;

import com.mojang.logging.LogUtils;
import fr.lapapeterie.essentials.command.CommandRegistry;
import fr.lapapeterie.essentials.config.EssConfig;
import fr.lapapeterie.essentials.event.ServerEvents;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * La Papeterie - EssentialsX : les commandes essentielles d'EssentialsX pour Forge 1.20.1,
 * protégées par un système de rôles. Mod 100 % serveur.
 */
@Mod(LaPapeterieEssentials.MODID)
public class LaPapeterieEssentials {
    public static final String MODID = "lapapeterie_essentials";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LaPapeterieEssentials() {
        try {
            Files.createDirectories(configDir());
        } catch (IOException e) {
            LOGGER.error("Impossible de créer le dossier de configuration", e);
        }
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, EssConfig.SPEC, MODID + "/config.toml");
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
        MinecraftForge.EVENT_BUS.register(new CommandRegistry());
    }

    /** config/lapapeterie_essentials/ */
    public static Path configDir() {
        return FMLPaths.CONFIGDIR.get().resolve(MODID);
    }
}
