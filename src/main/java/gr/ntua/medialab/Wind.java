package gr.ntua.medialab;

/** A wind turbine from the catalog. */
public class Wind extends Unit {
    private final double size;   // kW
    private final double cutin;  // m/s, starts to produce
    private final double rated;  // m/s, reaches full power
    private final double cutout; // m/s, stops for safety

    public Wind(String id, double capex, double life, double size, double cutin, double rated, double cutout) {
        super(id, capex, life);
        this.size = size;
        this.cutin = cutin;
        this.rated = rated;
        this.cutout = cutout;
    }

    public double getSize() {
        return size;
    }

    public double getCutin() {
        return cutin;
    }

    public double getRated() {
        return rated;
    }

    public double getCutout() {
        return cutout;
    }
}
