package gr.ntua.medialab;

// A village, a hotel etc. Anything that needs power
public class Load extends Unit {
    private final String category; // tells us which csv column to read, e.g. "village"
    private final double scale; // how big it is

    public Load(String id, int x, int y, String category, double scale) {
        super(id, x, y);
        this.category = category;
        this.scale = scale;
    }

    @Override
    public String getType() {
        return "LOAD";
    }

    public String getCategory() {
        return category;
    }

    public double getScale() {
        return scale;
    }
}
