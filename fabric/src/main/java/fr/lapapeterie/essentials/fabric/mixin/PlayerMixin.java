package fr.lapapeterie.essentials.fabric.mixin;

import fr.lapapeterie.essentials.fabric.FabricEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Surnom dans le nom affiché (PlayerEvent.NameFormat côté Forge). */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @ModifyArg(method = "getDisplayName", index = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/scores/PlayerTeam;formatNameForTeam(Lnet/minecraft/world/scores/Team;Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/chat/MutableComponent;"))
    private Component essentials$nick(Component name) {
        if ((Object) this instanceof ServerPlayer p) {
            Component nick = FabricEvents.nick(p);
            if (nick != null) return nick;
        }
        return name;
    }
}
