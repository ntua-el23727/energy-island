package gr.ntua.medialab;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Checks the rules of the guide on an island that is already in memory.
// It doesn't read any files, so the editor can use it too.
public class Validator {
    private static final String ISLAND_FILE = "island.json";
    private static final String CATALOG_FILE = "catalog.json";
    private static final String WEIGHTS_FILE = "days/weights.json";

    private List<ValidationError> errors;
    private List<String> usedIds;
    private Map<String, String> usedCells; // e.g. "(3, 5)" -> the id of what is there

    // gives back an empty list if everything is fine
    public List<ValidationError> checkIsland(Island island) {
        errors = new ArrayList<>();
        usedIds = new ArrayList<>();
        usedCells = new HashMap<>();

        checkSymbols(island.getMap());
        checkNotNegative(ISLAND_FILE, "", "budget", island.getBudget());
        checkDieselCount(island);
        for (Unit unit : island.getUnits()) {
            checkUnit(unit, island);
        }
        for (Site site : island.getSites()) {
            checkSite(site, island);
        }
        checkCatalog(island.getCatalog());
        checkDays(island);
        return errors;
    }

    private void addError(String file, String element, String message) {
        errors.add(new ValidationError(file, element, message));
    }

    private void checkSymbols(IslandMap map) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                char symbol = map.getTerrain(x, y);
                if (!isKnownSymbol(symbol)) {
                    addError(ISLAND_FILE, "map", "Άγνωστο σύμβολο «" + symbol + "» στη γραμμή y=" + y + ", στήλη x=" + x + ".");
                    break; // one message for each row is enough
                }
            }
        }
    }

    private boolean isKnownSymbol(char symbol) {
        return symbol == IslandMap.SEA || symbol == IslandMap.LAND
                || symbol == IslandMap.MOUNTAIN || symbol == IslandMap.VILLAGE;
    }

    private void checkDieselCount(Island island) {
        int count = 0;
        for (Unit unit : island.getUnits()) {
            if (unit instanceof Diesel) {
                count++;
            }
        }
        if (count != 1) {
            addError(ISLAND_FILE, "units", "Πρέπει να υπάρχει ακριβώς ένα ντιζελοστάσιο, αλλά υπάρχουν " + count + ".");
        }
    }

    private void checkUnit(Unit unit, Island island) {
        checkId(unit.getId());
        if (unit instanceof Diesel) {
            checkPlace(unit.getId(), unit.getX(), unit.getY(), false, island.getMap());
            checkDiesel((Diesel) unit);
        } else if (unit instanceof Load) {
            checkPlace(unit.getId(), unit.getX(), unit.getY(), true, island.getMap());
            checkLoad((Load) unit, island.getDays());
        }
    }

    private void checkSite(Site site, Island island) {
        checkId(site.getId());
        checkPlace(site.getId(), site.getX(), site.getY(), false, island.getMap());

        if (site.getAllowed().isEmpty()) {
            addError(ISLAND_FILE, site.getId(), "Το «allowed» είναι κενό.");
        }
        for (String type : site.getAllowed()) {
            if (!type.equals("PV") && !type.equals("WIND") && !type.equals("BATTERY")) {
                addError(ISLAND_FILE, site.getId(), "Άγνωστος τύπος «" + type + "» στο «allowed».");
            }
        }
    }

    // units and sites can't have the same id
    private void checkId(String id) {
        if (usedIds.contains(id)) {
            addError(ISLAND_FILE, id, "Το id υπάρχει δύο φορές.");
        }
        usedIds.add(id);
    }

    // loads go only in a village, everything else goes only outside
    private void checkPlace(String id, int x, int y, boolean mustBeInVillage, IslandMap map) {
        String cell = "(" + x + ", " + y + ")";
        if (!map.isInside(x, y)) {
            addError(ISLAND_FILE, id, "Η θέση " + cell + " είναι έξω από τον χάρτη.");
            return;
        }

        char terrain = map.getTerrain(x, y);
        if (terrain == IslandMap.SEA) {
            addError(ISLAND_FILE, id, "Βρίσκεται στη θάλασσα, στο κελί " + cell + ".");
        } else if (mustBeInVillage && terrain != IslandMap.VILLAGE) {
            addError(ISLAND_FILE, id, "Το φορτίο πρέπει να είναι σε οικισμό (H), όχι στο κελί " + cell + ".");
        } else if (!mustBeInVillage && terrain == IslandMap.VILLAGE) {
            addError(ISLAND_FILE, id, "Δεν μπορεί να είναι σε οικισμό (H), στο κελί " + cell + ".");
        }

        if (usedCells.containsKey(cell)) {
            addError(ISLAND_FILE, id, "Είναι στο ίδιο κελί " + cell + " με το " + usedCells.get(cell) + ".");
        } else {
            usedCells.put(cell, id);
        }
    }

    private void checkDiesel(Diesel diesel) {
        String id = diesel.getId();
        checkNotNegative(ISLAND_FILE, id, "pmin", diesel.getPmin());
        checkPositive(ISLAND_FILE, id, "pmax", diesel.getPmax());
        checkNotNegative(ISLAND_FILE, id, "fuel", diesel.getFuel());
        checkNotNegative(ISLAND_FILE, id, "co2", diesel.getCo2());
        checkNotNegative(ISLAND_FILE, id, "start", diesel.getStart());
        if (diesel.getPmin() > diesel.getPmax()) {
            addError(ISLAND_FILE, id, "Το «pmin» είναι μεγαλύτερο από το «pmax».");
        }
    }

    private void checkLoad(Load load, List<Day> days) {
        checkPositive(ISLAND_FILE, load.getId(), "scale", load.getScale());
        for (Day day : days) {
            if (!day.getCategories().contains(load.getCategory())) {
                addError(ISLAND_FILE, load.getId(), "Η κατηγορία «" + load.getCategory()
                        + "» δεν υπάρχει στο αρχείο days/" + day.getFileName() + ".");
            }
        }
    }

    private void checkCatalog(List<Unit> catalog) {
        List<String> catalogIds = new ArrayList<>();
        for (Unit item : catalog) {
            String id = item.getId();
            if (catalogIds.contains(id)) {
                addError(CATALOG_FILE, id, "Το id υπάρχει δύο φορές.");
            }
            catalogIds.add(id);

            checkNotNegative(CATALOG_FILE, id, "capex", item.getCapex());
            checkPositive(CATALOG_FILE, id, "life", item.getLife());
            if (item instanceof Solar) {
                Solar solar = (Solar) item;
                checkPositive(CATALOG_FILE, id, "size", solar.getSize());
            } else if (item instanceof Wind) {
                checkWind((Wind) item);
            } else if (item instanceof Battery) {
                checkBattery((Battery) item);
            }
        }
    }

    private void checkWind(Wind wind) {
        String id = wind.getId();
        checkPositive(CATALOG_FILE, id, "size", wind.getSize());
        checkNotNegative(CATALOG_FILE, id, "cutin", wind.getCutin());
        if (wind.getCutin() >= wind.getRated()) {
            addError(CATALOG_FILE, id, "Το «cutin» πρέπει να είναι μικρότερο από το «rated».");
        }
        if (wind.getRated() >= wind.getCutout()) {
            addError(CATALOG_FILE, id, "Το «rated» πρέπει να είναι μικρότερο από το «cutout».");
        }
    }

    private void checkBattery(Battery battery) {
        String id = battery.getId();
        checkPositive(CATALOG_FILE, id, "size", battery.getSize());
        checkPositive(CATALOG_FILE, id, "pmax", battery.getPmax());
        checkPositive(CATALOG_FILE, id, "eff", battery.getEff());
        if (battery.getEff() > 1) {
            addError(CATALOG_FILE, id, "Το πεδίο «eff» δεν μπορεί να είναι πάνω από 1.");
        }
        checkNotNegative(CATALOG_FILE, id, "soc_min", battery.getSocMin());
        if (battery.getSocMin() >= battery.getSocMax()) {
            addError(CATALOG_FILE, id, "Το «soc_min» πρέπει να είναι μικρότερο από το «soc_max».");
        }
        if (battery.getSocMax() > 1) {
            addError(CATALOG_FILE, id, "Το πεδίο «soc_max» δεν μπορεί να είναι πάνω από 1.");
        }
    }

    private void checkDays(Island island) {
        int totalWeight = 0;
        for (Day day : island.getDays()) {
            checkPositive(WEIGHTS_FILE, "", day.getFileName(), day.getWeight());
            totalWeight += day.getWeight();
            checkDayValues(day, island.getLoads());
        }
        if (totalWeight != 365) {
            addError(WEIGHTS_FILE, "", "Τα βάρη έχουν άθροισμα " + totalWeight + ", αλλά πρέπει να έχουν 365.");
        }
    }

    private void checkDayValues(Day day, List<Load> loads) {
        String file = "days/" + day.getFileName();
        for (int hour = 0; hour < 24; hour++) {
            String element = "ώρα " + hour;
            checkNotNegative(file, element, "solar", day.getSolar(hour));
            if (day.getSolar(hour) > 1) {
                addError(file, element, "Το πεδίο «solar» δεν μπορεί να είναι πάνω από 1.");
            }
            checkNotNegative(file, element, "wind_ms", day.getWind(hour));
        }

        // only the categories that we use, and each one once even if two loads have it
        List<String> checked = new ArrayList<>();
        for (Load load : loads) {
            String category = load.getCategory();
            if (checked.contains(category) || !day.getCategories().contains(category)) {
                continue;
            }
            checked.add(category);
            for (int hour = 0; hour < 24; hour++) {
                checkNotNegative(file, "ώρα " + hour, category, day.getDemand(category, hour));
            }
        }
    }

    private void checkNotNegative(String file, String element, String field, double value) {
        if (value < 0) {
            addError(file, element, "Το πεδίο «" + field + "» δεν μπορεί να είναι αρνητικό.");
        }
    }

    private void checkPositive(String file, String element, String field, double value) {
        if (value <= 0) {
            addError(file, element, "Το πεδίο «" + field + "» πρέπει να είναι μεγαλύτερο από 0.");
        }
    }
}
