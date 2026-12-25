package pl.generatory;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Zapis generatorow w config/generatory.json. */
public class Zapis {
    private static final Path PLIK = FabricLoader.getInstance().getConfigDir().resolve("generatory.json");
    private static final Gson GSON = new Gson();

    public static final List<Generator> LISTA = new ArrayList<>();

    public static void wczytaj() {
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
