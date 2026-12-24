package gr.ntua.medialab;

import java.util.List;

/** The grid of terrain cells. (0, 0) is the top left corner. */
public class IslandMap {
    public static final char SEA = '~';
    public static final char LAND = '.';
    public static final char MOUNTAIN = '^';
    public static final char VILLAGE = 'H';

    // First index is the row (y), second index is the column (x).
    private final char[][] cells;

    /** Each string is one row of the map. All rows must have the same length. */
    public IslandMap(List<String> rows) {
        cells = new char[rows.size()][];
        for (int y = 0; y < rows.size(); y++) {
            cells[y] = rows.get(y).toCharArray();
        }
    }

    public int getWidth() {
        return cells[0].length;
    }

    public int getHeight() {
        return cells.length;
    }

    public boolean isInside(int x, int y) {
        return x >= 0 && x < getWidth() && y >= 0 && y < getHeight();
    }

    public char getTerrain(int x, int y) {
        return cells[y][x];
    }

    public void setTerrain(int x, int y, char terrain) {
        cells[y][x] = terrain;
    }
}
