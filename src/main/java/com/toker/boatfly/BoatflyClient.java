// java, BoatflyClient.java, fabric client mod, target: minecraft 1.21.11
package com.toker.boatfly;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class BoatflyClient implements ClientModInitializer {

    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("boatfly", "main"));

    public static KeyBinding toggle_key;

    // read by the anti-pullback mixin — true while the ridden boat is under our control
    public static volatile boolean flying = false;

    // the boat we toggled on, kept so we can force-remount if anything dismounts us
    // (sneak-to-dismount firing on whatever key you've bound it to, or a server-side kick)
    private static BoatEntity active_boat;

    public static BoatEntity getActiveBoat() {
        return active_boat;
    }

    @Override
    public void onInitializeClient() {
        toggle_key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.boatfly.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(BoatflyClient::on_tick);
    }

    private static void on_tick(MinecraftClient client) {
        if (client.player == null) return;

        while (toggle_key.wasPressed()) {
            if (!flying && client.player.getVehicle() instanceof BoatEntity boat) {
                flying = true;
                active_boat = boat;
                client.player.sendMessage(Text.literal("[boatfly] ON"), true);
            } else if (flying) {
                flying = false;
                active_boat = null;
                client.player.sendMessage(Text.literal("[boatfly] OFF"), true);
            } else {
                client.player.sendMessage(Text.literal("[boatfly] get in a boat first"), true);
            }
        }

        if (!flying || active_boat == null) return;

        if (!active_boat.isAlive() || active_boat.getEntityWorld() != client.player.getEntityWorld()) {
            // the boat itself is gone (broken, unloaded) — nothing left to fly
            flying = false;
            active_boat = null;
            client.player.sendMessage(Text.literal("[boatfly] boat gone, OFF"), true);
            return;
        }

        // force-remount every tick we're not on it — covers vanilla sneak-to-dismount firing on
        // whatever key that player has bound, and any server-side forced dismount. this is the
        // actual anti-pullback for the vehicle relationship itself, separate from the packet-level
        // position/velocity/passenger cancels in the mixin.
        if (client.player.getVehicle() != active_boat) {
            client.player.startRiding(active_boat);
        }

        FlyHandler.apply(client, active_boat);
    }
}
