package pl.generatory;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.screen.DeathScreen;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import pl.generatory.mixin.OverlayTextureAccessor;
import net.minecraft.util.ActionResult;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Fullbright, AutoSprint, Zoom i HUD. */
public class Dodatki {
    public static KeyBinding zoom;
    private static boolean biegl = false;
    private static boolean naZiemi = true;
    private static boolean klikal = false;
    private static int ustawiony = 0xB20000FF; // ABGR, tak rysuje gra
    private static final java.util.ArrayDeque<Long> KLIKI = new java.util.ArrayDeque<>();

    public static void start() {
        zoom = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "KVXCvis"));
        ClientTickEvents.END_CLIENT_TICK.register(Dodatki::tik);
        AttackEntityCallback.EVENT.register((gracz, swiat, reka, cel, wynik) -> {
            if (swiat.isClient && Zapis.WYGLAD.dzwiek) {
                gracz.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.4f, 1.6f);
            }
            return ActionResult.PASS;
        });
        HudRenderCallback.EVENT.register((context, licznik) -> hud(context));
    }

    private static void tik(MinecraftClient client) {
        if (client.player == null) return;
        Zapis.Wyglad w = Zapis.WYGLAD;
        // wlaczony: wybrany, mocniejszy kolor (mniejsza alfa); wylaczony: jak w grze
        int k = w.hitColor ? w.kolorTrafienia : 0xFF0000;
        int abgr = (w.hitColor ? 0x70000000 : 0xB2000000) | (k & 255) << 16 | (k & 0xFF00) | (k >> 16 & 255);
        if (abgr != ustawiony) pomaluj(client, abgr);

        // efekt tylko po stronie klienta; nieskonczony = nasz, prawdziwych mikstur nie ruszamy
        StatusEffectInstance efekt = client.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (w.fullbright && efekt == null) {
            client.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,
                    StatusEffectInstance.INFINITE, 0, false, false, false));
        } else if (!w.fullbright && efekt != null && efekt.isInfinite()) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }

        if (w.respawn && client.currentScreen instanceof DeathScreen) {
            client.player.requestRespawn();
            client.setScreen(null);
        }
        var p = client.player;
        if (w.skok && naZiemi && !p.isOnGround() && p.getVelocity().y > 0) {
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                client.world.addParticle(ParticleTypes.END_ROD, p.getX() + Math.cos(a), p.getY() + 0.1,
                        p.getZ() + Math.sin(a), 0, 0, 0);
            }
        }
        naZiemi = p.isOnGround();
        if (w.slad && p.getVelocity().horizontalLengthSquared() > 0.005) {
            client.world.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
        }

        boolean biegnij = w.autoSprint && client.currentScreen == null && client.options.forwardKey.isPressed();
        if (biegnij) client.options.sprintKey.setPressed(true);
        else if (biegl) client.options.sprintKey.setPressed(false);
        biegl = biegnij;
    }

    /** Gorna polowa tekstury nakladki to kolor trafienia. */
    private static void pomaluj(MinecraftClient client, int abgr) {
        NativeImageBackedTexture tekstura =
                ((OverlayTextureAccessor) client.gameRenderer.getOverlayTexture()).generatory$tekstura();
        NativeImage obraz = tekstura.getImage();
        if (obraz == null) return;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) obraz.setColor(x, y, abgr);
        }
        tekstura.upload();
        ustawiony = abgr;
    }

    private static void klawisz(DrawContext c, String napis, int x, int y, int szer, boolean wcisniety) {
        c.fill(x, y, x + szer, y + 18, wcisniety ? 0xC06070F0 : 0x90000000);
        c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, napis,
                x + szer / 2, y + 5, 0xFFFFFF);
    }

    private static void hud(DrawContext c) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        Zapis.Wyglad w = Zapis.WYGLAD;
        int szer = c.getScaledWindowWidth();
        int wys = c.getScaledWindowHeight();
        if (w.niskieHp && client.player.getHealth() <= 6) {
            c.fill(0, 0, szer, 6, 0x80FF0000);
            c.fill(0, wys - 6, szer, wys, 0x80FF0000);
            c.fill(0, 6, 6, wys - 6, 0x80FF0000);
            c.fill(szer - 6, 6, szer, wys - 6, 0x80FF0000);
        }
        if (w.celownik && client.options.getPerspective().isFirstPerson() && client.currentScreen == null) {
            int x = szer / 2, y = wys / 2, k = 0xFF000000 | w.kolor & 0xFFFFFF;
            c.fill(x - 6, y, x - 2, y + 1, k);
            c.fill(x + 3, y, x + 7, y + 1, k);
            c.fill(x, y - 6, x + 1, y - 2, k);
            c.fill(x, y + 3, x + 1, y + 7, k);
        }
        if (w.klawiszeHud) {
            klawisz(c, "W", szer - 42, 4, 18, client.options.forwardKey.isPressed());
            klawisz(c, "A", szer - 62, 24, 18, client.options.leftKey.isPressed());
            klawisz(c, "S", szer - 42, 24, 18, client.options.backKey.isPressed());
            klawisz(c, "D", szer - 22, 24, 18, client.options.rightKey.isPressed());
            long teraz = System.currentTimeMillis();
            boolean klika = client.options.attackKey.isPressed();
            if (klika && !klikal) KLIKI.add(teraz);
            klikal = klika;
            while (!KLIKI.isEmpty() && teraz - KLIKI.peek() > 1000) KLIKI.poll();
            klawisz(c, KLIKI.size() + " CPS", szer - 62, 44, 58, klika);
        }
        if (w.alertZbroi) {
            for (ItemStack rzecz : client.player.getArmorItems()) {
                if (!rzecz.isEmpty() && rzecz.isDamageable()
                        && (rzecz.getMaxDamage() - rzecz.getDamage()) * 10 < rzecz.getMaxDamage()) {
                    c.drawCenteredTextWithShadow(client.textRenderer, "Zbroja zaraz pęknie!",
                            szer / 2, wys / 4, 0xFF5555);
                    break;
                }
            }
        }
        if (!w.hud) return;
        c.drawTextWithShadow(client.textRenderer, "FPS: " + client.getCurrentFps(), 4, 4, 0xFFFFFF);
        c.drawTextWithShadow(client.textRenderer, "XYZ: " + client.player.getBlockX() + " "
                + client.player.getBlockY() + " " + client.player.getBlockZ(), 4, 15, 0xFFFFFF);
        int y = 28;
        for (ItemStack rzecz : client.player.getArmorItems()) {
            if (rzecz.isEmpty() || !rzecz.isDamageable()) continue;
            int zostalo = rzecz.getMaxDamage() - rzecz.getDamage();
            c.drawItem(rzecz, 4, y);
            // ponizej 10% wytrzymalosci na czerwono
            c.drawTextWithShadow(client.textRenderer, String.valueOf(zostalo), 24, y + 4,
                    zostalo * 10 < rzecz.getMaxDamage() ? 0xFF5555 : 0xFFFFFF);
            y += 17;
        }
    }
}
