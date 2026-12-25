package pl.generatory;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

/** Panel po lewej, zeby bylo widac celownik i blok. */
public class GeneratorScreen extends Screen {
    private static int wybrany = 0;
    private TextFieldWidget pole1;
    private TextFieldWidget pole2;
    private String info = "";

    public GeneratorScreen() {
        super(Text.literal("Generatory"));
    }

    @Override
    protected void init() {
        wybrany = Math.max(0, Math.min(wybrany, Zapis.LISTA.size() - 1));

        przycisk("<", 10, 30, 20, () -> zmien(-1));
        przycisk(">", 140, 30, 20, () -> zmien(1));

        pole1 = pole(65, aktualny() == null ? null : aktualny().rog1);
        przycisk("Róg 1 = blok, na który patrzę", 10, 87, 150, () -> zaznacz(1));

        pole2 = pole(123, aktualny() == null ? null : aktualny().rog2);
        przycisk("Róg 2 = blok, na który patrzę", 10, 145, 150, () -> zaznacz(2));

        przycisk("Zapisz wpisane kordy", 10, 169, 150, this::zapiszWpisane);
        przycisk("Nowy", 10, 193, 73, () -> {
            Zapis.LISTA.add(new Generator());
            wybrany = Zapis.LISTA.size() - 1;
            Zapis.zapisz();
            info = "";
            clearAndInit();
        });
        przycisk("Usuń", 87, 193, 73, () -> {
            if (aktualny() == null) return;
            Zapis.LISTA.remove(wybrany);
            Zapis.zapisz();
            info = "";
            clearAndInit();
        });
    }

    private void przycisk(String tekst, int x, int y, int szer, Runnable akcja) {
        addDrawableChild(ButtonWidget.builder(Text.literal(tekst), b -> akcja.run())
                .dimensions(x, y, szer, 20).build());
    }

    private TextFieldWidget pole(int y, int[] kordy) {
        TextFieldWidget p = new TextFieldWidget(textRenderer, 10, y, 150, 18, Text.literal("x y z"));
        p.setMaxLength(40);
        if (kordy != null) p.setText(kordy[0] + " " + kordy[1] + " " + kordy[2]);
        return addDrawableChild(p);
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

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // bez rozmycia - swiat ma byc widoczny
        context.fill(4, 4, 166, 232, 0x90000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        String naglowek = aktualny() == null ? "Brak generatorów"
                : "Generator " + (wybrany + 1) + " / " + Zapis.LISTA.size();
        context.drawCenteredTextWithShadow(textRenderer, "Generatory", 85, 12, 0x55FF55);
        context.drawCenteredTextWithShadow(textRenderer, naglowek, 85, 36, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "Róg 1 (x y z):", 10, 54, 0xAAAAAA);
        context.drawTextWithShadow(textRenderer, "Róg 2 (x y z):", 10, 112, 0xAAAAAA);
        context.drawTextWithShadow(textRenderer, info, 10, 218, 0xFFFF55);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
