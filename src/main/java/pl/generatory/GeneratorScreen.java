package pl.generatory;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

/** Menu: kategorie po lewej, kafelek modulu i wysuwane opcje z prawej. */
public class GeneratorScreen extends Screen {
    private static int wybrany = 0;
    private static boolean zakladkaWyglad = false;
    private static final int[] KOLORY = {
            0x55FF55, 0x55FFFF, 0x5599FF, 0xAA55FF,
            0xFF55CC, 0xFF5555, 0xFFAA00, 0xFFFF55};

    private TextFieldWidget pole1;
    private TextFieldWidget pole2;
    private String info = "";

    private float skala = 1;
    private int lewo;   // lewa krawedz glownego okna
    private int gora;   // gorna krawedz glownego okna
    private int ox;     // wysuwany panel
    private int oy;
    private boolean opcje = false;
    private boolean czekaNaBind = false;
    private long startWysuwania;
    private final List<ClickableWidget> wysuwane = new ArrayList<>();
    private final List<Integer> bazoweX = new ArrayList<>();

    public GeneratorScreen() {
        super(Text.literal("Generatory"));
    }

    @Override
    protected void init() {
        wybrany = Math.max(0, Math.min(wybrany, Zapis.LISTA.size() - 1));
        wysuwane.clear();
        bazoweX.clear();

        int potrzeba = opcje ? 420 : 252;
        skala = Math.min(Zapis.WYGLAD.skala / 100f,
                Math.min(width / (float) potrzeba, height / 224f));
        int vw = (int) (width / skala);
        int vh = (int) (height / skala);
        lewo = (vw - (opcje ? 174 : 0) - 236) / 2;
        gora = (vh - 134) / 2;
        ox = vw - 171;
        oy = (vh - 208) / 2;

        zakladka("Render", 6, false);
        zakladka("Wygląd", 26, true);
        if (zakladkaWyglad) initWyglad();
        if (opcje) initOpcje();
    }

    private void zakladka(String tekst, int y, boolean wyglad) {
        addDrawableChild(new Szklany(lewo + 4, gora + y, 58, 17, Text.literal(tekst), b -> {
            zakladkaWyglad = wyglad;
            czekaNaBind = false;
            opcje = false;
            clearAndInit();
        }, () -> zakladkaWyglad == wyglad));
    }

    private void initWyglad() {
        Zapis.Wyglad w = Zapis.WYGLAD;
        int x = lewo + 76;
        wyborWygladu("Jak generator", x, 32, 150, () -> w.kolor = -1, () -> w.kolor == -1);
        for (int i = 0; i < KOLORY.length; i++) {
            int kolor = KOLORY[i];
            wyborWygladu("", x + i * 19, 50, 17, () -> w.kolor = kolor, () -> w.kolor == kolor);
        }
        int[] skale = {75, 100, 125, 150};
        for (int i = 0; i < skale.length; i++) {
            int procent = skale[i];
            wyborWygladu(procent + "%", x + i * 38, 81, 36, () -> w.skala = procent, () -> w.skala == procent);
        }
        wyborWygladu("Szkło", x, 111, 74, () -> w.matowy = false, () -> !w.matowy);
        wyborWygladu("Matowy", x + 76, 111, 74, () -> w.matowy = true, () -> w.matowy);
    }

    private void wyborWygladu(String tekst, int x, int y, int szer, Runnable akcja, BooleanSupplier wybrane) {
        addDrawableChild(new Szklany(x, gora + y, szer, 15, Text.literal(tekst), b -> {
            akcja.run();
            Zapis.zapiszWyglad();
            clearAndInit();
        }, wybrane));
    }

    private <T extends ClickableWidget> T wysuwany(T widget) {
        wysuwane.add(widget);
        bazoweX.add(widget.getX());
        return addDrawableChild(widget);
    }

    private void initOpcje() {
        przycisk("<", 6, 4, 14, 14, () -> zmien(-1));
        przycisk(">", 92, 4, 14, 14, () -> zmien(1));
        przycisk("+", 124, 4, 16, 14, () -> {
            Zapis.LISTA.add(new Generator());
            wybrany = Zapis.LISTA.size() - 1;
            Zapis.zapisz();
            info = "";
            clearAndInit();
        });
        przycisk("X", 144, 4, 14, 14, () -> {
            if (aktualny() == null) return;
            Zapis.LISTA.remove(wybrany);
            Zapis.zapisz();
            info = "";
            clearAndInit();
        });

        TextFieldWidget nazwa = new TextFieldWidget(textRenderer, ox + 10, oy + 25, 144, 9, Text.literal("Nazwa"));
        nazwa.setDrawsBackground(false);
        nazwa.setMaxLength(14);
        nazwa.setPlaceholder(Text.literal("Nazwa"));
        if (aktualny() != null) nazwa.setText(aktualny().nazwa);
        nazwa.setChangedListener(t -> {
            aktualnyLubNowy().nazwa = t;
            Zapis.zapisz();
        });
        wysuwany(nazwa);

        pole1 = pole(50, aktualny() == null ? null : aktualny().rog1);
        przycisk("Patrzę", 110, 50, 48, 15, () -> zaznacz(1));
        pole2 = pole(80, aktualny() == null ? null : aktualny().rog2);
        przycisk("Patrzę", 110, 80, 48, 15, () -> zaznacz(2));
        przycisk("Zapisz kordy", 6, 99, 152, 15, this::zapiszWpisane);

        opcja(6, 118, g -> g.wlaczony ? "Włączony" : "Wyłączony", g -> g.wlaczony = !g.wlaczony);
        opcja(83, 118, g -> "Ściany: " + (g.przezSciany ? "tak" : "nie"), g -> g.przezSciany = !g.przezSciany);
        opcja(6, 136, g -> "Linia: " + g.grubosc, g -> g.grubosc = g.grubosc % 5 + 1);
        opcja(83, 136, g -> g.calyObszar ? "Cały obszar" : "Bloki", g -> g.calyObszar = !g.calyObszar);

        for (int i = 0; i < KOLORY.length; i++) {
            int kolor = KOLORY[i];
            wysuwany(new Szklany(ox + 7 + i * 19, oy + 166, 17, 17, Text.empty(), b -> {
                aktualnyLubNowy().kolor = kolor;
                Zapis.zapisz();
            }));
        }
    }

    private void opcja(int x, int y, Function<Generator, String> napis, Consumer<Generator> zmiana) {
        Generator teraz = aktualny() == null ? new Generator() : aktualny();
        wysuwany(new Szklany(ox + x, oy + y, 75, 15, Text.literal(napis.apply(teraz)), b -> {
            Generator g = aktualnyLubNowy();
            zmiana.accept(g);
            Zapis.zapisz();
            b.setMessage(Text.literal(napis.apply(g)));
        }));
    }

    private void przycisk(String tekst, int x, int y, int szer, int wys, Runnable akcja) {
        wysuwany(new Szklany(ox + x, oy + y, szer, wys, Text.literal(tekst), b -> akcja.run()));
    }

    private TextFieldWidget pole(int y, int[] kordy) {
        TextFieldWidget p = new TextFieldWidget(textRenderer, ox + 10, oy + y + 3, 96, 10, Text.literal("x y z"));
        p.setDrawsBackground(false);
        p.setMaxLength(40);
        if (kordy != null) p.setText(kordy[0] + " " + kordy[1] + " " + kordy[2]);
        return wysuwany(p);
    }

    private Generator aktualny() {
        return Zapis.LISTA.isEmpty() ? null : Zapis.LISTA.get(wybrany);
    }

    private Generator aktualnyLubNowy() {
        if (Zapis.LISTA.isEmpty()) {
            Zapis.LISTA.add(new Generator());
            wybrany = 0;
        }
        return Zapis.LISTA.get(wybrany);
    }

    private void zmien(int o) {
        if (Zapis.LISTA.isEmpty()) return;
        wybrany = Math.floorMod(wybrany + o, Zapis.LISTA.size());
        info = "";
        clearAndInit();
    }

    private void zaznacz(int rog) {
        if (client == null || client.player == null) return;
        HitResult cel = client.player.raycast(64, 0, false);
        if (cel.getType() != HitResult.Type.BLOCK) {
            info = "Nie patrzysz na blok";
            return;
        }
        BlockPos p = ((BlockHitResult) cel).getBlockPos();
        ustaw(rog, new int[]{p.getX(), p.getY(), p.getZ()});
        zakoncz();
    }

    private void zapiszWpisane() {
        int[] a = czytaj(pole1.getText());
        int[] b = czytaj(pole2.getText());
        if (a == null || b == null) {
            info = "Wpisz: x y z w obu polach";
            return;
        }
        ustaw(1, a);
        ustaw(2, b);
        zakoncz();
    }

    private static int[] czytaj(String tekst) {
        String[] czesci = tekst.trim().split("[\\s,]+");
        if (czesci.length != 3) return null;
        try {
            return new int[]{Integer.parseInt(czesci[0]), Integer.parseInt(czesci[1]),
                    Integer.parseInt(czesci[2])};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void ustaw(int rog, int[] kordy) {
        Generator g = aktualnyLubNowy();
        String wymiar = client.world.getRegistryKey().getValue().toString();
        // rog z innego wymiaru nie pasuje do nowego
        if (g.wymiar != null && !g.wymiar.equals(wymiar)) {
            g.rog1 = null;
            g.rog2 = null;
        }
        g.wymiar = wymiar;
        if (rog == 1) g.rog1 = kordy;
        else g.rog2 = kordy;
    }

    private void zakoncz() {
        Zapis.zapisz();
        Generator g = aktualny();
        info = g.rozmiar() > Generator.MAX_BLOKOW ? "Za duży obszar!" : "Zapisano";
        clearAndInit();
    }

    private int kolorAktualny() {
        return 0xFF000000 | (aktualny() == null ? KOLORY[0] : aktualny().kolor);
    }

    private static int alfa(int a, int rgb) {
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    /** Ramka z zaokraglonymi rogami. */
    private static void rama(DrawContext c, int x, int y, int w, int h, int kolor) {
        c.fill(x + 3, y, x + w - 3, y + 1, kolor);
        c.fill(x + 3, y + h - 1, x + w - 3, y + h, kolor);
        c.fill(x, y + 3, x + 1, y + h - 3, kolor);
        c.fill(x + w - 1, y + 3, x + w, y + h - 3, kolor);
        for (int[] r : new int[][]{{1, 2}, {2, 1}}) {
            c.fill(x + r[0], y + r[1], x + r[0] + 1, y + r[1] + 1, kolor);
            c.fill(x + w - 1 - r[0], y + r[1], x + w - r[0], y + r[1] + 1, kolor);
            c.fill(x + r[0], y + h - 1 - r[1], x + r[0] + 1, y + h - r[1], kolor);
            c.fill(x + w - 1 - r[0], y + h - 1 - r[1], x + w - r[0], y + h - r[1], kolor);
        }
    }

    /** Poswiata: coraz bardziej przezroczyste ramki na zewnatrz. */
    private static void poswiata(DrawContext c, int x, int y, int w, int h, int rgb, int zasieg) {
        for (int i = 1; i <= zasieg; i++) {
            int a = 110 * (zasieg + 1 - i) * (zasieg + 1 - i) / (zasieg * zasieg);
            rama(c, x - i, y - i, w + 2 * i, h + 2 * i, alfa(a, rgb));
        }
    }

    /** Szklana tafla: gradient, jasna ramka i polysk u gory. */
    private static void szklo(DrawContext c, int x, int y, int w, int h, int gora, int dol) {
        if (Zapis.WYGLAD.matowy) {
            // matowy: jeden kryjacy kolor, bez polysku
            gora = dol = gora == dol ? gora : 0xF0232732;
        }
        c.fillGradient(x + 3, y + 1, x + w - 3, y + h - 1, gora, dol);
        c.fillGradient(x + 1, y + 3, x + 3, y + h - 3, gora, dol);
        c.fillGradient(x + w - 3, y + 3, x + w - 1, y + h - 3, gora, dol);
        rama(c, x, y, w, h, 0x60FFFFFF);
        if (!Zapis.WYGLAD.matowy) c.fill(x + 3, y + 1, x + w - 3, y + 2, 0x50FFFFFF);
    }

    private int kolorGui() {
        return Zapis.WYGLAD.kolor == -1 ? kolorAktualny() : 0xFF000000 | Zapis.WYGLAD.kolor;
    }

    private void tafla(DrawContext context, int x, int y, int w, int h) {
        int k = kolorGui();
        poswiata(context, x, y, w, h, k, 9);
        if (Zapis.WYGLAD.matowy) {
            szklo(context, x, y, w, h, 0xF5181B22, 0xF5181B22);
        } else {
            szklo(context, x, y, w, h, 0x80384A66, 0x90101624);
        }
        rama(context, x, y, w, h, alfa(0xC0, k));
    }

    /** O ile panel opcji jest jeszcze schowany za prawa krawedzia. */
    private int przesuniecie() {
        float t = Math.min(1f, (Util.getMeasuringTimeMs() - startWysuwania) / 220f);
        float reszta = 1 - t;
        return (int) (180 * reszta * reszta * reszta);
    }

    private boolean naKafelku(double x, double y) {
        return !zakladkaWyglad && x >= lewo + 76 && x < lewo + 226 && y >= gora + 26 && y < gora + 92;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        int k = kolorGui();
        tafla(context, lewo, gora, 66, 134);
        tafla(context, lewo + 70, gora, 166, 134);
        context.fill(lewo + 76, gora + 19, lewo + 230, gora + 20, alfa(0xC0, k));

        if (!zakladkaWyglad) rysujKafelek(context, mouseX, mouseY);

        if (opcje) {
            int px = ox + przesuniecie();
            tafla(context, px, oy, 164, 208);
            szklo(context, px + 6, oy + 22, 152, 14, 0x60000000, 0x60000000);
            szklo(context, px + 6, oy + 50, 102, 15, 0x60000000, 0x60000000);
            szklo(context, px + 6, oy + 80, 102, 15, 0x60000000, 0x60000000);
        }
    }

    private void rysujKafelek(DrawContext context, int mouseX, int mouseY) {
        int x = lewo + 76;
        int y = gora + 26;
        boolean wl = Zapis.WYGLAD.aktywny;
        boolean najechany = naKafelku(mouseX, mouseY);
        if (najechany || opcje) poswiata(context, x, y, 150, 66, kolorGui(), 4);
        szklo(context, x, y, 150, 66, najechany ? 0x70FFFFFF : 0x40FFFFFF, 0x18FFFFFF);

        context.drawTextWithShadow(textRenderer, "Generatory", x + 8, y + 8, 0xFFFFFF);
        String bind = czekaNaBind ? "Naciśnij klawisz..." : "Bind: " + nazwaKlawisza();
        context.drawTextWithShadow(textRenderer, bind, x + 8, y + 22, czekaNaBind ? 0xFFFF55 : 0xBBBBBB);

        // suwak w lewym dolnym rogu
        int sy = y + 48;
        int tlo = wl ? kolorGui() : 0xFF555555;
        if (wl) poswiata(context, x + 8, sy, 26, 12, kolorGui(), 3);
        context.fill(x + 9, sy, x + 33, sy + 12, tlo);
        context.fill(x + 8, sy + 1, x + 34, sy + 11, tlo);
        int galka = wl ? x + 23 : x + 10;
        context.fill(galka + 1, sy + 1, galka + 8, sy + 11, 0xFFFFFFFF);
        context.fill(galka, sy + 2, galka + 9, sy + 10, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, wl ? "włączone" : "wyłączone", x + 40, sy + 2, 0xDDDDDD);
    }

    private String nazwaKlawisza() {
        int kod = Zapis.WYGLAD.bind;
        return kod == -1 ? "brak" : InputUtil.fromKeyCode(kod, 0).getLocalizedText().getString();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        double mx = x / skala;
        double my = y / skala;
        if (naKafelku(mx, my)) {
            if (button == 0) {
                Zapis.WYGLAD.aktywny = !Zapis.WYGLAD.aktywny;
                Zapis.zapiszWyglad();
            } else if (button == 1) {
                opcje = !opcje;
                startWysuwania = Util.getMeasuringTimeMs();
                info = "";
                clearAndInit();
            } else if (button == 2) {
                czekaNaBind = true;
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return super.mouseReleased(x / skala, y / skala, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return super.mouseDragged(x / skala, y / skala, button, dx / skala, dy / skala);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (czekaNaBind) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE) {
                Zapis.WYGLAD.bind = -1;
            } else if (keyCode != GLFW.GLFW_KEY_UNKNOWN && !GeneratoryMod.otworz.matchesKey(keyCode, scanCode)) {
                Zapis.WYGLAD.bind = keyCode;
            }
            czekaNaBind = false;
            Zapis.zapiszWyglad();
            return true;
        }
        // prawy shift zamyka menu, chyba ze piszesz w polu
        if (GeneratoryMod.otworz.matchesKey(keyCode, scanCode) && !(getFocused() instanceof TextFieldWidget)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (opcje) {
            int o = przesuniecie();
            for (int i = 0; i < wysuwane.size(); i++) wysuwane.get(i).setX(bazoweX.get(i) + o);
        }
        context.getMatrices().push();
        context.getMatrices().scale(skala, skala, 1);
        super.render(context, (int) (mouseX / skala), (int) (mouseY / skala), delta);

        context.drawTextWithShadow(textRenderer, zakladkaWyglad ? "WYGLĄD" : "RENDER",
                lewo + 78, gora + 7, kolorGui());
        if (zakladkaWyglad) {
            rysujWyglad(context);
        } else {
            context.drawTextWithShadow(textRenderer, "PPM: opcje", lewo + 78, gora + 100, 0xBBBBBB);
            context.drawTextWithShadow(textRenderer, "Scroll: bind", lewo + 78, gora + 112, 0xBBBBBB);
        }
        if (opcje) rysujOpcje(context, ox + przesuniecie());
        context.getMatrices().pop();
    }

    private void rysujWyglad(DrawContext context) {
        int x = lewo + 76;
        context.drawTextWithShadow(textRenderer, "Kolor GUI", x, gora + 22, 0xDDDDDD);
        context.drawTextWithShadow(textRenderer, "Skala GUI", x, gora + 70, 0xDDDDDD);
        context.drawTextWithShadow(textRenderer, "Tło GUI", x, gora + 100, 0xDDDDDD);
        for (int i = 0; i < KOLORY.length; i++) {
            context.fill(x + 3 + i * 19, gora + 53, x + 14 + i * 19, gora + 62, 0xFF000000 | KOLORY[i]);
        }
    }

    private void rysujOpcje(DrawContext context, int x) {
        String numer = aktualny() == null ? "brak" : (wybrany + 1) + " / " + Zapis.LISTA.size();
        context.drawCenteredTextWithShadow(textRenderer, numer, x + 56, oy + 7, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "Róg 1 (x y z)", x + 6, oy + 40, 0xAAAAAA);
        context.drawTextWithShadow(textRenderer, "Róg 2 (x y z)", x + 6, oy + 70, 0xAAAAAA);
        context.drawTextWithShadow(textRenderer, "Kolor ramek", x + 6, oy + 155, 0xAAAAAA);
        for (int i = 0; i < KOLORY.length; i++) {
            int sx = x + 7 + i * 19;
            context.fill(sx + 2, oy + 168, sx + 15, oy + 181, 0xFF000000 | KOLORY[i]);
            if (kolorAktualny() == (0xFF000000 | KOLORY[i])) {
                poswiata(context, sx, oy + 166, 17, 17, KOLORY[i], 4);
                rama(context, sx, oy + 166, 17, 17, 0xFFFFFFFF);
            }
        }
        context.drawTextWithShadow(textRenderer, info, x + 6, oy + 191, 0xFFFF55);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    /** Przycisk w szklanym stylu. */
    private static class Szklany extends ButtonWidget {
        private final BooleanSupplier wybrany;

        Szklany(int x, int y, int szer, int wys, Text tekst, PressAction akcja) {
            this(x, y, szer, wys, tekst, akcja, () -> false);
        }

        Szklany(int x, int y, int szer, int wys, Text tekst, PressAction akcja, BooleanSupplier wybrany) {
            super(x, y, szer, wys, tekst, akcja, DEFAULT_NARRATION_SUPPLIER);
            this.wybrany = wybrany;
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            if (isHovered()) {
                poswiata(context, getX(), getY(), getWidth(), getHeight(), 0xFFFFFF, 3);
            }
            szklo(context, getX(), getY(), getWidth(), getHeight(),
                    isHovered() ? 0x80FFFFFF : 0x45FFFFFF, 0x18FFFFFF);
            if (wybrany.getAsBoolean()) {
                poswiata(context, getX(), getY(), getWidth(), getHeight(), 0xFFFFFF, 3);
                rama(context, getX(), getY(), getWidth(), getHeight(), 0xFFFFFFFF);
            }
            context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer,
                    getMessage(), getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, 0xFFFFFF);
        }
    }
}
