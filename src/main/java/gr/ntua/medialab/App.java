package gr.ntua.medialab;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;

public class App extends Application {
    private static final Path MEDIALAB = Path.of("src", "main", "resources", "medialab");

    @Override
    public void start(Stage stage) throws Exception {
        BorderPane root = new BorderPane();
        Path file = MEDIALAB.resolve("scenarios").resolve("a").resolve("island.json");
        JsonNode island = new ObjectMapper().readTree(file.toFile());
        root.setCenter(new Label(island.get("name").asText()));

        stage.setTitle("MediaLab Energy Island");
        stage.setScene(new Scene(root, 1100, 700));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
