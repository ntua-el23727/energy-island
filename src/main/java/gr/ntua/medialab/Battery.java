package gr.ntua.medialab;

/** A battery from the catalog. Its current level is not here: it belongs to the simulation. */
public class Battery extends Unit {
    private final double size;   // kWh
    private final double pmax;   // kW, for charging and discharging
    private final double eff;    // charging efficiency, 0 to 1
    private final double socMin; // lowest level, as a fraction of size
    private final double socMax; // highest level, as a fraction of size

    public Battery(String id, double capex, double life, double size, double pmax, double eff,
                   double socMin, double socMax) {
        super(id, capex, life);
        this.size = size;
        this.pmax = pmax;
        this.eff = eff;
        this.socMin = socMin;
        this.socMax = socMax;
    }

    public double getSize() {
        return size;
    }

    public double getPmax() {
        return pmax;
    }

    public double getEff() {
        return eff;
    }

    public double getSocMin() {
        return socMin;
    }

    public double getSocMax() {
        return socMax;
    }
}
