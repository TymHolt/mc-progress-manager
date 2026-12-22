package com.tymholt.progressmanager.mixin;

import com.tymholt.progressmanager.game.ServerPlayerListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * This is a collection of {@code Mixins} for the class {@link ServerPlayer}.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    @Inject(method = "teleport", at = @At("HEAD"), cancellable = true)
    private void mcpm$beforeTeleport(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> result) {
        final ServerPlayer player = (ServerPlayer) (Object) this;
        final ResourceKey<Level> level = transition.newLevel().dimension();
        if (!ServerPlayerListener.onPlayerTeleport(player, level))
            result.setReturnValue(null); // <- Returns mixin
    }

    @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("HEAD"), cancellable = true)
    private void mcpm$beforeRespawn(boolean useSpawnBlock, TeleportTransition.PostTeleportTransition postTeleport,
                                    CallbackInfoReturnable<TeleportTransition> result) {
        final ServerPlayer player = (ServerPlayer) (Object) this;
        final ServerPlayer.RespawnConfig config = player.getRespawnConfig();

        if (!ServerPlayerListener.onPlayerRespawn(player, config) && config != null) // Only prevent custom respawns
            result.setReturnValue(TeleportTransition.missingRespawnBlock(player, postTeleport)); // <-- Returns mixin
    }
}
