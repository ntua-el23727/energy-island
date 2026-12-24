package gr.ntua.medialab;

import java.util.List;

/** An empty plot where one catalog unit can be built. */
public class Site {
    private final String id;
    private int x;
    private int y;
    private List<String> allowed; // PV, WIND, BATTERY

    public Site(String id, int x, int y, List<String> allowed) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.allowed = allowed;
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

    public List<String> getAllowed() {
        return allowed;
    }

    public void setAllowed(List<String> allowed) {
        this.allowed = allowed;
    }
}
