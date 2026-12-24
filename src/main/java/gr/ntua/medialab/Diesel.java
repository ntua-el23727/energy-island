package gr.ntua.medialab;

// The diesel plant, there is only one on each island
public class Diesel extends Unit {
    private double pmin;  // kW, it can't run lower than this
    private double pmax;  // kW, the most it can give
    private double fuel;  // euro per kWh
    private double co2;   // kg CO2 per kWh
    private double start; // euro, every time we turn it on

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

    public void setPmin(double pmin) {
        this.pmin = pmin;
    }

    public double getPmax() {
        return pmax;
    }

    public void setPmax(double pmax) {
        this.pmax = pmax;
    }

    public double getFuel() {
        return fuel;
    }

    public void setFuel(double fuel) {
        this.fuel = fuel;
    }

    public double getCo2() {
        return co2;
    }

    public void setCo2(double co2) {
        this.co2 = co2;
    }

    public double getStart() {
        return start;
    }

    public void setStart(double start) {
        this.start = start;
    }
}
