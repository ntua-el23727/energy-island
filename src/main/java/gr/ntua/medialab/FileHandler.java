package gr.ntua.medialab;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// Reads the scenario files and turns them into our objects
public class FileHandler {
    private static final Path SCENARIOS = Path.of("src", "main", "resources", "medialab", "scenarios");

    private final ObjectMapper mapper = new ObjectMapper();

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
        List<Day> days = new ArrayList<>(); // TODO S4: read the csv files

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
}
