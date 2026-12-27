package gr.ntua.medialab;

import java.util.Map;
import java.util.Set;

// One typical day of the year, hour by hour
public class Day {
    private final String fileName;
    private final int weight;                   // how many days of the year are like this one
    private final double[] solar;               // 0-1
    private final double[] wind;                // m/s
    private final Map<String, double[]> demand; // e.g. "village" -> its 24 values

    public Day(String fileName, int weight, double[] solar, double[] wind, Map<String, double[]> demand) {
        this.fileName = fileName;
        this.weight = weight;
        this.solar = solar;
        this.wind = wind;
        this.demand = demand;
    }

    public String getFileName() {
        return fileName;
    }

    public int getWeight() {
        return weight;
    }

    public double getSolar(int hour) {
        return solar[hour];
    }

    public double getWind(int hour) {
        return wind[hour];
    }

    // this is not in kW yet, the simulator multiplies it by the scale of each load
    public double getDemand(String category, int hour) {
        double[] values = demand.get(category);
        return values[hour];
    }

    public Set<String> getCategories() {
        return demand.keySet();
    }
}
