package gr.ntua.medialab;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Reads the scenario files and turns them into our objects, and saves the island
public class FileHandler {
    private static final Path SCENARIOS = Path.of("src", "main", "resources", "medialab", "scenarios");

    private static final String ISLAND_FILE = "island.json";
    private static final String CATALOG_FILE = "catalog.json";
    private static final String WEIGHTS_FILE = "days/weights.json";

    private final ObjectMapper mapper = new ObjectMapper();
    private List<ValidationError> errors = new ArrayList<>(); // what was wrong in the last loading or saving

    public FileHandler() {
        // without this, Jackson doesn't complain about extra text after the end of the JSON
        mapper.enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    }

    public List<ValidationError> getErrors() {
        return errors;
    }

    // the names of all the scenario folders, in alphabetical order
    public List<String> listScenarios() {
        List<String> names = new ArrayList<>();
        File[] files = SCENARIOS.toFile().listFiles();
        if (files == null) { // the scenarios folder doesn't exist
            return names;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                names.add(file.getName());
            }
        }
        Collections.sort(names);
        return names;
    }

    // id is the name of the scenario folder, e.g. "a"
    // gives back null if there are mistakes in the files, then getErrors() has all of them
    public Island loadScenario(String id) {
        errors = new ArrayList<>();
        Path folder = SCENARIOS.resolve(id);

        JsonNode islandFile = readJson(folder, ISLAND_FILE);
        JsonNode catalogFile = readJson(folder, CATALOG_FILE);
        JsonNode weightsFile = readJson(folder, WEIGHTS_FILE);
        if (islandFile == null || catalogFile == null || weightsFile == null) {
            return null;
        }

        String name = readText(ISLAND_FILE, "", islandFile, "name");
        double budget = readNumber(ISLAND_FILE, "", islandFile, "budget");
        int width = readInteger(ISLAND_FILE, "", islandFile, "width");
        int height = readInteger(ISLAND_FILE, "", islandFile, "height");
        IslandMap map = readMap(readList(ISLAND_FILE, "", islandFile, "map"), width, height);
        List<Unit> units = readUnits(readList(ISLAND_FILE, "", islandFile, "units"));
        List<Site> sites = readSites(readList(ISLAND_FILE, "", islandFile, "sites"));
        List<Unit> catalog = readCatalog(readList(CATALOG_FILE, "", catalogFile, "items"));
        List<Day> days = readDays(folder.resolve("days"), weightsFile, getCategories(units));

        if (!errors.isEmpty()) {
            return null;
        }

        // we could read everything, now check the rules
        Island island = new Island(id, name, budget, map, units, sites, catalog, days);
        Validator validator = new Validator();
        errors = validator.checkIsland(island);
        if (!errors.isEmpty()) {
            return null;
        }
        return island;
    }

    // writes the island in its island.json, the catalog and the days never change
    // gives back false if it can't, then getErrors() says why
    public boolean saveIsland(Island island) {
        errors = new ArrayList<>();
        IslandMap map = island.getMap();

        ObjectNode root = mapper.createObjectNode();
        root.put("name", island.getName());
        root.put("width", map.getWidth());
        root.put("height", map.getHeight());
        root.put("budget", island.getBudget());
        writeMap(root.putArray("map"), map);
        writeUnits(root.putArray("units"), island.getUnits());
        writeSites(root.putArray("sites"), island.getSites());

        // each row of the map in its own line, or else we can't read the map in the file
        DefaultPrettyPrinter printer = new DefaultPrettyPrinter();
        printer.indentArraysWith(DefaultIndenter.SYSTEM_LINEFEED_INSTANCE);
        try {
            String text = mapper.writer(printer).writeValueAsString(root);
            Files.writeString(SCENARIOS.resolve(island.getId()).resolve(ISLAND_FILE), text); // always in UTF-8
            return true;
        } catch (IOException e) {
            addError(ISLAND_FILE, "", "Το αρχείο δεν γράφεται.");
            return false;
        }
    }

    // Makes a new scenario with an empty island. The catalog and the days are copied from the scenario sourceId.
    // Gives back false if it can't, then getErrors() says why
    public boolean createScenario(String name, int width, int height, double budget, String sourceId) {
        Island source = loadScenario(sourceId);
        if (source == null) { // we don't copy from a scenario with mistakes
            return false;
        }
        Path oldFolder = SCENARIOS.resolve(sourceId);
        Path newFolder = SCENARIOS.resolve(name);
        if (Files.exists(newFolder)) {
            addError(name, "", "Υπάρχει ήδη σενάριο με αυτό το όνομα.");
            return false;
        }

        try {
            Files.createDirectories(newFolder.resolve("days"));
            Files.copy(oldFolder.resolve(CATALOG_FILE), newFolder.resolve(CATALOG_FILE));
            Files.copy(oldFolder.resolve(WEIGHTS_FILE), newFolder.resolve(WEIGHTS_FILE));
            for (Day day : source.getDays()) {
                String dayFile = "days/" + day.getFileName();
                Files.copy(oldFolder.resolve(dayFile), newFolder.resolve(dayFile));
            }
        } catch (IOException e) {
            addError(name, "", "Ο φάκελος δεν γράφεται.");
            return false;
        }

        List<String> rows = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            rows.add(".".repeat(width)); // all land, the user paints the rest
        }
        // every island needs a diesel, so we start with the same one in the corner
        Diesel old = source.getDiesel();
        List<Unit> units = new ArrayList<>();
        units.add(new Diesel("d1", 0, 0, old.getPmin(), old.getPmax(), old.getFuel(), old.getCo2(), old.getStart()));

        Island island = new Island(name, name, budget, new IslandMap(rows), units,
                new ArrayList<>(), source.getCatalog(), source.getDays());
        return saveIsland(island);
    }

    private void writeMap(ArrayNode rows, IslandMap map) {
        for (int y = 0; y < map.getHeight(); y++) {
            String row = "";
            for (int x = 0; x < map.getWidth(); x++) {
                row = row + map.getTerrain(x, y);
            }
            rows.add(row);
        }
    }

    private void writeUnits(ArrayNode unitNodes, List<Unit> units) {
        for (Unit unit : units) {
            ObjectNode node = unitNodes.addObject();
            node.put("id", unit.getId());
            node.put("type", unit.getType());
            node.put("x", unit.getX());
            node.put("y", unit.getY());
            if (unit instanceof Diesel) {
                Diesel diesel = (Diesel) unit;
                node.put("pmin", diesel.getPmin());
                node.put("pmax", diesel.getPmax());
                node.put("fuel", diesel.getFuel());
                node.put("co2", diesel.getCo2());
                node.put("start", diesel.getStart());
            } else if (unit instanceof Load) {
                Load load = (Load) unit;
                node.put("category", load.getCategory());
                node.put("scale", load.getScale());
            }
        }
    }

    // same order as in the list, because the batteries are used in this order
    private void writeSites(ArrayNode siteNodes, List<Site> sites) {
        for (Site site : sites) {
            ObjectNode node = siteNodes.addObject();
            node.put("id", site.getId());
            node.put("x", site.getX());
            node.put("y", site.getY());
            ArrayNode allowed = node.putArray("allowed");
            for (String type : site.getAllowed()) {
                allowed.add(type);
            }
        }
    }

    // reads a whole JSON file, gives back null if it can't
    private JsonNode readJson(Path folder, String fileName) {
        File file = folder.resolve(fileName).toFile();
        if (!file.exists()) {
            addError(fileName, "", "Το αρχείο λείπει.");
            return null;
        }
        try {
            JsonNode root = mapper.readTree(file);
            if (!root.isObject()) { // e.g. an empty file
                addError(fileName, "", "Το αρχείο πρέπει να περιέχει ένα αντικείμενο JSON { }.");
                return null;
            }
            return root;
        } catch (JsonProcessingException e) {
            int line = e.getLocation().getLineNr();
            addError(fileName, "", "Το JSON δεν είναι σωστό, κοντά στη γραμμή " + line + ".");
            return null;
        } catch (IOException e) {
            addError(fileName, "", "Το αρχείο δεν διαβάζεται.");
            return null;
        }
    }

    private void addError(String file, String element, String message) {
        errors.add(new ValidationError(file, element, message));
    }

    // The next four read one field. If it's missing or has the wrong type they add an error
    // and give back an empty value, so that we go on and find the other mistakes too.

    private String readText(String file, String element, JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null) {
            addError(file, element, "Λείπει το πεδίο «" + field + "».");
            return null;
        }
        if (!value.isTextual()) {
            addError(file, element, "Το πεδίο «" + field + "» πρέπει να είναι κείμενο.");
            return null;
        }
        return value.asText();
    }

    // careful: we check the type first, because asDouble() turns "abc" into 0 without an error
    private double readNumber(String file, String element, JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null) {
            addError(file, element, "Λείπει το πεδίο «" + field + "».");
            return 0;
        }
        // something like 1e999 is too big for a double and becomes infinity
        if (!value.isNumber() || Double.isInfinite(value.asDouble())) {
            addError(file, element, "Το πεδίο «" + field + "» πρέπει να είναι αριθμός.");
            return 0;
        }
        return value.asDouble();
    }

    private int readInteger(String file, String element, JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null) {
            addError(file, element, "Λείπει το πεδίο «" + field + "».");
            return 0;
        }
        if (!value.isInt()) {
            addError(file, element, "Το πεδίο «" + field + "» πρέπει να είναι ακέραιος αριθμός.");
            return 0;
        }
        return value.asInt();
    }

    private JsonNode readList(String file, String element, JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null) {
            addError(file, element, "Λείπει το πεδίο «" + field + "».");
            return mapper.createArrayNode();
        }
        if (!value.isArray()) {
            addError(file, element, "Το πεδίο «" + field + "» πρέπει να είναι πίνακας [ ].");
            return mapper.createArrayNode();
        }
        return value;
    }

    // If there is no id we use the position, e.g. "units 2", so that the messages can say where the mistake is
    private String readId(String file, String list, int position, JsonNode node) {
        String element = list + " " + position;
        String id = readText(file, element, node, "id");
        if (id == null) {
            return element;
        }
        return id;
    }

    private IslandMap readMap(JsonNode rowNodes, int width, int height) {
        List<String> rows = new ArrayList<>();
        for (JsonNode rowNode : rowNodes) {
            if (!rowNode.isTextual()) {
                addError(ISLAND_FILE, "map", "Κάθε γραμμή του χάρτη πρέπει να είναι κείμενο.");
            }
            rows.add(rowNode.asText());
        }
        checkMapSize(rows, width, height);
        return new IslandMap(rows);
    }

    // this is here and not in Validator, because IslandMap doesn't keep the width and height of the file
    private void checkMapSize(List<String> rows, int width, int height) {
        if (width <= 0 || height <= 0) {
            addError(ISLAND_FILE, "", "Τα «width» και «height» πρέπει να είναι μεγαλύτερα από 0.");
            return;
        }
        if (rows.size() != height) {
            addError(ISLAND_FILE, "map", "Ο χάρτης έχει " + rows.size() + " γραμμές, αλλά το «height» είναι " + height + ".");
        }
        for (int y = 0; y < rows.size(); y++) {
            int length = rows.get(y).length();
            if (length != width) {
                addError(ISLAND_FILE, "map", "Η γραμμή y=" + y + " έχει " + length
                        + " χαρακτήρες, αλλά το «width» είναι " + width + ".");
            }
        }
    }

    private List<Unit> readUnits(JsonNode unitNodes) {
        List<Unit> units = new ArrayList<>();
        int position = 0;
        for (JsonNode node : unitNodes) {
            position++;
            String id = readId(ISLAND_FILE, "units", position, node);
            String type = readText(ISLAND_FILE, id, node, "type");
            if (type == null) {
                continue; // we can't know which fields it needs
            }
            if (type.equals("DIESEL")) {
                units.add(readDiesel(id, node));
            } else if (type.equals("LOAD")) {
                units.add(readLoad(id, node));
            } else {
                addError(ISLAND_FILE, id, "Άγνωστος τύπος «" + type + "». Επιτρέπονται: DIESEL, LOAD.");
            }
        }
        return units;
    }

    private Diesel readDiesel(String id, JsonNode node) {
        int x = readInteger(ISLAND_FILE, id, node, "x");
        int y = readInteger(ISLAND_FILE, id, node, "y");
        double pmin = readNumber(ISLAND_FILE, id, node, "pmin");
        double pmax = readNumber(ISLAND_FILE, id, node, "pmax");
        double fuel = readNumber(ISLAND_FILE, id, node, "fuel");
        double co2 = readNumber(ISLAND_FILE, id, node, "co2");
        double start = readNumber(ISLAND_FILE, id, node, "start");
        return new Diesel(id, x, y, pmin, pmax, fuel, co2, start);
    }

    private Load readLoad(String id, JsonNode node) {
        int x = readInteger(ISLAND_FILE, id, node, "x");
        int y = readInteger(ISLAND_FILE, id, node, "y");
        String category = readText(ISLAND_FILE, id, node, "category");
        double scale = readNumber(ISLAND_FILE, id, node, "scale");
        return new Load(id, x, y, category, scale);
    }

    private List<Site> readSites(JsonNode siteNodes) {
        List<Site> sites = new ArrayList<>();
        int position = 0;
        for (JsonNode node : siteNodes) {
            position++;
            String id = readId(ISLAND_FILE, "sites", position, node);
            int x = readInteger(ISLAND_FILE, id, node, "x");
            int y = readInteger(ISLAND_FILE, id, node, "y");
            List<String> allowed = new ArrayList<>();
            for (JsonNode typeNode : readList(ISLAND_FILE, id, node, "allowed")) {
                if (!typeNode.isTextual()) {
                    addError(ISLAND_FILE, id, "Το πεδίο «allowed» πρέπει να έχει μόνο κείμενα.");
                }
                allowed.add(typeNode.asText());
            }
            sites.add(new Site(id, x, y, allowed));
        }
        return sites;
    }

    private List<Unit> readCatalog(JsonNode itemNodes) {
        List<Unit> catalog = new ArrayList<>();
        int position = 0;
        for (JsonNode node : itemNodes) {
            position++;
            String id = readId(CATALOG_FILE, "items", position, node);
            String type = readText(CATALOG_FILE, id, node, "type");
            if (type == null) {
                continue; // we can't know which fields it needs
            }
            if (type.equals("PV")) {
                catalog.add(readSolar(id, node));
            } else if (type.equals("WIND")) {
                catalog.add(readWind(id, node));
            } else if (type.equals("BATTERY")) {
                catalog.add(readBattery(id, node));
            } else {
                addError(CATALOG_FILE, id, "Άγνωστος τύπος «" + type + "». Επιτρέπονται: PV, WIND, BATTERY.");
            }
        }
        return catalog;
    }

    private Solar readSolar(String id, JsonNode node) {
        double capex = readNumber(CATALOG_FILE, id, node, "capex");
        double life = readNumber(CATALOG_FILE, id, node, "life");
        double size = readNumber(CATALOG_FILE, id, node, "size");
        return new Solar(id, capex, life, size);
    }

    private Wind readWind(String id, JsonNode node) {
        double capex = readNumber(CATALOG_FILE, id, node, "capex");
        double life = readNumber(CATALOG_FILE, id, node, "life");
        double size = readNumber(CATALOG_FILE, id, node, "size");
        double cutin = readNumber(CATALOG_FILE, id, node, "cutin");
        double rated = readNumber(CATALOG_FILE, id, node, "rated");
        double cutout = readNumber(CATALOG_FILE, id, node, "cutout");
        return new Wind(id, capex, life, size, cutin, rated, cutout);
    }

    private Battery readBattery(String id, JsonNode node) {
        double capex = readNumber(CATALOG_FILE, id, node, "capex");
        double life = readNumber(CATALOG_FILE, id, node, "life");
        double size = readNumber(CATALOG_FILE, id, node, "size");
        double pmax = readNumber(CATALOG_FILE, id, node, "pmax");
        double eff = readNumber(CATALOG_FILE, id, node, "eff");
        double socMin = readNumber(CATALOG_FILE, id, node, "soc_min");
        double socMax = readNumber(CATALOG_FILE, id, node, "soc_max");
        return new Battery(id, capex, life, size, pmax, eff, socMin, socMax);
    }

    // we read only the csv files that are in weights.json, the guide says to ignore the rest
    private List<Day> readDays(Path daysFolder, JsonNode weightsFile, List<String> categories) {
        List<Day> days = new ArrayList<>();
        JsonNode weights = weightsFile.get("weights");
        if (weights == null) {
            addError(WEIGHTS_FILE, "", "Λείπει το πεδίο «weights».");
            return days;
        }
        if (!weights.isObject()) {
            addError(WEIGHTS_FILE, "", "Το πεδίο «weights» πρέπει να είναι αντικείμενο { }.");
            return days;
        }
        for (Map.Entry<String, JsonNode> entry : weights.properties()) {
            String fileName = entry.getKey();
            int weight = readInteger(WEIGHTS_FILE, "", weights, fileName);
            Day day = readDay(daysFolder, fileName, weight, categories);
            if (day != null) {
                days.add(day);
            }
        }
        return days;
    }

    // the categories that the loads of this island use
    private List<String> getCategories(List<Unit> units) {
        List<String> categories = new ArrayList<>();
        for (Unit unit : units) {
            if (unit instanceof Load) {
                Load load = (Load) unit;
                categories.add(load.getCategory());
            }
        }
        return categories;
    }

    // gives back null if the file is so wrong that we can't read its columns
    private Day readDay(Path daysFolder, String fileName, int weight, List<String> categories) {
        String file = "days/" + fileName; // the name we show in the messages
        List<String> lines = readLines(new File(daysFolder.toFile(), fileName), file);
        if (lines == null) {
            return null;
        }

        // the columns can be in any order, so we go by their names
        String[] header = splitLine(lines.get(0));
        int hourColumn = findColumn(file, header, "hour");
        int solarColumn = findColumn(file, header, "solar");
        int windColumn = findColumn(file, header, "wind_ms");
        if (hourColumn == -1 || solarColumn == -1 || windColumn == -1) {
            return null;
        }
        if (!checkLines(file, lines, header.length, hourColumn)) {
            return null;
        }

        double[] solar = readColumn(file, lines, solarColumn, "solar", true);
        double[] wind = readColumn(file, lines, windColumn, "wind_ms", true);

        // every other column is a load category
        Map<String, double[]> demand = new LinkedHashMap<>();
        for (int column = 0; column < header.length; column++) {
            if (column == hourColumn || column == solarColumn || column == windColumn) {
                continue;
            }
            String name = header[column];
            // the guide says to ignore the columns that no load uses, so no errors for them
            boolean isUsed = categories.contains(name);
            double[] values = readColumn(file, lines, column, name, isUsed);
            if (values != null) {
                demand.put(name, values);
            }
        }
        return new Day(fileName, weight, solar, wind, demand);
    }

    private List<String> readLines(File csvFile, String file) {
        if (!csvFile.isFile()) {
            addError(file, "", "Το αρχείο υπάρχει στο weights.json, αλλά λείπει από τον φάκελο days.");
            return null;
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(csvFile.toPath());
        } catch (IOException e) {
            addError(file, "", "Το αρχείο δεν διαβάζεται.");
            return null;
        }
        // empty lines at the end are not a mistake
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isBlank()) {
            lines.remove(lines.size() - 1);
        }
        if (lines.isEmpty()) {
            addError(file, "", "Το αρχείο είναι κενό.");
            return null;
        }
        return lines;
    }

    private String[] splitLine(String line) {
        String[] cells = line.split(",", -1); // -1 or else Java throws away the empty cells at the end
        for (int i = 0; i < cells.length; i++) {
            cells[i] = cells[i].trim();
        }
        return cells;
    }

    // gives back -1 if the column doesn't exist
    private int findColumn(String file, String[] header, String name) {
        for (int column = 0; column < header.length; column++) {
            if (header[column].equals(name)) {
                return column;
            }
        }
        addError(file, "γραμμή 1", "Λείπει η στήλη «" + name + "».");
        return -1;
    }

    // 24 lines, for the hours 0 to 23 in this order, and each line has all the columns
    private boolean checkLines(String file, List<String> lines, int columns, int hourColumn) {
        int hours = lines.size() - 1; // without the header
        if (hours != 24) {
            addError(file, "", "Το αρχείο έχει " + hours + " ώρες αντί για 24.");
        }
        for (int hour = 0; hour < hours; hour++) {
            String[] cells = splitLine(lines.get(hour + 1));
            String element = "γραμμή " + (hour + 2); // the header is line 1, so hour 0 is line 2
            if (cells.length != columns) {
                addError(file, element, "Έχει " + cells.length + " στήλες αντί για " + columns + ".");
                return false;
            }
            if (!cells[hourColumn].equals(String.valueOf(hour))) {
                addError(file, element, "Η ώρα έπρεπε να είναι " + hour + ", αλλά είναι «" + cells[hourColumn] + "».");
                return false; // after this all the next hours would be wrong too
            }
        }
        return hours == 24;
    }

    // gives back null if there is something that is not a number
    private double[] readColumn(String file, List<String> lines, int column, String name, boolean isUsed) {
        double[] values = new double[24];
        boolean isCorrect = true;
        for (int hour = 0; hour < 24; hour++) {
            String[] cells = splitLine(lines.get(hour + 1)); // +1 because the first line is the header
            try {
                values[hour] = toNumber(cells[column]);
            } catch (NumberFormatException e) {
                isCorrect = false;
                if (isUsed) {
                    addError(file, "γραμμή " + (hour + 2), "Η τιμή «" + cells[column]
                            + "» στη στήλη «" + name + "» δεν είναι αριθμός.");
                }
            }
        }
        if (!isCorrect) {
            return null;
        }
        return values;
    }

    // not Double.parseDouble, because it accepts texts like "NaN" and "5d"
    private double toNumber(String text) {
        double value = new BigDecimal(text).doubleValue();
        if (Double.isInfinite(value)) { // e.g. 1e999
            throw new NumberFormatException();
        }
        return value;
    }
}
