package com.example.boathud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public class BoatHudClient implements ClientModInitializer {
    private double lastX, lastZ, speed;
    private Entity lastVehicle;
    private boolean running;
    private long start, elapsed;

    @Override
    public void onInitializeClient() {
        // Klawisz R: start / stop stopera (można zmienić w ustawieniach gry)
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Stoper start/stop", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "Boat HUD"));

        // Wykonuje się 20 razy na sekundę
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) {
                running = !running;
                if (running) start = System.currentTimeMillis();
            }
            if (running) elapsed = System.currentTimeMillis() - start;

            Entity vehicle = client.player == null ? null : client.player.getVehicle();
            if (vehicle == null) {
                speed = 0;
            } else {
                // bloki na tick * 20 = bloki na sekundę
                speed = vehicle == lastVehicle
                        ? Math.hypot(vehicle.getX() - lastX, vehicle.getZ() - lastZ) * 20
                        : 0;
                lastX = vehicle.getX();
                lastZ = vehicle.getZ();
            }
            lastVehicle = vehicle;
        });

        // Rysowanie w lewym górnym rogu
        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            var text = net.minecraft.client.MinecraftClient.getInstance().textRenderer;
            context.drawTextWithShadow(text,
                    String.format(Locale.ROOT, "Prędkość: %.1f bl/s", speed), 5, 5, 0xFFFFFFFF);
            context.drawTextWithShadow(text,
                    String.format(Locale.ROOT, "Czas: %02d:%02d.%03d",
                            elapsed / 60000, elapsed / 1000 % 60, elapsed % 1000), 5, 17, 0xFFFFFF55);
        });
    }
}
