package gr.ntua.medialab.ui;

import gr.ntua.medialab.FileHandler;
import gr.ntua.medialab.Island;
import gr.ntua.medialab.Plan;
import gr.ntua.medialab.ValidationError;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

// The whole window: the summary on the left and the three tabs on the right
public class MainWindow extends BorderPane {
    private final FileHandler fileHandler;

    // the island and the plan we work on now, all the tabs use the same ones
    private Island island;
    private Plan plan;

    private final MapView mapView;

    private final ComboBox<String> scenarioBox = new ComboBox<>(); // the dropdown with the scenarios

    private final ComboBox<String> terrainBox = new ComboBox<>(); // what we paint on the map
    private final TextField budgetField = new TextField();

    private final Label nameLabel = new Label();
    private final Label budgetLabel = new Label();
    private final Label investmentLabel = new Label();
    private final Label costLabel = new Label();
    private final Label renewableLabel = new Label();
    private final Label acceptableLabel = new Label();

    public MainWindow(FileHandler fileHandler, Island island) {
        this.fileHandler = fileHandler;
        this.island = island;
        this.plan = new Plan();
        this.mapView = new MapView(island);

        VBox summary = createSummary();
        SplitPane splitPane = new SplitPane(summary, createTabs());
        splitPane.setDividerPositions(0.25); // the map needs more space than the summary
        SplitPane.setResizableWithParent(summary, false); // the summary keeps its width when the window grows
        setCenter(splitPane);

        updateSummary();
    }

    private HBox createLoadBox() {
        fillScenarioBox();
        // read the folders again every time the list opens, there may be a new one
        scenarioBox.setOnShowing(event -> fillScenarioBox());
        scenarioBox.setOnAction(event -> loadScenario(scenarioBox.getValue()));

        Label loadLabel = new Label("Φόρτωση σεναρίου:");
        loadLabel.setMinWidth(Region.USE_PREF_SIZE); // or else the text is cut when there is little space

        HBox loadBox = new HBox(10); // 10 pixels between the text and the dropdown
        loadBox.setAlignment(Pos.CENTER_LEFT);
        loadBox.getChildren().add(loadLabel);
        loadBox.getChildren().add(scenarioBox);
        return loadBox;
    }

    private void fillScenarioBox() {
        scenarioBox.getItems().setAll(fileHandler.listScenarios());
        scenarioBox.setValue(island.getId());
    }

    private void loadScenario(String id) {
        // JavaFX also calls this when we fill the list ourselves, then there is nothing to load
        if (id == null || id.equals(island.getId())) {
            return;
        }
        Island newIsland = fileHandler.loadScenario(id);
        if (newIsland == null) {
            showErrors("Το σενάριο «" + id + "» δεν φορτώθηκε.", fileHandler.getErrors());
            scenarioBox.setValue(island.getId()); // the old island stays open
            return;
        }
        island = newIsland;
        plan = new Plan(); // the old plan was for the other island
        updateSummary();
        mapView.setIsland(island);
    }

    // all the errors together, one in each line
    private void showErrors(String title, List<ValidationError> errors) {
        String text = title + "\n";
        for (ValidationError error : errors) {
            text = text + "\n" + error;
        }

        Alert alert = new Alert(Alert.AlertType.ERROR, text);
        alert.setTitle("Σφάλμα");
        alert.setHeaderText(null);
        alert.setGraphic(null); // no icon
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE); // or else a long message is cut
        alert.showAndWait();
    }

    // call this every time the island or the plan changes
    private void updateSummary() {
        nameLabel.setText(island.getName());
        budgetLabel.setText("Προϋπολογισμός: " + formatEuro(island.getBudget()));
        investmentLabel.setText("Επένδυση: " + formatEuro(plan.getCapex()));

        // we need the simulator for these three
        costLabel.setText("Ετήσιο κόστος: –");
        renewableLabel.setText("Μερίδιο ΑΠΕ: –");
        acceptableLabel.setText("Αποδεκτό σχέδιο: –");
    }

    private VBox createSummary() {
        nameLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        nameLabel.setWrapText(true);

        VBox summary = new VBox(10); // 10 pixels between the lines
        summary.setPadding(new Insets(15));
        summary.getChildren().add(createLoadBox());
        summary.getChildren().add(nameLabel);
        summary.getChildren().add(budgetLabel);
        summary.getChildren().add(investmentLabel);
        summary.getChildren().add(costLabel);
        summary.getChildren().add(renewableLabel);
        summary.getChildren().add(acceptableLabel);
        return summary;
    }

    private TabPane createTabs() {
        Tab editorTab = new Tab("Επεξεργασία", createEditor());
        Tab simulationTab = new Tab("Προσομοίωση", createSimulation());
        Tab optimizerTab = new Tab("Βελτιστοποίηση", createOptimizer());

        TabPane tabs = new TabPane();
        tabs.getTabs().add(editorTab);
        tabs.getTabs().add(simulationTab);
        tabs.getTabs().add(optimizerTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE); // no X on the tabs
        return tabs;
    }

    // first tab: change the island and choose the plan
    private BorderPane createEditor() {
        terrainBox.getItems().addAll("~ θάλασσα", ". ξηρά", "^ βουνό", "H οικισμός");
        terrainBox.setPromptText("διάλεξε");
        mapView.setOnMouseClicked(event -> paintCell(event.getX(), event.getY()));

        Button budgetButton = new Button("Αλλαγή");
        budgetButton.setOnAction(event -> changeBudget());

        HBox tools = new HBox(10);
        tools.setPadding(new Insets(10));
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.getChildren().add(new Label("Έδαφος:"));
        tools.getChildren().add(terrainBox);
        tools.getChildren().add(new Label("Νέος προϋπολογισμός:"));
        tools.getChildren().add(budgetField);
        tools.getChildren().add(budgetButton);

        BorderPane editor = new BorderPane();
        editor.setTop(tools);
        editor.setCenter(new ScrollPane(mapView)); // a big map may not fit in the window
        return editor;
    }

    // mouseX and mouseY are pixels, we need to find the cell
    private void paintCell(double mouseX, double mouseY) {
        if (terrainBox.getValue() == null) { // nothing is chosen yet
            return;
        }
        int x = (int) (mouseX / MapView.CELL_SIZE);
        int y = (int) (mouseY / MapView.CELL_SIZE);
        if (!island.getMap().isInside(x, y)) {
            return;
        }
        char symbol = terrainBox.getValue().charAt(0); // "~ θάλασσα" -> '~'
        island.getMap().setTerrain(x, y, symbol);
        mapView.setIsland(island); // show the change
    }

    private void changeBudget() {
        double budget;
        try {
            // not Double.parseDouble, because it accepts texts like "NaN" and "5d"
            budget = new BigDecimal(budgetField.getText().trim()).doubleValue();
        } catch (NumberFormatException e) {
            budget = -1; // not a number, so show the message below
        }

        if (budget < 0 || Double.isInfinite(budget)) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Ο προϋπολογισμός πρέπει να είναι αριθμός από 0 και πάνω, π.χ. 900000.");
            alert.setTitle("Σφάλμα");
            alert.setHeaderText(null);
            alert.setGraphic(null); // no icon
            alert.showAndWait();
            return;
        }
        island.setBudget(budget);
        budgetField.clear();
        updateSummary();
    }

    // second tab: watch one day, hour by hour
    private BorderPane createSimulation() {
        BorderPane simulation = new BorderPane();
        simulation.setCenter(new Label("Εδώ θα μπει η προσομοίωση"));
        return simulation;
    }

    // third tab: search for the cheapest plan
    private BorderPane createOptimizer() {
        BorderPane optimizer = new BorderPane();
        optimizer.setCenter(new Label("Εδώ θα μπει η βελτιστοποίηση"));
        return optimizer;
    }

    // Locale.US because Greek Windows would write a comma for the decimals
    private String formatEuro(double amount) {
        return String.format(Locale.US, "%.0f €", amount);
    }
}
