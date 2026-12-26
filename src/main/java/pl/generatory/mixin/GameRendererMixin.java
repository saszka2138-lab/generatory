package pl.generatory.mixin;

import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.generatory.Zapis;

/** Aspect ratio: mniej niz 1 = szerszy obraz gry, wiecej niz 1 = wezszy. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
    private void generatory$proporcje(double fov, CallbackInfoReturnable<Matrix4f> cir) {
        float p = Math.max(0.5f, Math.min(5f, Zapis.WYGLAD.proporcje));
        if (!Zapis.WYGLAD.aspect || p == 1f) return;
        Matrix4f m = cir.getReturnValue();
        m.m00(m.m00() / p);
    }
}
