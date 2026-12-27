package gr.ntua.medialab;

// The diesel plant, there is only one on each island
public class Diesel extends Unit {
    private final double pmin;  // kW, it can't run lower than this
    private final double pmax;  // kW, the most it can give
    private final double fuel;  // euro per kWh
    private final double co2;   // kg CO2 per kWh
    private final double start; // euro, every time we turn it on

    public Diesel(String id, int x, int y, double pmin, double pmax, double fuel, double co2, double start) {
        super(id, x, y);
        this.pmin = pmin;
        this.pmax = pmax;
        this.fuel = fuel;
        this.co2 = co2;
        this.start = start;
    }

    @Override
    public String getType() {
        return "DIESEL";
    }

    public double getPmin() {
        return pmin;
    }

    public double getPmax() {
        return pmax;
    }

    public double getFuel() {
        return fuel;
    }

    public double getCo2() {
        return co2;
    }

    public double getStart() {
        return start;
    }
}
