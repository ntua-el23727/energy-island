package gr.ntua.medialab.ui;

import gr.ntua.medialab.Diesel;
import gr.ntua.medialab.Island;
import gr.ntua.medialab.IslandMap;
import gr.ntua.medialab.Site;
import gr.ntua.medialab.Unit;
import javafx.geometry.Pos;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;

// The map: one box for each cell, with its symbol or the icon and the id of what is there
public class MapView extends GridPane {
    private static final int CELL_SIZE = 40; // pixels
    private static final int ICON_SIZE = 20; // pixels

    private final Image dieselIcon = new Image("file:src/main/resources/medialab/icons/diesel.png");
    private final Image loadIcon = new Image("file:src/main/resources/medialab/icons/load.png");
    private final Image siteIcon = new Image("file:src/main/resources/medialab/icons/site.png");

    public MapView(Island island) {
        setIsland(island);
    }

    public void setIsland(Island island) {
        getChildren().clear(); // remove the old map
        IslandMap map = island.getMap();
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Label box = createBox(island, x, y);
                box.setMinSize(CELL_SIZE, CELL_SIZE);
                box.setMaxSize(CELL_SIZE, CELL_SIZE);
                box.setAlignment(Pos.CENTER);
                box.setStyle("-fx-border-color: gray;");
                add(box, x, y); // column, row
            }
        }
    }

    private Label createBox(Island island, int x, int y) {
        for (Unit unit : island.getUnits()) {
            if (unit.getX() == x && unit.getY() == y) {
                if (unit instanceof Diesel) {
                    ImageView iconView = new ImageView(dieselIcon);
                    iconView.setFitWidth(ICON_SIZE);
                    iconView.setFitHeight(ICON_SIZE);
                    Label box = new Label(unit.getId(), iconView);
                    box.setContentDisplay(ContentDisplay.TOP); // the icon goes above the id
                    box.setGraphicTextGap(0);
                    return box;
                } else {
                    ImageView iconView = new ImageView(loadIcon);
                    iconView.setFitWidth(ICON_SIZE);
                    iconView.setFitHeight(ICON_SIZE);
                    Label box = new Label(unit.getId(), iconView);
                    box.setContentDisplay(ContentDisplay.TOP);
                    box.setGraphicTextGap(0);
                    return box;
                }
            }
        }
        for (Site site : island.getSites()) {
            if (site.getX() == x && site.getY() == y) {
                ImageView iconView = new ImageView(siteIcon);
                iconView.setFitWidth(ICON_SIZE);
                iconView.setFitHeight(ICON_SIZE);
                Label box = new Label(site.getId(), iconView);
                box.setContentDisplay(ContentDisplay.TOP);
                box.setGraphicTextGap(0);
                return box;
            }
        }
        return new Label(String.valueOf(island.getMap().getTerrain(x, y)));
    }
}
