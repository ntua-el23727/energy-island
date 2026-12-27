package gr.ntua.medialab.ui;

import gr.ntua.medialab.Day;
import gr.ntua.medialab.Diesel;
import gr.ntua.medialab.FileHandler;
import gr.ntua.medialab.Island;
import gr.ntua.medialab.IslandMap;
import gr.ntua.medialab.Load;
import gr.ntua.medialab.Plan;
import gr.ntua.medialab.Site;
import gr.ntua.medialab.Unit;
import gr.ntua.medialab.ValidationError;
import gr.ntua.medialab.Validator;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// The whole window: the summary on the left and the three tabs on the right
public class MainWindow extends BorderPane {
    private static final int MAX_SIZE = 50; // cells, a bigger new map would be slow to draw

    private final FileHandler fileHandler;

    // the island and the plan we work on now, all the tabs use the same ones
    private Island island;
    private Plan plan;
    private boolean hasChanges = false; // true if the island is different from its file

    private final MapView mapView;

    private final ComboBox<String> scenarioBox = new ComboBox<>(); // the dropdown with the scenarios

    private final ComboBox<String> toolBox = new ComboBox<>(); // what a click on the map does
    private final Label toolLabel = new Label(); // a short message next to the tools
    private final TextField budgetField = new TextField();

    // what we are moving now, both are null if nothing
    private Unit movingUnit;
    private Site movingSite;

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
        setTop(createMenu());

        updateSummary();
    }

    private MenuBar createMenu() {
        MenuItem newItem = new MenuItem("Δημιουργία σεναρίου");
        newItem.setOnAction(event -> createScenario());
        MenuItem loadItem = new MenuItem("Φόρτωση σεναρίου");
        loadItem.setOnAction(event -> scenarioBox.show()); // opens the dropdown on the left
        MenuItem saveItem = new MenuItem("Αποθήκευση σεναρίου");
        saveItem.setOnAction(event -> saveScenario());

        Menu fileMenu = new Menu("Αρχείο");
        fileMenu.getItems().add(newItem);
        fileMenu.getItems().add(loadItem);
        fileMenu.getItems().add(saveItem);
        return new MenuBar(fileMenu);
    }

    private void createScenario() {
        if (!canLoseChanges()) {
            return;
        }

        TextField nameField = new TextField();
        TextField widthField = new TextField("20");
        TextField heightField = new TextField("15");
        TextField newBudgetField = new TextField("900000");
        ComboBox<String> sourceBox = new ComboBox<>();
        sourceBox.getItems().addAll(fileHandler.listScenarios());
        sourceBox.setValue(island.getId());

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Όνομα:"), nameField);
        form.addRow(1, new Label("Πλάτος (κουτιά):"), widthField);
        form.addRow(2, new Label("Ύψος (κουτιά):"), heightField);
        form.addRow(3, new Label("Προϋπολογισμός (€):"), newBudgetField);
        form.addRow(4, new Label("Αντιγραφή αρχείων από:"), sourceBox);

        Alert window = new Alert(Alert.AlertType.CONFIRMATION);
        window.setTitle("Δημιουργία σεναρίου");
        window.setHeaderText(null);
        window.setGraphic(null); // no icon
        window.getDialogPane().setContent(form);
        window.showAndWait();
        if (window.getResult() != ButtonType.OK) {
            return;
        }

        String name = nameField.getText().trim();
        if (!isCorrectName(name)) {
            showErrors("Το όνομα πρέπει να έχει μόνο γράμματα, αριθμούς, κενά, - και _.", new ArrayList<>());
            return;
        }
        int width;
        int height;
        try {
            width = Integer.parseInt(widthField.getText().trim());
            height = Integer.parseInt(heightField.getText().trim());
        } catch (NumberFormatException e) {
            width = 0; // not a number, so show the message below
            height = 0;
        }
        if (width < 1 || width > MAX_SIZE || height < 1 || height > MAX_SIZE) {
            showErrors("Το πλάτος και το ύψος πρέπει να είναι ακέραιοι από 1 έως " + MAX_SIZE + ".", new ArrayList<>());
            return;
        }

        double budget;
        try {
            budget = readNumber(newBudgetField);
        } catch (NumberFormatException e) {
            budget = -1; // not a number, so show the message below
        }
        if (budget < 0) {
            showErrors("Ο προϋπολογισμός πρέπει να είναι αριθμός από 0 και πάνω, π.χ. 900000.", new ArrayList<>());
            return;
        }

        if (!fileHandler.createScenario(name, width, height, budget, sourceBox.getValue())) {
            showErrors("Το σενάριο δεν δημιουργήθηκε.", fileHandler.getErrors());
            return;
        }
        hasChanges = false; // we already asked, so loadScenario must not ask again
        loadScenario(name);
        fillScenarioBox();
    }

    // the name becomes a folder, so it can't have characters like / or ?
    private boolean isCorrectName(String name) {
        for (int i = 0; i < name.length(); i++) {
            char letter = name.charAt(i);
            if (!Character.isLetterOrDigit(letter) && letter != ' ' && letter != '-' && letter != '_') {
                return false;
            }
        }
        return !name.isEmpty();
    }

    private void saveScenario() {
        if (!fileHandler.saveIsland(island)) {
            showErrors("Το σενάριο δεν αποθηκεύτηκε.", fileHandler.getErrors());
            return;
        }
        hasChanges = false;
        toolLabel.setText("Το σενάριο αποθηκεύτηκε.");
    }

    // asks the user only if there are changes that are not saved. App uses it too, before it closes
    public boolean canLoseChanges() {
        if (!hasChanges) {
            return true;
        }
        Alert question = new Alert(Alert.AlertType.CONFIRMATION,
                "Υπάρχουν αλλαγές που δεν αποθηκεύτηκαν. Να συνεχίσω και να χαθούν;", ButtonType.YES, ButtonType.NO);
        question.setTitle("Αλλαγές");
        question.setHeaderText(null);
        question.setGraphic(null); // no icon
        question.showAndWait();
        return question.getResult() == ButtonType.YES;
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
        if (!canLoseChanges()) {
            scenarioBox.setValue(island.getId());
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
        hasChanges = false;
        stopMoving();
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

        Label helpLabel = new Label("Οδηγίες:\n"
                + "1. Διάλεξε σενάριο από τη λίστα πάνω.\n"
                + "2. Διάλεξε ενέργεια και πάτα ένα κουτί στον χάρτη.\n"
                + "3. Στη μετακίνηση πάτα πρώτα τι θα πάει και μετά πού.");
        helpLabel.setWrapText(true);
        helpLabel.setMinHeight(Region.USE_PREF_SIZE); // or else the text is cut in a small window
        summary.getChildren().add(helpLabel);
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
        toolBox.getItems().addAll("~ θάλασσα", ". ξηρά", "^ βουνό", "H οικισμός",
                "νέο φορτίο", "νέα θέση", "μετακίνηση", "διαγραφή", "παράμετροι");
        toolBox.setPromptText("διάλεξε");
        toolBox.setOnAction(event -> stopMoving());
        mapView.setOnMouseClicked(event -> clickMap(event.getX(), event.getY()));

        Button budgetButton = new Button("Αλλαγή");
        budgetButton.setOnAction(event -> changeBudget());

        HBox tools = new HBox(10);
        tools.setPadding(new Insets(10));
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.getChildren().add(new Label("Ενέργεια:"));
        tools.getChildren().add(toolBox);
        tools.getChildren().add(new Label("Νέος προϋπολογισμός:"));
        tools.getChildren().add(budgetField);
        tools.getChildren().add(budgetButton);
        tools.getChildren().add(toolLabel);

        BorderPane editor = new BorderPane();
        editor.setTop(tools);
        editor.setCenter(new ScrollPane(mapView)); // a big map may not fit in the window
        return editor;
    }

    // mouseX and mouseY are pixels, we need to find the cell
    private void clickMap(double mouseX, double mouseY) {
        String tool = toolBox.getValue();
        if (tool == null) { // nothing is chosen yet
            return;
        }
        int x = (int) (mouseX / MapView.CELL_SIZE);
        int y = (int) (mouseY / MapView.CELL_SIZE);
        if (!island.getMap().isInside(x, y)) {
            return;
        }

        // the same texts as in createEditor
        if (tool.equals("νέο φορτίο")) {
            addLoad(x, y);
        } else if (tool.equals("νέα θέση")) {
            addSite(x, y);
        } else if (tool.equals("μετακίνηση")) {
            move(x, y);
        } else if (tool.equals("διαγραφή")) {
            delete(x, y);
        } else if (tool.equals("παράμετροι")) {
            editParameters(x, y);
        } else {
            paint(x, y, tool.charAt(0)); // "~ θάλασσα" -> '~'
        }
        mapView.setIsland(island); // show the change
    }

    private void paint(int x, int y, char symbol) {
        Unit unit = island.getUnitAt(x, y);
        Site site = island.getSiteAt(x, y);
        // what is already in the cell must still be in a right place
        if (unit instanceof Load && symbol != IslandMap.VILLAGE) {
            toolLabel.setText("Εδώ έχει φορτίο, που μένει μόνο σε οικισμό (H).");
            return;
        }
        if (unit instanceof Diesel || site != null) {
            if (symbol != IslandMap.LAND && symbol != IslandMap.MOUNTAIN) {
                toolLabel.setText("Ό,τι έχει εδώ μένει μόνο σε ξηρά (.) ή βουνό (^).");
                return;
            }
        }
        island.getMap().setTerrain(x, y, symbol);
        hasChanges = true;
        toolLabel.setText(""); // remove the old message
    }

    private boolean isEmpty(int x, int y) {
        return island.getUnitAt(x, y) == null && island.getSiteAt(x, y) == null;
    }

    // the first free id, e.g. "s7" if there are s1 to s6
    private String createId(String letter) {
        List<String> usedIds = new ArrayList<>();
        for (Unit unit : island.getUnits()) {
            usedIds.add(unit.getId());
        }
        for (Site site : island.getSites()) {
            usedIds.add(site.getId());
        }

        int number = 1;
        while (usedIds.contains(letter + number)) {
            number++;
        }
        return letter + number;
    }

    private void addLoad(int x, int y) {
        if (!isEmpty(x, y)) {
            toolLabel.setText("Το κουτί δεν είναι άδειο.");
            return;
        }
        if (island.getMap().getTerrain(x, y) != IslandMap.VILLAGE) {
            toolLabel.setText("Το φορτίο μπαίνει μόνο σε οικισμό (H).");
            return;
        }
        List<String> categories = findCategories();
        if (categories.isEmpty()) {
            toolLabel.setText("Δεν υπάρχει κατηγορία φορτίου στα CSV.");
            return;
        }
        // the user can change the category and the scale later, with "παράμετροι"
        Load load = new Load(createId("v"), x, y, categories.get(0), 0.1);
        island.getUnits().add(load);
        hasChanges = true;
        toolLabel.setText("Μπήκε το " + load.getId() + ".");
    }

    // the categories that a load can have: they exist in all the days and have no negative values
    private List<String> findCategories() {
        List<String> categories = new ArrayList<>();
        for (String category : island.getDays().get(0).getCategories()) {
            boolean isCorrect = true;
            for (Day day : island.getDays()) {
                if (!day.getCategories().contains(category)) {
                    isCorrect = false;
                    break;
                }
                for (int hour = 0; hour < 24; hour++) {
                    if (day.getDemand(category, hour) < 0) {
                        isCorrect = false;
                    }
                }
            }
            if (isCorrect) {
                categories.add(category);
            }
        }
        return categories;
    }

    private void addSite(int x, int y) {
        if (!isEmpty(x, y)) {
            toolLabel.setText("Το κουτί δεν είναι άδειο.");
            return;
        }
        char terrain = island.getMap().getTerrain(x, y);
        if (terrain != IslandMap.LAND && terrain != IslandMap.MOUNTAIN) {
            toolLabel.setText("Η θέση μπαίνει μόνο σε ξηρά (.) ή βουνό (^).");
            return;
        }
        List<String> allowed = new ArrayList<>();
        allowed.add("PV");
        allowed.add("WIND");
        allowed.add("BATTERY");
        Site site = new Site(createId("s"), x, y, allowed);
        island.getSites().add(site);
        hasChanges = true;
        toolLabel.setText("Μπήκε το " + site.getId() + ".");
    }

    // it needs two clicks: the first one picks something and the second one puts it down
    private void move(int x, int y) {
        if (movingUnit == null && movingSite == null) {
            movingUnit = island.getUnitAt(x, y);
            movingSite = island.getSiteAt(x, y);
            if (movingUnit != null) {
                toolLabel.setText("Πού να πάει το " + movingUnit.getId() + ";");
            }
            if (movingSite != null) {
                toolLabel.setText("Πού να πάει το " + movingSite.getId() + ";");
            }
            return;
        }

        if (!isEmpty(x, y)) {
            toolLabel.setText("Το κουτί δεν είναι άδειο.");
            return;
        }
        char terrain = island.getMap().getTerrain(x, y);
        if (movingUnit instanceof Load) {
            if (terrain != IslandMap.VILLAGE) {
                toolLabel.setText("Το φορτίο μπαίνει μόνο σε οικισμό (H).");
                return;
            }
        } else if (terrain != IslandMap.LAND && terrain != IslandMap.MOUNTAIN) { // the diesel or a site
            toolLabel.setText("Μπαίνει μόνο σε ξηρά (.) ή βουνό (^).");
            return;
        }

        if (movingUnit != null) {
            movingUnit.setPosition(x, y);
        }
        if (movingSite != null) {
            movingSite.setPosition(x, y);
        }
        hasChanges = true;
        stopMoving();
    }

    private void stopMoving() {
        movingUnit = null;
        movingSite = null;
        toolLabel.setText("");
    }

    private void delete(int x, int y) {
        toolLabel.setText(""); // remove the old message
        Unit unit = island.getUnitAt(x, y);
        if (unit instanceof Diesel) { // every island needs exactly one
            toolLabel.setText("Το ντίζελ δεν σβήνεται, μόνο μετακινείται.");
            return;
        }
        if (unit != null) {
            island.getUnits().remove(unit);
            hasChanges = true;
            toolLabel.setText("Σβήστηκε το " + unit.getId() + ".");
        }
        Site site = island.getSiteAt(x, y);
        if (site != null) {
            island.getSites().remove(site);
            hasChanges = true;
            plan.remove(site.getId()); // nothing can be built there any more
            updateSummary();
            toolLabel.setText("Σβήστηκε το " + site.getId() + ".");
        }
    }

    private void editParameters(int x, int y) {
        toolLabel.setText(""); // remove the old message
        Unit unit = island.getUnitAt(x, y);
        Site site = island.getSiteAt(x, y);
        if (unit instanceof Diesel) {
            editDiesel((Diesel) unit);
        } else if (unit instanceof Load) {
            editLoad((Load) unit);
        } else if (site != null) {
            editSite(site);
        } else {
            toolLabel.setText("Δεν υπάρχει τίποτα εδώ.");
        }
    }

    private void editDiesel(Diesel diesel) {
        TextField pminField = new TextField(String.valueOf(diesel.getPmin()));
        TextField pmaxField = new TextField(String.valueOf(diesel.getPmax()));
        TextField fuelField = new TextField(String.valueOf(diesel.getFuel()));
        TextField co2Field = new TextField(String.valueOf(diesel.getCo2()));
        TextField startField = new TextField(String.valueOf(diesel.getStart()));

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("pmin, ελάχιστη ισχύς (kW):"), pminField);
        form.addRow(1, new Label("pmax, μέγιστη ισχύς (kW):"), pmaxField);
        form.addRow(2, new Label("fuel, κόστος καυσίμου (€/kWh):"), fuelField);
        form.addRow(3, new Label("co2, εκπομπές (kg/kWh):"), co2Field);
        form.addRow(4, new Label("start, κόστος εκκίνησης (€):"), startField);

        Alert window = new Alert(Alert.AlertType.CONFIRMATION);
        window.setTitle("Παράμετροι του " + diesel.getId());
        window.setHeaderText(null);
        window.setGraphic(null); // no icon
        window.getDialogPane().setContent(form);
        window.showAndWait();
        if (window.getResult() != ButtonType.OK) {
            return;
        }

        Diesel newDiesel;
        try {
            newDiesel = new Diesel(diesel.getId(), diesel.getX(), diesel.getY(), readNumber(pminField),
                    readNumber(pmaxField), readNumber(fuelField), readNumber(co2Field), readNumber(startField));
        } catch (NumberFormatException e) {
            showErrors("Δεν άλλαξε τίποτα. Όλες οι τιμές πρέπει να είναι αριθμοί, π.χ. 0.75.", new ArrayList<>());
            return;
        }
        replaceUnit(diesel, newDiesel);
    }

    private void editLoad(Load load) {
        ComboBox<String> categoryBox = new ComboBox<>();
        categoryBox.getItems().addAll(findCategories());
        categoryBox.setValue(load.getCategory());
        TextField scaleField = new TextField(String.valueOf(load.getScale()));

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("category, κατηγορία:"), categoryBox);
        form.addRow(1, new Label("scale, κλίμακα:"), scaleField);

        Alert window = new Alert(Alert.AlertType.CONFIRMATION);
        window.setTitle("Παράμετροι του " + load.getId());
        window.setHeaderText(null);
        window.setGraphic(null); // no icon
        window.getDialogPane().setContent(form);
        window.showAndWait();
        if (window.getResult() != ButtonType.OK) {
            return;
        }

        Load newLoad;
        try {
            newLoad = new Load(load.getId(), load.getX(), load.getY(), categoryBox.getValue(), readNumber(scaleField));
        } catch (NumberFormatException e) {
            showErrors("Δεν άλλαξε τίποτα. Η κλίμακα πρέπει να είναι αριθμός, π.χ. 0.75.", new ArrayList<>());
            return;
        }
        replaceUnit(load, newLoad);
    }

    // puts the new unit in the place of the old one, but only if the island is still correct
    private void replaceUnit(Unit oldUnit, Unit newUnit) {
        int position = island.getUnits().indexOf(oldUnit);
        island.getUnits().set(position, newUnit);

        Validator validator = new Validator();
        List<ValidationError> errors = validator.checkIsland(island);
        if (!errors.isEmpty()) {
            island.getUnits().set(position, oldUnit); // undo
            showErrors("Δεν άλλαξε τίποτα.", errors);
            return;
        }
        hasChanges = true;
    }

    private void editSite(Site site) {
        CheckBox solarBox = new CheckBox("PV, φωτοβολταϊκό");
        CheckBox windBox = new CheckBox("WIND, ανεμογεννήτρια");
        CheckBox batteryBox = new CheckBox("BATTERY, μπαταρία");
        solarBox.setSelected(site.getAllowed().contains("PV"));
        windBox.setSelected(site.getAllowed().contains("WIND"));
        batteryBox.setSelected(site.getAllowed().contains("BATTERY"));

        VBox form = new VBox(10);
        form.getChildren().add(new Label("Τι επιτρέπεται να χτιστεί εδώ:"));
        form.getChildren().add(solarBox);
        form.getChildren().add(windBox);
        form.getChildren().add(batteryBox);

        Alert window = new Alert(Alert.AlertType.CONFIRMATION);
        window.setTitle("Παράμετροι του " + site.getId());
        window.setHeaderText(null);
        window.setGraphic(null); // no icon
        window.getDialogPane().setContent(form);
        window.showAndWait();
        if (window.getResult() != ButtonType.OK) {
            return;
        }

        List<String> allowed = new ArrayList<>();
        if (solarBox.isSelected()) {
            allowed.add("PV");
        }
        if (windBox.isSelected()) {
            allowed.add("WIND");
        }
        if (batteryBox.isSelected()) {
            allowed.add("BATTERY");
        }
        if (allowed.isEmpty()) {
            showErrors("Δεν άλλαξε τίποτα. Πρέπει να επιτρέπεται τουλάχιστον ένα.", new ArrayList<>());
            return;
        }
        site.setAllowed(allowed);
        hasChanges = true;
    }

    // throws NumberFormatException if the text is not a number
    private double readNumber(TextField field) {
        // not Double.parseDouble, because it accepts texts like "NaN" and "5d"
        double value = new BigDecimal(field.getText().trim()).doubleValue();
        if (Double.isInfinite(value)) { // e.g. 1e999
            throw new NumberFormatException();
        }
        return value;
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
        hasChanges = true;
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
