package gr.ntua.medialab;

/** A solar park from the catalog. */
public class Solar extends Unit {
    private final double size; // kW

    public Solar(String id, double capex, double life, double size) {
        super(id, capex, life);
        this.size = size;
    }

    public double getSize() {
        return size;
    }
}
