package gr.ntua.medialab;

// Solar park (PV in the files)
public class Solar extends Unit {
    private final double size; // kW

    public Solar(String id, double capex, double life, double size) {
        super(id, capex, life);
        this.size = size;
    }

    @Override
    public String getType() {
        return "PV";
    }

    public double getSize() {
        return size;
    }
}
