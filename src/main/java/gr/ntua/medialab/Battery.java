package gr.ntua.medialab;

// We don't keep the current charge here, because the same battery can be on two sites.
// The simulator keeps track of it.
public class Battery extends Unit {
    private final double size;   // kWh
    private final double pmax;   // kW, same limit for charging and discharging
    private final double eff;    // 0-1, how much of the energy is really stored when charging
    private final double socMin; // 0-1, we can't empty it more than this
    private final double socMax; // 0-1, we can't fill it more than this

    public Battery(String id, double capex, double life, double size, double pmax, double eff,
                   double socMin, double socMax) {
        super(id, capex, life);
        this.size = size;
        this.pmax = pmax;
        this.eff = eff;
        this.socMin = socMin;
        this.socMax = socMax;
    }

    @Override
    public String getType() {
        return "BATTERY";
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
