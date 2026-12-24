package gr.ntua.medialab;

import gr.ntua.medialab.ui.MainWindow;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FileHandler fileHandler = new FileHandler();
        Island island = fileHandler.loadScenario("a"); // the one we open first

        MainWindow window = new MainWindow(fileHandler, island);

        stage.setTitle("MediaLab Energy Island");
        stage.setScene(new Scene(window, 1100, 700));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
