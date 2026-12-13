// java, ClientPlayNetworkHandlerMixin.java, fabric mixin, target: minecraft 1.21.11 client
package com.toker.boatfly.mixin;

import com.toker.boatfly.BoatflyClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityPositionSyncS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.VehicleMoveS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {

    // defeats: server-authoritative vehicle position correction (the actual "pullback" packet).
    // catches: nothing client-side — a server-side speed/consistency check over several ticks still sees
    // the desync and can act on it independently of this packet (kick/flag), that's a server-side detection
    // problem this mixin can't touch.
    @Inject(method = "onVehicleMove", at = @At("HEAD"), cancellable = true)
    private void boatfly$cancel_vehicle_move(VehicleMoveS2CPacket packet, CallbackInfo ci) {
        if (BoatflyClient.flying) {
            ci.cancel();
        }
    }

    // defeats: per-entity position resync for the ridden boat specifically (leaves every other
    // entity's sync untouched so the rest of the world doesn't desync).
    // packet.id() is a record accessor from the 1.21.2 entity-sync rewrite — if this mixin fails to
    // apply on launch, javap the compiled packet class in the mapped jar and fix the accessor name here.
    @Inject(method = "onEntityPositionSync", at = @At("HEAD"), cancellable = true)
    private void boatfly$cancel_position_sync(EntityPositionSyncS2CPacket packet, CallbackInfo ci) {
        Entity vehicle = ridden_boat();
        if (BoatflyClient.flying && vehicle != null && packet.id() == vehicle.getId()) {
            ci.cancel();
        }
    }

    // defeats: velocity-correction packets aimed at the ridden boat.
    @Inject(method = "onEntityVelocityUpdate", at = @At("HEAD"), cancellable = true)
    private void boatfly$cancel_velocity_update(EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
        Entity vehicle = ridden_boat();
        if (BoatflyClient.flying && vehicle != null && packet.getEntityId() == vehicle.getId()) {
            ci.cancel();
        }
    }

    // defeats: the server unmounting the rider from the boat server-side when its vehicle-position
    // validation decides the reported position is implausible — that's the forced-dismount you're
    // seeing, separate from the position/velocity pullback above. cancelling this keeps the client
    // showing you as still mounted regardless of what the server decided.
    @Inject(method = "onEntityPassengersSet", at = @At("HEAD"), cancellable = true)
    private void boatfly$cancel_dismount(EntityPassengersSetS2CPacket packet, CallbackInfo ci) {
        Entity vehicle = ridden_boat();
        if (BoatflyClient.flying && vehicle != null && packet.getEntityId() == vehicle.getId()) {
            ci.cancel();
        }
    }

    private static Entity ridden_boat() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null ? client.player.getVehicle() : null;
    }
}
