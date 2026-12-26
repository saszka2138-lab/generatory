package pl.generatory.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.generatory.Zapis;

/** No fire: nie rysuje plomieni na ekranie. */
@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
    private static void generatory$ogien(MinecraftClient client, MatrixStack matrices, CallbackInfo ci) {
        if (Zapis.WYGLAD.bezOgnia) ci.cancel();
    }
}
