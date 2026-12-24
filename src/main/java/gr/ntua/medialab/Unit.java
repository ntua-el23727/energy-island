package gr.ntua.medialab;

// Diesel, Load, Solar, Wind and Battery all extend this class
public abstract class Unit {
    private final String id;
    private int x;
    private int y;
    private final double capex;
    private final double life;

    // for diesel and loads: they are already on the island, so we don't pay for them
    protected Unit(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.capex = 0;
        this.life = 1; // we don't really need it here, but 0 would break capex / life
    }

    // for the things we can buy: no position yet, we get it from the site we build them on
    protected Unit(String id, double capex, double life) {
        this.id = id;
        this.x = -1;
        this.y = -1;
        this.capex = capex;
        this.life = life;
    }

    // same words as in the json files: DIESEL, LOAD, PV, WIND, BATTERY
    public abstract String getType();

    public String getId() {
        return id;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public double getCapex() {
        return capex;
    }

    public double getLife() {
        return life;
    }
}
