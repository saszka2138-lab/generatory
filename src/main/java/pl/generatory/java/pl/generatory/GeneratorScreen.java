package pl.generatory;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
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

    private static final int[] KOLORY_GWIAZD = {
            0xFFFFFF, 0xFFFF55, 0xFFAA00, 0xFF5555,
            0xFF55CC, 0xAA55FF, 0x5599FF, 0x55FFFF};

    private TextFieldWidget pole1;
    private TextFieldWidget pole2;
    private String info = "";

    private static int akcent = 0xFF55FF55;
    private float skala = 1;
    private long startMenu;                                  // animacja otwierania
    private int lewo;   // lewa krawedz glownego okna
    private int gora;   // gorna krawedz glownego okna
    private int ox;     // wysuwany panel
    private int oy;
    private boolean opcje = false;
    private int panel = 0;          // wysuniety: 0 = generatory, 1 = niebo, 2 = czastki, 3 = aspect ratio
    private int stronaNieba;        // 0 = styl, 1 = gwiazdy, 2 = obiekty
    private int czekaNaBind = -1;    // ktory kafelek czeka na klawisz, -1 = zaden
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

        int potrzeba = opcje ? 550 : 376;
        skala = Math.min(Zapis.WYGLAD.skala / 100f,
                Math.min(width / (float) potrzeba, height / 224f));
        int vw = (int) (width / skala);
        int vh = (int) (height / skala);
        lewo = (vw - (opcje ? 174 : 0) - 360) / 2;
        gora = (vh - 210) / 2;
        ox = vw - 171;
        oy = (vh - 208) / 2;

        zakladka("Render", 48, false);
        zakladka("Wygląd", 94, true);
        if (zakladkaWyglad) initWyglad();
        if (opcje) {
            if (panel == 1) initNiebo();
            else if (panel == 2) initCzastki();
            else if (panel == 3) initAspect();
            else initOpcje();
        }
    }

    private void zakladka(String tekst, int y, boolean wyglad) {
        addDrawableChild(new Boczny(lewo + 6, gora + y, 76, 20, Text.literal(tekst), b -> {
            zakladkaWyglad = wyglad;
            czekaNaBind = -1;
            opcje = false;
            clearAndInit();
        }, () -> zakladkaWyglad == wyglad));
    }

    private void initWyglad() {
        Zapis.Wyglad w = Zapis.WYGLAD;
        int x = lewo + 100;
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
        addDrawableChild(new Szklany(x, gora + y + 26, szer, 15, Text.literal(tekst), b -> {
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

    private void initNiebo() {
        Zapis.Wyglad w = Zapis.WYGLAD;
        String[] strony = {"Styl", "Gwiazdy", "Obiekty"};
        int[] sx = {40, 70, 117};
        int[] sw = {28, 45, 43};
        for (int i = 0; i < 3; i++) {
            int nr = i;
            wysuwany(new Szklany(ox + sx[i], oy + 4, sw[i], 15, Text.literal(strony[i]), b -> {
                stronaNieba = nr;
                clearAndInit();
            }, () -> stronaNieba == nr));
        }
        opcjaNieba(w.niebo ? "Niebo włączone" : "Niebo wyłączone", 6, 170, 152,
                () -> w.niebo = !w.niebo, () -> w.niebo);
        if (stronaNieba == 0) {
            for (int i = 0; i < Niebo.NAZWY.length; i++) {
                int styl = i;
                wysuwany(new Miniatura(ox + 6, oy + 21 + i * 12, styl, b -> {
                    w.stylNieba = styl;
                    w.niebo = true;
                    Zapis.zapiszWyglad();
                    clearAndInit();
                }));
            }
            return;
        }
        if (stronaNieba == 2) {
            opcjaNieba("Czarna dziura", 6, 33, 152, () -> w.czarnaDziura = !w.czarnaDziura, () -> w.czarnaDziura);
            opcjaNieba("Planeta z pierścieniem", 6, 53, 152, () -> w.planeta = !w.planeta, () -> w.planeta);
            opcjaNieba("Księżyc", 6, 73, 152, () -> w.ksiezyc = !w.ksiezyc, () -> w.ksiezyc);
            opcjaNieba("Mgławica", 6, 93, 152, () -> w.mglawica = !w.mglawica, () -> w.mglawica);
            opcjaNieba("Spadające gwiazdy", 6, 113, 152, () -> w.spadajace = !w.spadajace, () -> w.spadajace);
            for (int i = 0; i < KOLORY_GWIAZD.length; i++) {
                int kolor = KOLORY_GWIAZD[i];
                opcjaNieba("", 7 + i * 19, 150, 17, () -> w.kolorGwiazd = kolor, () -> w.kolorGwiazd == kolor);
            }
            return;
        }
        String[] ilosc = {"brak", "mało", "dużo", "mnóstwo"};
        String[] rozmiar = {"małe", "średnie", "duże"};
        opcjaNieba("Gwiazdy: " + ilosc[Math.floorMod(w.gwiazdy, 4)], 6, 33, 152,
                () -> w.gwiazdy = (w.gwiazdy + 1) % 4, () -> false);
        opcjaNieba("Rozmiar: " + rozmiar[Math.floorMod(w.rozmiarGwiazd, 3)], 6, 53, 152,
                () -> w.rozmiarGwiazd = (w.rozmiarGwiazd + 1) % 3, () -> false);
        opcjaNieba("Mruganie", 6, 73, 75, () -> w.mruganie = !w.mruganie, () -> w.mruganie);
        opcjaNieba("Obrót", 83, 73, 75, () -> w.obrot = !w.obrot, () -> w.obrot);
        opcjaNieba("Krycie: " + w.krycie + "%", 6, 93, 152,
                () -> w.krycie = w.krycie >= 100 ? 25 : w.krycie + 25, () -> false);
    }

    private void initAspect() {
        Zapis.Wyglad w = Zapis.WYGLAD;
        wysuwany(new Proporcje(ox + 7, oy + 40, 150, 16));
        opcjaNieba("Reset (1.0)", 6, 64, 152, () -> w.proporcje = 1f, () -> false);
        opcjaNieba(w.aspect ? "Aspect ratio włączone" : "Aspect ratio wyłączone", 6, 170, 152,
                () -> w.aspect = !w.aspect, () -> w.aspect);
    }

    private void initCzastki() {
        Zapis.Wyglad w = Zapis.WYGLAD;
        for (int i = 0; i < Efekty.CZASTKI.length; i++) {
            int ksztalt = i;
            opcjaNieba(Efekty.CZASTKI[i], 6 + (i % 2) * 77, 33 + (i / 2) * 18, 75,
                    () -> w.stylCzastek = ksztalt, () -> w.stylCzastek == ksztalt);
        }
        for (int i = 0; i < KOLORY.length; i++) {
            int kolor = KOLORY[i];
            opcjaNieba("", 7 + i * 19, 80, 17, () -> w.kolorCzastek = kolor, () -> w.kolorCzastek == kolor);
        }
        String[] wielkosc = {"małe", "średnie", "duże", "ogromne"};
        String[] odstep = {"gęsto", "normalnie", "luźno", "rzadko"};
        opcjaNieba("Wielkość: " + wielkosc[Math.floorMod(w.rozmiarCzastek, 4)], 6, 103, 152,
                () -> w.rozmiarCzastek = (w.rozmiarCzastek + 1) % 4, () -> false);
        opcjaNieba("Odstęp: " + odstep[Math.floorMod(w.odstep, 4)], 6, 123, 152,
                () -> w.odstep = (w.odstep + 1) % 4, () -> false);
        opcjaNieba("Spadanie", 6, 143, 75, () -> w.spadanie = !w.spadanie, () -> w.spadanie);
        opcjaNieba("Uderzenie", 83, 143, 75, () -> w.uderzenie = !w.uderzenie, () -> w.uderzenie);
        opcjaNieba(w.czastki ? "Cząstki włączone" : "Cząstki wyłączone", 6, 170, 152,
                () -> w.czastki = !w.czastki, () -> w.czastki);
    }

    private void opcjaNieba(String tekst, int x, int y, int szer, Runnable akcja, BooleanSupplier wybrane) {
        wysuwany(new Szklany(ox + x, oy + y, szer, 16, Text.literal(tekst), b -> {
            akcja.run();
            Zapis.zapiszWyglad();
            clearAndInit();
        }, wybrane));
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

    /** Jaka czesc piksela naroznika lezy w kole o promieniu r. */
    private static float pokrycie(int r, int i, int j) {
        double dx = r - j - 0.5;
        double dy = r - i - 0.5;
        return (float) Math.max(0, Math.min(1, r - Math.sqrt(dx * dx + dy * dy) + 0.5));
    }

    private static void rogi(DrawContext c, int x, int y, int w, int h, int i, int j, int kolor, float moc) {
        int a = Math.round((kolor >>> 24) * moc);
        if (a <= 0) return;
        int k = alfa(a, kolor);
        c.fill(x + j, y + i, x + j + 1, y + i + 1, k);
        c.fill(x + w - 1 - j, y + i, x + w - j, y + i + 1, k);
        c.fill(x + j, y + h - 1 - i, x + j + 1, y + h - i, k);
        c.fill(x + w - 1 - j, y + h - 1 - i, x + w - j, y + h - i, k);
    }

    /** Wypelniony prostokat z gladkimi rogami. */
    private static void pole(DrawContext c, int x, int y, int w, int h, int r, int kolor) {
        c.fill(x, y + r, x + w, y + h - r, kolor);
        c.fill(x + r, y, x + w - r, y + r, kolor);
        c.fill(x + r, y + h - r, x + w - r, y + h, kolor);
        for (int i = 0; i < r; i++) {
            for (int j = 0; j < r; j++) {
                rogi(c, x, y, w, h, i, j, kolor, pokrycie(r, i, j));
            }
        }
    }

    /** Cienka ramka z gladkimi rogami. */
    private static void rama(DrawContext c, int x, int y, int w, int h, int r, int kolor) {
        c.fill(x + r, y, x + w - r, y + 1, kolor);
        c.fill(x + r, y + h - 1, x + w - r, y + h, kolor);
        c.fill(x, y + r, x + 1, y + h - r, kolor);
        c.fill(x + w - 1, y + r, x + w, y + h - r, kolor);
        for (int i = 0; i < r; i++) {
            for (int j = 0; j < r; j++) {
                float wewnatrz = i > 0 && j > 0 ? pokrycie(r - 1, i - 1, j - 1) : 0;
                rogi(c, x, y, w, h, i, j, kolor, pokrycie(r, i, j) - wewnatrz);
            }
        }
    }

    /** Miekka poswiata dookola. */
    private static void poswiata(DrawContext c, int x, int y, int w, int h, int r, int rgb, int zasieg) {
        for (int i = 1; i <= zasieg; i++) {
            int a = 70 * (zasieg + 1 - i) * (zasieg + 1 - i) / (zasieg * zasieg);
            rama(c, x - i, y - i, w + 2 * i, h + 2 * i, r + i, alfa(a, rgb));
        }
    }

    /** Karta grupujaca opcje. */
    private static void karta(DrawContext c, int x, int y, int w, int h) {
        pole(c, x, y, w, h, 5, 0x38000000);
        rama(c, x, y, w, h, 5, 0x18FFFFFF);
    }

    private int kolorGui() {
        return Zapis.WYGLAD.kolor == -1 ? kolorAktualny() : 0xFF000000 | Zapis.WYGLAD.kolor;
    }

    /** Mieszanie dwoch kolorow, t od 0 do 1. */
    private static int mieszaj(int a, int b, float t) {
        int wynik = 0;
        for (int p = 0; p <= 24; p += 8) {
            int x = a >>> p & 255;
            int y = b >>> p & 255;
            wynik |= Math.round(x + (y - x) * t) << p;
        }
        return wynik;
    }

    /** Ramka przechodzaca od koloru gory do koloru dolu. */
    private static void ramaNeon(DrawContext c, int x, int y, int w, int h, int r, int gora, int dol) {
        c.fill(x + r, y, x + w - r, y + 1, gora);
        c.fill(x + r, y + h - 1, x + w - r, y + h, dol);
        c.fillGradient(x, y + r, x + 1, y + h - r, gora, dol);
        c.fillGradient(x + w - 1, y + r, x + w, y + h - r, gora, dol);
        for (int i = 0; i < r; i++) {
            for (int j = 0; j < r; j++) {
                float wewnatrz = i > 0 && j > 0 ? pokrycie(r - 1, i - 1, j - 1) : 0;
                float moc = pokrycie(r, i, j) - wewnatrz;
                int a = Math.round((gora >>> 24) * moc);
                int b = Math.round((dol >>> 24) * moc);
                if (a > 0) {
                    c.fill(x + j, y + i, x + j + 1, y + i + 1, alfa(a, gora));
                    c.fill(x + w - 1 - j, y + i, x + w - j, y + i + 1, alfa(a, gora));
                }
                if (b > 0) {
                    c.fill(x + j, y + h - 1 - i, x + j + 1, y + h - i, alfa(b, dol));
                    c.fill(x + w - 1 - j, y + h - 1 - i, x + w - j, y + h - i, alfa(b, dol));
                }
            }
        }
    }

    private void tafla(DrawContext context, int x, int y, int w, int h) {
        for (int i = 1; i <= 6; i++) {
            rama(context, x - i, y - i, w + 2 * i, h + 2 * i, 10 + i, alfa(42 - 6 * i, 0));
        }
        pole(context, x, y, w, h, 10, Zapis.WYGLAD.matowy ? 0xF8141116 : 0xB4141014);
        rama(context, x, y, w, h, 10, 0x24FFFFFF);
    }

    /** O ile panel opcji jest jeszcze schowany za prawa krawedzia. */
    private int przesuniecie() {
        float t = Math.min(1f, (Util.getMeasuringTimeMs() - startWysuwania) / 220f);
        float reszta = 1 - t;
        return (int) (180 * reszta * reszta * reszta);
    }

    private int kartaX(int nr) {
        return lewo + 96 + (nr % 3) * 87;
    }

    private int kartaY(int nr) {
        return gora + 46 + (nr / 3) * 72;
    }

    private boolean naKarcie(int nr, double x, double y) {
        return !zakladkaWyglad && x >= kartaX(nr) && x < kartaX(nr) + 84 && y >= kartaY(nr) && y < kartaY(nr) + 66;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // rozmycie swiata za oknem, jesli wybrane jest szklo
        if (!Zapis.WYGLAD.matowy) applyBlur(delta);
        int k = kolorGui();
        akcent = k;
        tafla(context, lewo, gora, 360, 210);
        // jasniejszy pasek boczny i linie podzialu
        pole(context, lewo + 1, gora + 1, 87, 208, 9, 0x12FFFFFF);
        context.fill(lewo + 89, gora + 8, lewo + 90, gora + 202, 0x1CFFFFFF);
        context.fill(lewo + 96, gora + 36, lewo + 354, gora + 37, 0x1CFFFFFF);

        if (!zakladkaWyglad) {
            Zapis.Wyglad w = Zapis.WYGLAD;
            kartaModulu(context, 0, "Generatory", "Ramki na", "blokach", w.aktywny, mouseX, mouseY);
            kartaModulu(context, 1, "Niebo", "Własne", "niebo", w.niebo, mouseX, mouseY);
            kartaModulu(context, 2, "Cząstki", "Ozdoby", "wokół ciebie", w.czastki, mouseX, mouseY);
            kartaModulu(context, 3, "Aspect ratio", "Proporcje", "obrazu", w.aspect, mouseX, mouseY);
        }

        if (opcje) {
            int px = ox + przesuniecie();
            tafla(context, px, oy, 164, 208);
            if (panel == 0) {
                karta(context, px + 3, oy + 38, 158, 78);
                karta(context, px + 3, oy + 116, 158, 38);
                karta(context, px + 3, oy + 153, 158, 34);
                wpis(context, px + 6, oy + 22, 152, 14);
                wpis(context, px + 6, oy + 50, 102, 15);
                wpis(context, px + 6, oy + 80, 102, 15);
            }
        }
    }

    private static void wpis(DrawContext c, int x, int y, int w, int h) {
        pole(c, x, y, w, h, 4, 0x80000000);
        rama(c, x, y, w, h, 4, 0x38FFFFFF);
    }

    private final float[] suwaki = new float[4];
    private long ostatniaKlatka;

    private void kartaModulu(DrawContext context, int nr, String nazwa, String opis1, String opis2,
                             boolean wl, int mouseX, int mouseY) {
        int x = kartaX(nr);
        int y = kartaY(nr);
        int k = kolorGui();
        boolean najechany = naKarcie(nr, mouseX, mouseY);
        pole(context, x, y, 84, 66, 7, najechany ? 0x26FFFFFF : 0x12FFFFFF);
        rama(context, x, y, 84, 66, 7, najechany ? alfa(0x90, k) : 0x20FFFFFF);
        context.drawTextWithShadow(textRenderer, nazwa, x + 6, y + 8, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, opis1, x + 6, y + 40, 0x9A939C);
        context.drawTextWithShadow(textRenderer, opis2, x + 6, y + 51, 0x9A939C);

        // przelacznik w prawym gornym rogu, pod nazwa
        suwaki[nr] += ((wl ? 1 : 0) - suwaki[nr]) * 0.25f;
        int sx = x + 56;
        int sy = y + 22;
        pole(context, sx, sy, 22, 11, 5, mieszaj(0xFF342E36, k, suwaki[nr]));
        pole(context, sx + 2 + Math.round(11 * suwaki[nr]), sy + 2, 7, 7, 3, 0xFFFFFFFF);

        // klawisz w kolku obok przelacznika
        if (czekaNaBind == nr || bind(nr) != -1) {
            String klawisz = czekaNaBind == nr ? "..." : textRenderer.trimToWidth(nazwaKlawisza(nr), 40);
            int szer = textRenderer.getWidth(klawisz) + 8;
            pole(context, x + 6, sy, szer, 11, 5, 0x22FFFFFF);
            context.drawTextWithShadow(textRenderer, klawisz, x + 10, sy + 2, czekaNaBind == nr ? 0xFFFF55 : 0xCCCCCC);
        }
    }

    private static int bind(int nr) {
        Zapis.Wyglad w = Zapis.WYGLAD;
        return nr == 0 ? w.bind : nr == 1 ? w.bindNiebo : nr == 2 ? w.bindCzastki : w.bindAspect;
    }

    private static void ustawBind(int nr, int kod) {
        Zapis.Wyglad w = Zapis.WYGLAD;
        if (nr == 0) w.bind = kod;
        else if (nr == 1) w.bindNiebo = kod;
        else if (nr == 2) w.bindCzastki = kod;
        else w.bindAspect = kod;
    }

    private String nazwaKlawisza(int nr) {
        int kod = bind(nr);
        return kod == -1 ? "brak" : InputUtil.fromKeyCode(kod, 0).getLocalizedText().getString();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        double mx = x / skala;
        double my = y / skala;
        if (naKarcie(0, mx, my)) {
            if (button == 0) {
                Zapis.WYGLAD.aktywny = !Zapis.WYGLAD.aktywny;
                Zapis.zapiszWyglad();
            } else if (button == 1) {
                opcje = !opcje || panel != 0;
                panel = 0;
                startWysuwania = Util.getMeasuringTimeMs();
                info = "";
                clearAndInit();
            } else if (button == 2) {
                czekaNaBind = 0;
            }
            return true;
        }
        Zapis.Wyglad w = Zapis.WYGLAD;
        if (naKarcie(3, mx, my)) {
            if (button == 0) {
                w.aspect = !w.aspect;
                Zapis.zapiszWyglad();
                if (opcje) clearAndInit();
            } else if (button == 1) {
                opcje = !opcje || panel != 3;
                panel = 3;
                czekaNaBind = -1;
                startWysuwania = Util.getMeasuringTimeMs();
                clearAndInit();
            } else if (button == 2) {
                czekaNaBind = 3;
            }
            return true;
        }
        boolean naNiebie = naKarcie(1, mx, my);
        boolean naCzastkach = naKarcie(2, mx, my);
        if ((naNiebie || naCzastkach) && button == 1) {
            int nowy = naNiebie ? 1 : 2;
            opcje = !opcje || panel != nowy;
            panel = nowy;
            czekaNaBind = -1;
            startWysuwania = Util.getMeasuringTimeMs();
            clearAndInit();
            return true;
        }
        if ((naNiebie || naCzastkach) && button == 2) {
            czekaNaBind = naNiebie ? 1 : 2;
            return true;
        }
        if ((naNiebie || naCzastkach) && button == 0) {
            if (naNiebie) w.niebo = !w.niebo;
            else w.czastki = !w.czastki;
            Zapis.zapiszWyglad();
            if (opcje) clearAndInit();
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
        if (czekaNaBind != -1) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE) {
                ustawBind(czekaNaBind, -1);
            } else if (keyCode != GLFW.GLFW_KEY_UNKNOWN && !GeneratoryMod.otworz.matchesKey(keyCode, scanCode)) {
                ustawBind(czekaNaBind, keyCode);
            }
            czekaNaBind = -1;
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
        if (startMenu == 0) startMenu = Util.getMeasuringTimeMs();
        float t = Math.min(1f, (Util.getMeasuringTimeMs() - startMenu) / 180f);
        float zoom = 0.9f + 0.1f * (1 - (1 - t) * (1 - t));
        context.getMatrices().push();
        context.getMatrices().translate(width / 2f * (1 - zoom), height / 2f * (1 - zoom), 0);
        context.getMatrices().scale(skala * zoom, skala * zoom, 1);
        super.render(context, (int) (mouseX / skala), (int) (mouseY / skala), delta);

        context.drawTextWithShadow(textRenderer, "Generatory", lewo + 12, gora + 14, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "FUNKCJE", lewo + 12, gora + 36, 0x6E6870);
        context.drawTextWithShadow(textRenderer, "INNE", lewo + 12, gora + 82, 0x6E6870);
        context.drawTextWithShadow(textRenderer, zakladkaWyglad ? "Wygląd" : "Render",
                lewo + 98, gora + 10, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer,
                zakladkaWyglad ? "kolor, skala i tło" : "LPM włącz • PPM ustawienia • scroll bind",
                lewo + 98, gora + 23, 0x8D8690);
        if (zakladkaWyglad) rysujWyglad(context);
        if (opcje) {
            int px = ox + przesuniecie();
            if (panel == 1) {
                context.drawTextWithShadow(textRenderer, "NIEBO", px + 8, oy + 8, kolorGui());
                if (stronaNieba == 1) {
                    context.drawTextWithShadow(textRenderer, "Gwiazdy i krycie", px + 8, oy + 22, 0x9AA7B8);
                }
                if (stronaNieba == 2) {
                    context.drawTextWithShadow(textRenderer, "Obiekty (można kilka)", px + 8, oy + 22, 0x9AA7B8);
                    context.drawTextWithShadow(textRenderer, "Kolor gwiazd", px + 8, oy + 138, 0x9AA7B8);
                    for (int i = 0; i < KOLORY_GWIAZD.length; i++) {
                        pole(context, px + 9 + i * 19, oy + 152, 13, 12, 3, 0xFF000000 | KOLORY_GWIAZD[i]);
                    }
                }
            } else if (panel == 3) {
                context.drawTextWithShadow(textRenderer, "ASPECT RATIO", px + 8, oy + 8, kolorGui());
                context.drawTextWithShadow(textRenderer, "<1 szerzej, >1 węziej", px + 5, oy + 26, 0x9AA7B8);
            } else if (panel == 2) {
                context.drawTextWithShadow(textRenderer, "CZĄSTKI", px + 8, oy + 8, kolorGui());
                context.drawTextWithShadow(textRenderer, "Kształt", px + 8, oy + 22, 0x9AA7B8);
                context.drawTextWithShadow(textRenderer, "Kolor", px + 8, oy + 70, 0x9AA7B8);
                for (int i = 0; i < KOLORY.length; i++) {
                    pole(context, px + 9 + i * 19, oy + 82, 13, 12, 3, 0xFF000000 | KOLORY[i]);
                }
            } else {
                rysujOpcje(context, px);
            }
        }
        context.getMatrices().pop();
    }

    private void rysujWyglad(DrawContext context) {
        int x = lewo + 100;
        context.drawTextWithShadow(textRenderer, "Kolor GUI", x, gora + 48, 0xDDDDDD);
        context.drawTextWithShadow(textRenderer, "Skala GUI", x, gora + 96, 0xDDDDDD);
        context.drawTextWithShadow(textRenderer, "Tło GUI", x, gora + 126, 0xDDDDDD);
        for (int i = 0; i < KOLORY.length; i++) {
            pole(context, x + 3 + i * 19, gora + 79, 11, 9, 3, 0xFF000000 | KOLORY[i]);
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
            pole(context, sx + 2, oy + 168, 13, 13, 3, 0xFF000000 | KOLORY[i]);
            if (kolorAktualny() == (0xFF000000 | KOLORY[i])) {
                poswiata(context, sx, oy + 166, 17, 17, 4, KOLORY[i], 3);
                rama(context, sx, oy + 166, 17, 17, 4, 0xFFFFFFFF);
            }
        }
        context.drawTextWithShadow(textRenderer, info, x + 6, oy + 191, 0xFFFF55);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    /** Pozycja w menu bocznym: podswietlona tylko gdy wybrana lub najechana. */
    private static class Boczny extends ButtonWidget {
        private final BooleanSupplier wybrany;

        Boczny(int x, int y, int szer, int wys, Text tekst, PressAction akcja, BooleanSupplier wybrany) {
            super(x, y, szer, wys, tekst, akcja, DEFAULT_NARRATION_SUPPLIER);
            this.wybrany = wybrany;
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            boolean zaznaczony = wybrany.getAsBoolean();
            if (zaznaczony || isHovered()) {
                pole(context, getX(), getY(), getWidth(), getHeight(), 6,
                        zaznaczony ? alfa(0x50, akcent) : 0x18FFFFFF);
            }
            if (zaznaczony) pole(context, getX() - 2, getY() + 4, 3, getHeight() - 8, 1, akcent);
            context.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, getMessage(),
                    getX() + 10, getY() + 6, zaznaczony ? 0xFFFFFF : 0xBDB6C0);
        }
    }

    /** Suwak aspect ratio od 0.50 do 5.00, co 0.05. */
    private static class Proporcje extends SliderWidget {
        Proporcje(int x, int y, int szer, int wys) {
            super(x, y, szer, wys, Text.empty(), (Zapis.WYGLAD.proporcje - 0.5) / 4.5);
            updateMessage();
        }

        private float liczba() {
            return Math.round((0.5 + value * 4.5) * 20) / 20f;
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(String.format(java.util.Locale.ROOT, "%.2f", liczba())));
        }

        @Override
        protected void applyValue() {
            Zapis.WYGLAD.proporcje = liczba();
            Zapis.zapiszWyglad();
        }
    }

    /** Wiersz listy nieba: animowana miniaturka i nazwa. */
    private static class Miniatura extends ButtonWidget {
        private final int styl;

        Miniatura(int x, int y, int styl, PressAction akcja) {
            super(x, y, 152, 12, Text.literal(Niebo.NAZWY[styl]), akcja, DEFAULT_NARRATION_SUPPLIER);
            this.styl = styl;
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            int x = getX();
            int y = getY();
            boolean zaznaczony = Zapis.WYGLAD.stylNieba == styl;
            if (zaznaczony || isHovered()) {
                pole(context, x, y, 152, 12, 3, zaznaczony ? alfa(0x55, akcent) : 0x24FFFFFF);
            }
            double t = (System.currentTimeMillis() % 3600000L) / 1000.0;
            for (int i = 0; i < 15; i++) {
                for (int j = 0; j < 5; j++) {
                    int k = 0x6F93C4;
                    if (styl != 0) {
                        double f = i * 0.1;
                        double a = (4 - j) * 0.18;
                        k = Niebo.kolor(styl, Math.cos(a) * Math.cos(f), Math.sin(a), Math.cos(a) * Math.sin(f), t);
                        if (styl == 7 && (i % 4 == 0 || j == 3)) k = 0x30E0FF;
                    }
                    context.fill(x + 2 + i * 2, y + 1 + j * 2, x + 4 + i * 2, y + 3 + j * 2, 0xFF000000 | k);
                }
            }
            context.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, getMessage(),
                    x + 38, y + 2, zaznaczony ? 0xFFFFFF : 0xD5DCE8);
        }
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
            boolean zaznaczony = wybrany.getAsBoolean();
            int x = getX();
            int y = getY();
            int w = getWidth();
            int h = getHeight();
            if (isHovered()) poswiata(context, x, y, w, h, 4, akcent, 3);
            int tlo = zaznaczony ? alfa(0x55, akcent) : isHovered() ? 0x34FFFFFF : 0x18FFFFFF;
            pole(context, x, y, w, h, 4, tlo);
            rama(context, x, y, w, h, 4, zaznaczony || isHovered() ? akcent : 0x2CFFFFFF);
            context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer,
                    getMessage(), x + w / 2, y + (h - 8) / 2,
                    zaznaczony || isHovered() ? 0xFFFFFF : 0xD5DCE8);
        }
    }
}
