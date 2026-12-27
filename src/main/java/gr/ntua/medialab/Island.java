package gr.ntua.medialab;

import java.util.ArrayList;
import java.util.List;

// Everything we load from a scenario folder
public class Island {
    private final String id; // name of the folder, e.g. "a"
    private final String name;
    private double budget;
    private final IslandMap map;
    private final List<Unit> units;   // diesel and loads
    private final List<Site> sites;   // keep the order! batteries are used in this order
    private final List<Unit> catalog; // what we can buy
    private final List<Day> days;

    public Island(String id, String name, double budget, IslandMap map, List<Unit> units,
                  List<Site> sites, List<Unit> catalog, List<Day> days) {
        this.id = id;
        this.name = name;
        this.budget = budget;
        this.map = map;
        this.units = units;
        this.sites = sites;
        this.catalog = catalog;
        this.days = days;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getBudget() {
        return budget;
    }

    public void setBudget(double budget) {
        this.budget = budget;
    }

    public IslandMap getMap() {
        return map;
    }

    public List<Unit> getUnits() {
        return units;
    }

    public List<Site> getSites() {
        return sites;
    }

    public List<Unit> getCatalog() {
        return catalog;
    }

    public List<Day> getDays() {
        return days;
    }

    // null if there is no diesel, but then the Validator does not accept the island
    public Diesel getDiesel() {
        for (Unit unit : units) {
            if (unit instanceof Diesel) {
                return (Diesel) unit;
            }
        }
        return null;
    }

    public List<Load> getLoads() {
        List<Load> loads = new ArrayList<>();
        for (Unit unit : units) {
            if (unit instanceof Load) {
                loads.add((Load) unit);
            }
        }
        return loads;
    }

    // null if there is no unit in this cell
    public Unit getUnitAt(int x, int y) {
        for (Unit unit : units) {
            if (unit.getX() == x && unit.getY() == y) {
                return unit;
            }
        }
        return null;
    }

    // null if there is no site in this cell
    public Site getSiteAt(int x, int y) {
        for (Site site : sites) {
            if (site.getX() == x && site.getY() == y) {
                return site;
            }
        }
        return null;
    }
}
