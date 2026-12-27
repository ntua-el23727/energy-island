package gr.ntua.medialab;

// Wind turbine
public class Wind extends Unit {
    private final double size;   // kW
    private final double cutin;  // m/s, below this it gives nothing
    private final double rated;  // m/s, from here it works at full power
    private final double cutout; // m/s, too windy, it stops

    public Wind(String id, double capex, double life, double size, double cutin, double rated, double cutout) {
        super(id, capex, life);
        this.size = size;
        this.cutin = cutin;
        this.rated = rated;
        this.cutout = cutout;
    }

    @Override
    public String getType() {
        return "WIND";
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
