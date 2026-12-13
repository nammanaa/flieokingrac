// java, BoatEntityMixin.java, fabric mixin, target: minecraft 1.21.11 client
package com.toker.boatfly.mixin;

import com.toker.boatfly.BoatflyClient;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// tick() lives in AbstractBoatEntity, not BoatEntity itself (BoatEntity -> AbstractBoatEntity ->
// VehicleEntity -> Entity as of the 1.21.9+ vehicle class split) — mixin has to target where the
// bytecode actually is, not the leaf class, or the injector finds nothing to attach to.
@Mixin(AbstractBoatEntity.class)
public abstract class BoatEntityMixin {

    // defeats: water buoyancy fighting the forced descend (ctrl), and the paddle-left/paddle-right
    // turn animation + steering that reads the same A/D keys we use for strafe — that's the
    // "still steers like a normal boat" feel. cancelling the vanilla tick means nothing but
    // FlyHandler ever touches this entity's position while active: no buoyancy push, no gravity,
    // no turn. passenger-on-top positioning still works — that's driven from the rider's own tick,
    // not from this method.
    // catches: nothing — this is a pure client no-op for the entity, there's no detection vector
    // on this specific override, but the boat's visual interpolation fields (prevX/prevY/prevZ,
    // age) stop advancing too, so a very attentive eye might notice slightly stiffer motion.
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void boatfly$skip_vanilla_tick(CallbackInfo ci) {
        if (BoatflyClient.flying && (Object) this == BoatflyClient.getActiveBoat()) {
            ci.cancel();
        }
    }
}
