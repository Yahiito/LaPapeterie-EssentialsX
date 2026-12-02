package fr.lapapeterie.essentials.data;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** Une position enregistrée (dimension + coordonnées + orientation). */
public class Loc {
    public String monde;
    public double x, y, z;
    public float yaw, pitch;

    public Loc() {}

    public Loc(String monde, double x, double y, double z, float yaw, float pitch) {
        this.monde = monde;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static Loc of(ServerPlayer p) {
        return new Loc(p.level().dimension().location().toString(), p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
    }

    public ServerLevel level(MinecraftServer server) {
        ResourceLocation id = monde == null ? null : ResourceLocation.tryParse(monde);
        if (id == null) return null;
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
        return server.getLevel(key);
    }

    /** Téléporte directement (sans délai ni /back). */
    public boolean teleport(ServerPlayer p) {
        ServerLevel level = level(p.server);
        if (level == null) return false;
        p.stopRiding();
        p.teleportTo(level, x, y, z, yaw, pitch);
        p.fallDistance = 0;
        return true;
    }

    public double distanceSqr(ServerPlayer p) {
        if (!p.level().dimension().location().toString().equals(monde)) return Double.MAX_VALUE;
        return p.distanceToSqr(x, y, z);
    }

    public String describe() {
        return String.format(Locale.ROOT, "%s %.0f %.0f %.0f", monde, x, y, z);
    }
}
