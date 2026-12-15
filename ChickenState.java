import java.awt.Color;

/** Tavugun alabilecegi durumlar (metin + arka plan rengi ile birlikte). */
public enum ChickenState {
    EATING("YIYOR", new Color(144, 238, 144)),
    FULL("TOK", new Color(173, 216, 230)),
    HUNGRY("ACIKTI", new Color(255, 200, 100)),
    DEAD("OLU", new Color(220, 110, 110));

    public final String label;
    public final Color color;

    ChickenState(String label, Color color) {
        this.label = label;
        this.color = color;
    }
}
