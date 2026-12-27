package gr.ntua.medialab;

import java.util.HashMap;
import java.util.Map;

// What we decided to build on each site
public class Plan {
    private final Map<String, Unit> units = new HashMap<>(); // site id -> what we build there

    public void build(String siteId, Unit unit) {
        units.put(siteId, unit);
    }

    public void remove(String siteId) {
        units.remove(siteId);
    }

    // null means the site is empty
    public Unit getUnit(String siteId) {
        return units.get(siteId);
    }

    // total cost of everything we build, in euro
    public double getCapex() {
        double total = 0;
        for (Unit unit : units.values()) {
            total += unit.getCapex();
        }
        return total;
    }
}
