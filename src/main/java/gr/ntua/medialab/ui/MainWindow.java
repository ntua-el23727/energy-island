package gr.ntua.medialab.ui;

import gr.ntua.medialab.FileHandler;
import gr.ntua.medialab.Island;
import gr.ntua.medialab.Plan;
import gr.ntua.medialab.ValidationError;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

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
        BorderPane editor = new BorderPane();
        editor.setCenter(new ScrollPane(mapView)); // a big map may not fit in the window
        return editor;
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
