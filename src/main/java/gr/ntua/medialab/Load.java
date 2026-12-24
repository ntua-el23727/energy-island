package gr.ntua.medialab;

/** Something that needs energy, such as a village or a hotel. */
public class Load extends Unit {
    private String category; // the name of its demand column in the CSV files
    private double scale;

    public Load(String id, int x, int y, String category, double scale) {
        super(id, x, y);
        this.category = category;
        this.scale = scale;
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
