package gr.ntua.medialab;

import gr.ntua.medialab.ui.MainWindow;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FileHandler fileHandler = new FileHandler();
        Island island = fileHandler.loadScenario("a"); // only until we have the menu (B5)

        MainWindow window = new MainWindow(island);

        stage.setTitle("MediaLab Energy Island");
        stage.setScene(new Scene(window, 1100, 700));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
