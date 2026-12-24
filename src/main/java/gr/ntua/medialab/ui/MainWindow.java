package gr.ntua.medialab.ui;

import gr.ntua.medialab.Island;
import gr.ntua.medialab.Plan;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.util.Locale;

// The whole window: the summary on the left and the three tabs on the right
public class MainWindow extends BorderPane {
    // the island and the plan we work on now, all the tabs use the same ones
    private final Island island;
    private final Plan plan;

    private final Label nameLabel = new Label();
    private final Label budgetLabel = new Label();
    private final Label investmentLabel = new Label();
    private final Label costLabel = new Label();
    private final Label renewableLabel = new Label();
    private final Label acceptableLabel = new Label();

    public MainWindow(Island island) {
        this.island = island;
        this.plan = new Plan();

        SplitPane splitPane = new SplitPane(createSummary(), createTabs());
        splitPane.setDividerPositions(0.25); // the map needs more space than the summary
        setCenter(splitPane);

        updateSummary();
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
        editor.setCenter(new Label("Εδώ θα μπει ο χάρτης και η επεξεργασία"));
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
