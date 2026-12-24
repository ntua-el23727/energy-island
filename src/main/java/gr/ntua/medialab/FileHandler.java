package gr.ntua.medialab;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Reads the scenario files and turns them into our objects
public class FileHandler {
    private static final Path SCENARIOS = Path.of("src", "main", "resources", "medialab", "scenarios");

    private final ObjectMapper mapper = new ObjectMapper();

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
    public Island loadScenario(String id) throws IOException {
        Path folder = SCENARIOS.resolve(id);
        JsonNode islandFile = mapper.readTree(folder.resolve("island.json").toFile());
        JsonNode catalogFile = mapper.readTree(folder.resolve("catalog.json").toFile());

        String name = islandFile.get("name").asText();
        double budget = islandFile.get("budget").asDouble();
        IslandMap map = readMap(islandFile.get("map"));
        List<Unit> units = readUnits(islandFile.get("units"));
        List<Site> sites = readSites(islandFile.get("sites"));
        List<Unit> catalog = readCatalog(catalogFile.get("items"));
        List<Day> days = readDays(folder.resolve("days"));

        return new Island(id, name, budget, map, units, sites, catalog, days);
    }

    private IslandMap readMap(JsonNode rowNodes) {
        List<String> rows = new ArrayList<>();
        for (JsonNode rowNode : rowNodes) {
            rows.add(rowNode.asText());
        }
        return new IslandMap(rows);
    }

    private List<Unit> readUnits(JsonNode unitNodes) {
        List<Unit> units = new ArrayList<>();
        for (JsonNode node : unitNodes) {
            String type = node.get("type").asText();
            if (type.equals("DIESEL")) {
                units.add(readDiesel(node));
            } else if (type.equals("LOAD")) {
                units.add(readLoad(node));
            }
        }
        return units;
    }

    private Diesel readDiesel(JsonNode node) {
        String id = node.get("id").asText();
        int x = node.get("x").asInt();
        int y = node.get("y").asInt();
        double pmin = node.get("pmin").asDouble();
        double pmax = node.get("pmax").asDouble();
        double fuel = node.get("fuel").asDouble();
        double co2 = node.get("co2").asDouble();
        double start = node.get("start").asDouble();
        return new Diesel(id, x, y, pmin, pmax, fuel, co2, start);
    }

    private Load readLoad(JsonNode node) {
        String id = node.get("id").asText();
        int x = node.get("x").asInt();
        int y = node.get("y").asInt();
        String category = node.get("category").asText();
        double scale = node.get("scale").asDouble();
        return new Load(id, x, y, category, scale);
    }

    private List<Site> readSites(JsonNode siteNodes) {
        List<Site> sites = new ArrayList<>();
        for (JsonNode node : siteNodes) {
            String id = node.get("id").asText();
            int x = node.get("x").asInt();
            int y = node.get("y").asInt();
            List<String> allowed = new ArrayList<>();
            for (JsonNode typeNode : node.get("allowed")) {
                allowed.add(typeNode.asText());
            }
            sites.add(new Site(id, x, y, allowed));
        }
        return sites;
    }

    private List<Unit> readCatalog(JsonNode itemNodes) {
        List<Unit> catalog = new ArrayList<>();
        for (JsonNode node : itemNodes) {
            String type = node.get("type").asText();
            if (type.equals("PV")) {
                catalog.add(readSolar(node));
            } else if (type.equals("WIND")) {
                catalog.add(readWind(node));
            } else if (type.equals("BATTERY")) {
                catalog.add(readBattery(node));
            }
        }
        return catalog;
    }

    private Solar readSolar(JsonNode node) {
        String id = node.get("id").asText();
        double capex = node.get("capex").asDouble();
        double life = node.get("life").asDouble();
        double size = node.get("size").asDouble();
        return new Solar(id, capex, life, size);
    }

    private Wind readWind(JsonNode node) {
        String id = node.get("id").asText();
        double capex = node.get("capex").asDouble();
        double life = node.get("life").asDouble();
        double size = node.get("size").asDouble();
        double cutin = node.get("cutin").asDouble();
        double rated = node.get("rated").asDouble();
        double cutout = node.get("cutout").asDouble();
        return new Wind(id, capex, life, size, cutin, rated, cutout);
    }

    private Battery readBattery(JsonNode node) {
        String id = node.get("id").asText();
        double capex = node.get("capex").asDouble();
        double life = node.get("life").asDouble();
        double size = node.get("size").asDouble();
        double pmax = node.get("pmax").asDouble();
        double eff = node.get("eff").asDouble();
        double socMin = node.get("soc_min").asDouble();
        double socMax = node.get("soc_max").asDouble();
        return new Battery(id, capex, life, size, pmax, eff, socMin, socMax);
    }

    // we read only the csv files that are in weights.json, the guide says to ignore the rest
    private List<Day> readDays(Path daysFolder) throws IOException {
        JsonNode weightsFile = mapper.readTree(daysFolder.resolve("weights.json").toFile());
        JsonNode weights = weightsFile.get("weights");

        List<Day> days = new ArrayList<>();
        for (Map.Entry<String, JsonNode> entry : weights.properties()) {
            String fileName = entry.getKey();
            int weight = entry.getValue().asInt();
            days.add(readDay(daysFolder, fileName, weight));
        }
        return days;
    }

    private Day readDay(Path daysFolder, String fileName, int weight) throws IOException {
        List<String> lines = Files.readAllLines(daysFolder.resolve(fileName));
        String[] header = lines.get(0).split(",");

        double[] solar = null;
        double[] wind = null;
        Map<String, double[]> demand = new LinkedHashMap<>();

        // the columns can be in any order, so we go by their names
        for (int column = 0; column < header.length; column++) {
            String name = header[column].trim();
            double[] values = readColumn(lines, column);
            if (name.equals("solar")) {
                solar = values;
            } else if (name.equals("wind_ms")) {
                wind = values;
            } else if (!name.equals("hour")) {
                demand.put(name, values); // every other column is a load category
            }
        }
        return new Day(fileName, weight, solar, wind, demand);
    }

    private double[] readColumn(List<String> lines, int column) {
        double[] values = new double[24];
        for (int hour = 0; hour < 24; hour++) {
            String line = lines.get(hour + 1); // +1 because the first line is the header
            String[] cells = line.split(",");
            values[hour] = Double.parseDouble(cells[column].trim());
        }
        return values;
    }
}
