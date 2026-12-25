package pl.generatory;

/** Jeden generator: obszar miedzy rogiem 1 i rogiem 2. */
public class Generator {
    public int[] rog1;
    public int[] rog2;
    public String wymiar;

    public static final long MAX_BLOKOW = 32768;

    public boolean gotowy() {
        return rog1 != null && rog2 != null;
    }

    public long rozmiar() {
        if (!gotowy()) return 0;
        long wynik = 1;
        for (int i = 0; i < 3; i++) wynik *= Math.abs((long) rog1[i] - rog2[i]) + 1;
        return wynik;
    }
}
