package gr.ntua.medialab;

/** What all five kinds of unit have in common. */
public abstract class Unit {
    private final String id;
    private int x;
    private int y;
    private final double capex;
    private final double life;

    /** For units that already exist on the island (diesel, load). They cost nothing to build. */
    protected Unit(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.capex = 0;
        this.life = 1; // not used, but never 0 because we divide capex by life
    }

    /** For catalog units (solar, wind, battery). They have no position: it comes from the site. */
    protected Unit(String id, double capex, double life) {
        this.id = id;
        this.x = -1;
        this.y = -1;
        this.capex = capex;
        this.life = life;
    }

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
