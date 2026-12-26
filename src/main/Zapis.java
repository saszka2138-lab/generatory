package pl.generatory;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/** Zapis generatorow w config/generatory.json. */
public class Zapis {
    private static final Path PLIK = FabricLoader.getInstance().getConfigDir().resolve("generatory.json");
    private static final Gson GSON = new Gson();

    public static final List<Generator> LISTA = new ArrayList<>();

    /** Ustawienia wygladu okna. */
    public static class Wyglad {
        public int kolor = 0xAA55FF; // -1 = taki jak wybrany generator
        public int skala = 100;
        public boolean matowy = false;
        public boolean aktywny = true; // caly modul Generatory
        public int bind = -1;          // klawisz wlacz/wylacz, -1 = brak
        public int bindNiebo = -1;
        public int bindCzastki = -1;
        public int bindAspect = -1;
        public Map<String, Integer> klawisze = new HashMap<>(); // bindy pojedynczych opcji
        public boolean aspect = true;    // aspect ratio wlaczone
        public boolean uderzenie = true;
        public float proporcje = 1.0f;   // aspect ratio 0.50 - 5.0
        public boolean niebo = false;
        public int stylNieba = 0;
        public int gwiazdy = 2;          // 0 = brak ... 3 = mnostwo
        public int rozmiarGwiazd = 1;    // 0 = male, 2 = duze
        public boolean mruganie = true;
        public boolean obrot = false;
        public int krycie = 100;         // procent
        public boolean czarnaDziura = true;
        public boolean planeta = true;
        public boolean ksiezyc = true;
        public boolean mglawica = true;
        public boolean spadajace = true;
        public int kolorGwiazd = 0xFFFFFF;
        public int kolorCzastek = 0x55FFFF;
        public int rozmiarCzastek = 1;   // 0 = male ... 3 = ogromne
        public int odstep = 1;           // 0 = gesto ... 3 = rzadko
        public boolean spadanie = true;
        public boolean czastki = false;
        public int stylCzastek = 0;
        public int stylHit = 3;          // czastki po uderzeniu: osobne ustawienia
        public int kolorHit = 0xFF5555;
        public int rozmiarHit = 1;
    }

    private static final Path PLIK_GUI = FabricLoader.getInstance().getConfigDir().resolve("generatory-gui.json");
    public static Wyglad WYGLAD = new Wyglad();

    public static void przelacz(String id) {
        Wyglad w = WYGLAD;
        switch (id) {
            case "uderzenie" -> w.uderzenie = !w.uderzenie;
            case "spadanie" -> w.spadanie = !w.spadanie;
            case "mruganie" -> w.mruganie = !w.mruganie;
            case "obrot" -> w.obrot = !w.obrot;
            case "dziura" -> w.czarnaDziura = !w.czarnaDziura;
            case "planeta" -> w.planeta = !w.planeta;
            case "ksiezyc" -> w.ksiezyc = !w.ksiezyc;
            case "mglawica" -> w.mglawica = !w.mglawica;
            case "spadajace" -> w.spadajace = !w.spadajace;
            default -> { }
        }
    }

    public static void zapiszWyglad() {
        try {
            Files.writeString(PLIK_GUI, GSON.toJson(WYGLAD));
        } catch (IOException e) {
            System.err.println("[Generatory] Nie mozna zapisac wygladu: " + e);
        }
    }

    public static void wczytaj() {
        try {
            if (Files.exists(PLIK_GUI)) {
                Wyglad w = GSON.fromJson(Files.readString(PLIK_GUI), Wyglad.class);
                if (w != null) WYGLAD = w;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Generatory] Nie mozna wczytac wygladu: " + e);
        }
        if (!Files.exists(PLIK)) return;
        try {
            List<Generator> dane = GSON.fromJson(Files.readString(PLIK),
                    new TypeToken<List<Generator>>() {}.getType());
            if (dane != null) LISTA.addAll(dane);
        } catch (IOException | RuntimeException e) {
            System.err.println("[Generatory] Nie mozna wczytac pliku: " + e);
        }
    }

    public static void zapisz() {
        try {
            Files.writeString(PLIK, GSON.toJson(LISTA));
        } catch (IOException e) {
            System.err.println("[Generatory] Nie mozna zapisac pliku: " + e);
        }
    }
}
