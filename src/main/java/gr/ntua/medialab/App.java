package gr.ntua.medialab;

import gr.ntua.medialab.ui.MainWindow;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        FileHandler fileHandler = new FileHandler();
        Island island = loadFirstScenario(fileHandler);
        if (island == null) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Δεν βρέθηκε κανένα σωστό σενάριο στον φάκελο scenarios.");
            alert.setTitle("Σφάλμα");
            alert.setHeaderText(null);
            alert.setGraphic(null); // no icon
            alert.showAndWait();
            return;
        }

        MainWindow window = new MainWindow(fileHandler, island);

        stage.setTitle("MediaLab Energy Island");
        stage.setScene(new Scene(window, 1100, 730));
        // the X of the window: consume() cancels the closing
        stage.setOnCloseRequest(event -> {
            if (!window.canLoseChanges()) {
                event.consume();
            }
        });
        stage.show();
    }

    // we start with the first scenario that has no mistakes
    private Island loadFirstScenario(FileHandler fileHandler) {
        for (String id : fileHandler.listScenarios()) {
            Island island = fileHandler.loadScenario(id);
            if (island != null) {
                return island;
            }
        }
        return null;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
