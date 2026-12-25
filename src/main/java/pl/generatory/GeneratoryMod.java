package pl.generatory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;

public class GeneratoryMod implements ClientModInitializer {
    private static final Set<BlockPos> PODSWIETLONE = new HashSet<>();
    private int licznik = 0;

    @Override
    public void onInitializeClient() {
        Zapis.wczytaj();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
            for (String nazwa : new String[]{"generator", "generatory"}) {
                dispatcher.register(ClientCommandManager.literal(nazwa).executes(ctx -> {
                    MinecraftClient client = ctx.getSource().getClient();
                    // otwieramy po zamknieciu czatu
                    client.send(() -> client.setScreen(new GeneratorScreen()));
                    return 1;
                }));
            }
        });

        // co pol sekundy sprawdzamy, gdzie sa bloki
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (++licznik >= 10) {
                licznik = 0;
                skanuj(client);
            }
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(this::rysuj);
    }

    private void skanuj(MinecraftClient client) {
        PODSWIETLONE.clear();
        if (client.world == null) return;
        String wymiar = client.world.getRegistryKey().getValue().toString();

        for (Generator g : Zapis.LISTA) {
            if (!g.gotowy() || !wymiar.equals(g.wymiar) || g.rozmiar() > Generator.MAX_BLOKOW) continue;
            BlockPos a = new BlockPos(g.rog1[0], g.rog1[1], g.rog1[2]);
            BlockPos b = new BlockPos(g.rog2[0], g.rog2[1], g.rog2[2]);
            for (BlockPos pos : BlockPos.iterate(a, b)) {
                // niezaladowane chunki zwracaja powietrze
                if (!client.world.getBlockState(pos).isAir()) {
                    PODSWIETLONE.add(pos.toImmutable());
                }
            }
        }
    }

    private void rysuj(WorldRenderContext context) {
        if (PODSWIETLONE.isEmpty()) return;

        MatrixStack matrices = context.matrixStack();
        Vec3d kamera = context.camera().getPos();
        BufferBuilder linie = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.LINES, VertexFormats.LINES);

        matrices.push();
        matrices.translate(-kamera.x, -kamera.y, -kamera.z);
        for (BlockPos pos : PODSWIETLONE) {
            WorldRenderer.drawBox(matrices, linie, new Box(pos).expand(0.003),
                    0.0f, 1.0f, 0.0f, 1.0f);
        }
        matrices.pop();

        // bez testu glebokosci ramki widac przez sciany
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getRenderTypeLinesProgram);
        RenderSystem.lineWidth(2.0f);
        BufferRenderer.drawWithGlobalProgram(linie.end());
        RenderSystem.lineWidth(1.0f);
        RenderSystem.enableDepthTest();
    }
}
