package gr.ntua.medialab;

// A village, a hotel etc. Anything that needs power
public class Load extends Unit {
    private String category; // tells us which csv column to read, e.g. "village"
    private double scale; // how big it is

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

    public void setCategory(String category) {
        this.category = category;
    }

    public double getScale() {
        return scale;
    }

    public void setScale(double scale) {
        this.scale = scale;
    }
}
