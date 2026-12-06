package fr.lapapeterie.essentials.fabric.mixin;

import fr.lapapeterie.essentials.fabric.EssPlayer;
import fr.lapapeterie.essentials.fabric.FabricEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.EnumSet;
import java.util.List;

/** Nom de la liste Tab (PlayerEvent.TabListNameFormat côté Forge) et refreshTabListName(). */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin implements EssPlayer {
    @Inject(method = "getTabListDisplayName", at = @At("RETURN"), cancellable = true)
    private void essentials$tabName(CallbackInfoReturnable<Component> cir) {
        Component name = FabricEvents.tabName((ServerPlayer) (Object) this);
        if (name != null) cir.setReturnValue(name);
    }

    @Override
    public void refreshTabListName() {
        ServerPlayer self = (ServerPlayer) (Object) this;
        self.server.getPlayerList().broadcastAll(new ClientboundPlayerInfoUpdatePacket(
                EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME), List.of(self)));
    }
}
