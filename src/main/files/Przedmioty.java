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

    /** Wierzcholki ostatniego przedmiotu: x, y, z, u, v, nx, ny, nz. */
    public static final java.util.List<float[]> POSWIATA = new java.util.ArrayList<>();

    private final float[] punkt = new float[8];
    private final VertexConsumer cel;

    public Przedmioty(VertexConsumer cel) {
        this.cel = cel;
    }

    /** Dorysowuje kolorowe, swiecace warstwy: na przedmiocie i lekko wieksza dookola. */
    public static void swiec(VertexConsumer cel) {
        if (POSWIATA.isEmpty()) return;
        Zapis.Wyglad w = Zapis.WYGLAD;
        float sx = 0, sy = 0, sz = 0;
        for (float[] p : POSWIATA) {
            sx += p[0];
            sy += p[1];
            sz += p[2];
        }
        int n = POSWIATA.size();
        float moc = Math.max(1, Math.min(3, w.mocSwiecenia)) / 3f * w.kryciePrzedmiotow / 100f;
        warstwa(cel, sx / n, sy / n, sz / n, 1f, 0.9f * moc);
        warstwa(cel, sx / n, sy / n, sz / n, 1.08f, 0.5f * moc);
        warstwa(cel, sx / n, sy / n, sz / n, 1.16f, 0.25f * moc);
    }

    private static void warstwa(VertexConsumer cel, float sx, float sy, float sz, float skala, float moc) {
        int k = Zapis.WYGLAD.kolorPrzedmiotow;
        int r = (int) ((k >> 16 & 255) * moc), g = (int) ((k >> 8 & 255) * moc), b = (int) ((k & 255) * moc);
        for (float[] p : POSWIATA) {
            cel.vertex(sx + (p[0] - sx) * skala, sy + (p[1] - sy) * skala, sz + (p[2] - sz) * skala)
                    .color(r, g, b, 255)
                    .texture(p[3], p[4])
                    .overlay(0, 10)
                    .light(240, 240)
                    .normal(p[5], p[6], p[7]);
        }
    }

    @Override
    public VertexConsumer vertex(float x, float y, float z) {
        punkt[0] = x;
        punkt[1] = y;
        punkt[2] = z;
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
        punkt[3] = u;
        punkt[4] = v;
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
        punkt[5] = x;
        punkt[6] = y;
        punkt[7] = z;
        POSWIATA.add(punkt.clone());
        cel.normal(x, y, z);
        return this;
    }
}
