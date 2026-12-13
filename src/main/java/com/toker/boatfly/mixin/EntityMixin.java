// java, EntityMixin.java, fabric mixin, target: minecraft 1.21.11 client
package com.toker.boatfly.mixin;

import com.toker.boatfly.BoatflyClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {

    // defeats: any call to stopRiding() on the client player while flying — sneak-to-dismount on
    // whatever key it's bound to, vanilla's own dismount checks, anything local. this is the root
    // fix; the force-remount-next-tick in BoatflyClient is the fallback for whatever still manages
    // to detach the passenger link without going through this method (e.g. the server clearing it
    // via a passenger-set packet directly, already handled separately in the other mixin).
    @Inject(method = "stopRiding", at = @At("HEAD"), cancellable = true)
    private void boatfly$cancel_dismount(CallbackInfo ci) {
        if (!BoatflyClient.flying) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && (Object) this == client.player) {
            ci.cancel();
        }
    }
}
