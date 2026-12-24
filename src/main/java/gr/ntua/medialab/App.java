package gr.ntua.medialab;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FileHandler fileHandler = new FileHandler();
        Island island = fileHandler.loadScenario("a");

        // just to check the loading, we'll remove it in S5
        System.out.println("Units: " + island.getUnits().size());
        System.out.println("Sites: " + island.getSites().size());
        System.out.println("Catalog: " + island.getCatalog().size());
        System.out.println("Diesel pmax: " + island.getDiesel().getPmax());
        System.out.println("Days: " + island.getDays().size());
        int totalWeight = 0;
        for (Day day : island.getDays()) {
            totalWeight += day.getWeight();
        }
        System.out.println("Sum of weights: " + totalWeight);

        Plan plan = new Plan();
        for (Unit unit : island.getCatalog()) {
            if (unit.getId().equals("w150")) {
                plan.build("s1", unit);
            } else if (unit.getId().equals("pv200")) {
                plan.build("s4", unit);
            }
        }
        System.out.println("Investment: " + plan.getCapex());
        System.out.println("Scenarios: " + fileHandler.listScenarios());

        BorderPane root = new BorderPane();
        root.setCenter(new Label(island.getName()));

        stage.setTitle("MediaLab Energy Island");
        stage.setScene(new Scene(root, 1100, 700));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
