package pl.generatory;

import net.minecraft.client.render.VertexConsumer;

/** Przemalowuje wierzcholki przedmiotu: kolor, matowosc i przezroczystosc. */
public class Przedmioty implements VertexConsumer {
    /** Pochlania polysk zaklecia przy matowych przedmiotach. */
    public static final VertexConsumer NIC = new VertexConsumer() {
        @Override public VertexConsumer vertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer texture(float u, float v) { return this; }
        @Override public VertexConsumer overlay(int u, int v) { return this; }
        @Override public VertexConsumer light(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
    };

    private final VertexConsumer cel;

    public Przedmioty(VertexConsumer cel) {
        this.cel = cel;
    }

    @Override
    public VertexConsumer vertex(float x, float y, float z) {
        cel.vertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        Zapis.Wyglad w = Zapis.WYGLAD;
        r = r * (w.kolorPrzedmiotow >> 16 & 255) / 255;
        g = g * (w.kolorPrzedmiotow >> 8 & 255) / 255;
        b = b * (w.kolorPrzedmiotow & 255) / 255;
        if (w.matowePrzedmioty) {
            // przygaszone, mniej nasycone kolory
            int szary = (r + g + b) / 3;
            r = (r + szary) * 2 / 5;
            g = (g + szary) * 2 / 5;
            b = (b + szary) * 2 / 5;
        }
        cel.color(r, g, b, a * Math.max(10, Math.min(100, w.kryciePrzedmiotow)) / 100);
        return this;
    }

    @Override
    public VertexConsumer texture(float u, float v) {
        cel.texture(u, v);
        return this;
    }

    @Override
    public VertexConsumer overlay(int u, int v) {
        cel.overlay(u, v);
        return this;
    }

    @Override
    public VertexConsumer light(int u, int v) {
        cel.light(u, v);
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        cel.normal(x, y, z);
        return this;
    }
}
