package gr.ntua.medialab.ui;

import gr.ntua.medialab.Diesel;
import gr.ntua.medialab.FileHandler;
import gr.ntua.medialab.Island;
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
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// The whole window: the summary on the left and the three tabs on the right
public class MainWindow extends BorderPane {
    private static final int MAX_SIZE = 50; // boxes, we draw the whole map after each click so a huge one is slow

    private final FileHandler fileHandler;

    // the island and the plan we work on now, all the tabs use the same ones
    private Island island;
    private Plan plan;
    private boolean hasChanges = false; // did the island change after the last save?
    private boolean hasPlanChanges = false; // the same for the plan

    private final MapView mapView;
    private final ComboBox<String> scenarioBox = new ComboBox<>(); // the dropdown with the scenarios
    private final ComboBox<String> toolBox = new ComboBox<>(); // what a click on the map does
    private final Label toolLabel = new Label(); // a short message next to the tools
    private final TextField budgetField = new TextField();

    // what we are moving right now, both are null if we are not moving anything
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
        this.mapView = new MapView(island, plan);

        VBox summary = createSummary();
        SplitPane splitPane = new SplitPane(summary, createTabs());
        splitPane.setDividerPositions(0.25); // the map needs more space than the summary
        SplitPane.setResizableWithParent(summary, false); // the summary keeps its width when the window grows
        setCenter(splitPane);
        setTop(createMenu());

        updateSummary();
    }

    // ----- 1. The menu -----

    private MenuBar createMenu() {
        MenuItem newItem = new MenuItem("Δημιουργία σεναρίου");
        newItem.setOnAction(event -> createScenario());
        MenuItem loadItem = new MenuItem("Φόρτωση σεναρίου");
        loadItem.setOnAction(event -> scenarioBox.show()); // opens the dropdown on the left
        MenuItem saveItem = new MenuItem("Αποθήκευση σεναρίου");
        saveItem.setOnAction(event -> saveScenario());

        MenuItem loadPlanItem = new MenuItem("Φόρτωση σχεδίου");
        loadPlanItem.setOnAction(event -> loadPlan());
        MenuItem savePlanItem = new MenuItem("Αποθήκευση σχεδίου");
        savePlanItem.setOnAction(event -> savePlan());

        Menu fileMenu = new Menu("Αρχείο");
        fileMenu.getItems().addAll(newItem, loadItem, saveItem, loadPlanItem, savePlanItem);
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

        if (!showForm("Δημιουργία σεναρίου", form)) {
            return;
        }

        String name = nameField.getText().trim();
        if (!isCorrectName(name)) {
            showMessage("Το όνομα πρέπει να έχει μόνο γράμματα, αριθμούς, κενά, - και _.");
            return;
        }
        int width;
        int height;
        double budget;
        try {
            width = Integer.parseInt(widthField.getText().trim());
            height = Integer.parseInt(heightField.getText().trim());
            budget = readNumber(newBudgetField);
        } catch (NumberFormatException e) {
            showMessage("Το πλάτος και το ύψος πρέπει να είναι ακέραιοι, και ο προϋπολογισμός αριθμός.");
            return;
        }
        if (width < 1 || width > MAX_SIZE || height < 1 || height > MAX_SIZE) {
            showMessage("Το πλάτος και το ύψος πρέπει να είναι από 1 έως " + MAX_SIZE + ".");
            return;
        }

        if (budget < 0) {
            showMessage("Ο προϋπολογισμός δεν μπορεί να είναι αρνητικός.");
            return;
        }

        if (!fileHandler.createScenario(name, width, height, budget, sourceBox.getValue())) {
            showErrors("Το σενάριο δεν δημιουργήθηκε.", fileHandler.getErrors());
            return;
        }
        hasChanges = false; // we already asked above, or else loadScenario asks again
        hasPlanChanges = false;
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

    private void loadScenario(String id) {
        // this also runs when we fill the list ourselves, then there is nothing to load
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
        hasPlanChanges = false;
        stopMoving();
        updateSummary();
        mapView.show(island, plan);
    }

    private void saveScenario() {
        if (!fileHandler.saveIsland(island)) {
            showErrors("Το σενάριο δεν αποθηκεύτηκε.", fileHandler.getErrors());
            return;
        }
        hasChanges = false;
        toolLabel.setText("Το σενάριο αποθηκεύτηκε.");
    }

    private void loadPlan() {
        toolLabel.setText(""); // remove the old message
        if (hasPlanChanges && !showQuestion("Το σχέδιο δεν αποθηκεύτηκε. Να συνεχίσω και να χαθεί;")) {
            return;
        }
        ComboBox<String> planBox = new ComboBox<>();
        planBox.getItems().addAll(fileHandler.listPlans());
        if (planBox.getItems().isEmpty()) {
            showMessage("Δεν υπάρχει κανένα αποθηκευμένο σχέδιο.");
            return;
        }
        planBox.setValue(planBox.getItems().get(0));
        if (!showForm("Φόρτωση σχεδίου", new HBox(10, new Label("Ποιο:"), planBox))) {
            return;
        }

        Plan newPlan = fileHandler.loadPlan(planBox.getValue(), island);
        if (newPlan == null) {
            showErrors("Το σχέδιο δεν φορτώθηκε.", fileHandler.getErrors());
            return; // the old plan stays
        }
        plan = newPlan;
        hasPlanChanges = false;
        updateSummary();
        mapView.show(island, plan);
        toolLabel.setText("Το σχέδιο φορτώθηκε.");
    }

    private void savePlan() {
        TextField nameField = new TextField();
        if (!showForm("Αποθήκευση σχεδίου", new HBox(10, new Label("Όνομα:"), nameField))) {
            return;
        }
        String name = nameField.getText().trim();
        if (!isCorrectName(name)) {
            showMessage("Το όνομα πρέπει να έχει μόνο γράμματα, αριθμούς, κενά, - και _.");
            return;
        }
        if (fileHandler.planExists(name) && !showQuestion("Υπάρχει ήδη σχέδιο «" + name + "». Να γραφτεί από πάνω;")) {
            return;
        }
        if (!fileHandler.savePlan(name, plan, island)) {
            showErrors("Το σχέδιο δεν αποθηκεύτηκε.", fileHandler.getErrors());
            return;
        }
        hasPlanChanges = false;
        toolLabel.setText("Το σχέδιο αποθηκεύτηκε.");
    }

    // Asks the user if there are unsaved changes. App also calls it when we press the X
    public boolean canLoseChanges() {
        if (!hasChanges && !hasPlanChanges) {
            return true;
        }
        String text = "Δεν αποθηκεύτηκαν:";
        if (hasChanges) {
            text = text + "\n- οι αλλαγές στο νησί";
        }
        if (hasPlanChanges) {
            text = text + "\n- το σχέδιο";
        }
        return showQuestion(text + "\n\nΝα συνεχίσω και να χαθούν;");
    }

    // ----- 2. The summary on the left -----

    private VBox createSummary() {
        nameLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        nameLabel.setWrapText(true);

        Label helpLabel = new Label("Οδηγίες:\n"
                + "1. Διάλεξε σενάριο από τη λίστα πάνω.\n"
                + "2. Διάλεξε ενέργεια και πάτα ένα κουτί στον χάρτη.\n"
                + "3. Για μετακίνηση πάτα πρώτα τι θα πάει και μετά πού.");
        helpLabel.setWrapText(true);
        helpLabel.setMinHeight(Region.USE_PREF_SIZE); // or else the text is cut in a small window

        VBox summary = new VBox(10); // 10 pixels between the lines
        summary.setPadding(new Insets(15));
        summary.getChildren().addAll(createLoadBox(), nameLabel, budgetLabel, investmentLabel,
                costLabel, renewableLabel, acceptableLabel, helpLabel);
        return summary;
    }

    private HBox createLoadBox() {
        fillScenarioBox();
        // look in the folder every time the list opens, there may be a new scenario
        scenarioBox.setOnShowing(event -> fillScenarioBox());
        scenarioBox.setOnAction(event -> loadScenario(scenarioBox.getValue()));

        Label loadLabel = new Label("Φόρτωση σεναρίου:");
        loadLabel.setMinWidth(Region.USE_PREF_SIZE); // or else the text is cut when there is little space

        HBox loadBox = new HBox(10, loadLabel, scenarioBox); // 10 pixels between them
        loadBox.setAlignment(Pos.CENTER_LEFT);
        return loadBox;
    }

    private void fillScenarioBox() {
        scenarioBox.getItems().setAll(fileHandler.listScenarios());
        scenarioBox.setValue(island.getId());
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

    // Locale.US because Greek Windows would write a comma for the decimals
    private String formatEuro(double amount) {
        return String.format(Locale.US, "%.0f €", amount);
    }

    // ----- 3. The tabs and the editor -----

    private TabPane createTabs() {
        Tab editorTab = new Tab("Επεξεργασία", createEditor());
        Tab simulationTab = new Tab("Προσομοίωση", createSimulation());
        Tab optimizerTab = new Tab("Βελτιστοποίηση", createOptimizer());

        TabPane tabs = new TabPane(editorTab, simulationTab, optimizerTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE); // no X on the tabs
        return tabs;
    }

    // first tab: change the island and choose the plan
    private BorderPane createEditor() {
        toolBox.getItems().addAll("έδαφος: ~ θάλασσα", "έδαφος: . ξηρά", "έδαφος: ^ βουνό", "έδαφος: H οικισμός",
                "βάλε σπίτι (LOAD)", "βάλε πινέζα (sites)", "μετακίνησε", "διαγραφή", "άλλαξε τιμές",
                "χτίσε σε πινέζα (sites)");
        toolBox.setPromptText("διάλεξε");
        toolBox.setOnAction(event -> stopMoving());
        mapView.setOnMouseClicked(event -> clickMap(event.getX(), event.getY()));

        budgetField.setPrefColumnCount(7); // small, so that the messages fit next to it
        Button budgetButton = new Button("Αλλαγή");
        budgetButton.setOnAction(event -> changeBudget());

        HBox tools = new HBox(10);
        tools.setPadding(new Insets(10));
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.getChildren().addAll(new Label("Ενέργεια:"), toolBox,
                new Label("Νέος προϋπολογισμός:"), budgetField, budgetButton, toolLabel);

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
        if (tool.equals("βάλε σπίτι (LOAD)")) {
            addLoad(x, y);
        } else if (tool.equals("βάλε πινέζα (sites)")) {
            addSite(x, y);
        } else if (tool.equals("μετακίνησε")) {
            move(x, y);
        } else if (tool.equals("διαγραφή")) {
            delete(x, y);
        } else if (tool.equals("άλλαξε τιμές")) {
            editParameters(x, y);
        } else if (tool.equals("χτίσε σε πινέζα (sites)")) {
            build(x, y);
        } else {
            paint(x, y, tool.charAt(8)); // the symbol comes right after "έδαφος: "
        }
        mapView.show(island, plan); // show the change
    }

    // All the changes work in the same way: change the island, check it with the rules of the loading,
    // and if this gives back false put the old value back
    private boolean isIslandCorrect() {
        Validator validator = new Validator();
        List<ValidationError> errors = validator.checkIsland(island);
        if (!errors.isEmpty()) {
            showErrors("Δεν άλλαξε τίποτα.", errors);
            return false;
        }
        return true;
    }

    private void paint(int x, int y, char symbol) {
        toolLabel.setText(""); // remove the old message
        char oldTerrain = island.getMap().getTerrain(x, y);
        island.getMap().setTerrain(x, y, symbol);
        if (!isIslandCorrect()) {
            island.getMap().setTerrain(x, y, oldTerrain); // put the old one back
            return;
        }
        hasChanges = true;
    }

    private void addLoad(int x, int y) {
        toolLabel.setText(""); // remove the old message
        List<String> categories = new ArrayList<>(island.getDays().get(0).getCategories());
        if (categories.isEmpty()) {
            showMessage("Δεν υπάρχει κατηγορία φορτίου στα CSV.");
            return;
        }
        // the user can change the category and the scale later, with "άλλαξε τιμές"
        Load load = new Load(createId("v"), x, y, categories.get(0), 0.1);
        island.getUnits().add(load);
        if (!isIslandCorrect()) {
            island.getUnits().remove(load);
            return;
        }
        hasChanges = true;
        toolLabel.setText("Μπήκε το " + load.getId() + ".");
    }

    private void addSite(int x, int y) {
        toolLabel.setText(""); // remove the old message
        Site site = new Site(createId("s"), x, y, List.of("PV", "WIND", "BATTERY")); // everything is allowed
        island.getSites().add(site);
        if (!isIslandCorrect()) {
            island.getSites().remove(site);
            return;
        }
        hasChanges = true;
        toolLabel.setText("Μπήκε το " + site.getId() + ".");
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

    // needs two clicks: the first one takes something, the second one puts it down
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

        if (movingUnit != null) {
            int oldX = movingUnit.getX();
            int oldY = movingUnit.getY();
            movingUnit.setPosition(x, y);
            if (!isIslandCorrect()) {
                movingUnit.setPosition(oldX, oldY);
                return; // we are still moving it, the user can click somewhere else
            }
        }
        if (movingSite != null) {
            int oldX = movingSite.getX();
            int oldY = movingSite.getY();
            movingSite.setPosition(x, y);
            if (!isIslandCorrect()) {
                movingSite.setPosition(oldX, oldY);
                return;
            }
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
            toolLabel.setText("Σβήστηκε το " + site.getId() + ".");
            if (plan.getUnit(site.getId()) != null) {
                toolLabel.setText("Σβήστηκε το " + site.getId() + " και ό,τι είχε πάνω του.");
                hasPlanChanges = true;
            }
            plan.remove(site.getId()); // nothing can be built there any more
            updateSummary();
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
        form.addRow(0, new Label("pmin:"), pminField);
        form.addRow(1, new Label("pmax:"), pmaxField);
        form.addRow(2, new Label("fuel:"), fuelField);
        form.addRow(3, new Label("co2:"), co2Field);
        form.addRow(4, new Label("start:"), startField);

        if (!showForm("Παράμετροι του " + diesel.getId(), form)) {
            return;
        }

        Diesel newDiesel;
        try {
            newDiesel = new Diesel(diesel.getId(), diesel.getX(), diesel.getY(), readNumber(pminField),
                    readNumber(pmaxField), readNumber(fuelField), readNumber(co2Field), readNumber(startField));
        } catch (NumberFormatException e) {
            showMessage("Δεν άλλαξε τίποτα. Όλες οι τιμές πρέπει να είναι αριθμοί, π.χ. 0.75.");
            return;
        }
        replaceUnit(diesel, newDiesel);
    }

    private void editLoad(Load load) {
        ComboBox<String> categoryBox = new ComboBox<>();
        categoryBox.getItems().addAll(island.getDays().get(0).getCategories());
        categoryBox.setValue(load.getCategory());
        TextField scaleField = new TextField(String.valueOf(load.getScale()));

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("category:"), categoryBox);
        form.addRow(1, new Label("scale:"), scaleField);

        if (!showForm("Παράμετροι του " + load.getId(), form)) {
            return;
        }

        Load newLoad;
        try {
            newLoad = new Load(load.getId(), load.getX(), load.getY(), categoryBox.getValue(), readNumber(scaleField));
        } catch (NumberFormatException e) {
            showMessage("Δεν άλλαξε τίποτα. Το scale πρέπει να είναι αριθμός, π.χ. 0.75.");
            return;
        }
        replaceUnit(load, newLoad);
    }

    // swaps the old unit with the new one, but only if the island is still correct
    private void replaceUnit(Unit oldUnit, Unit newUnit) {
        int position = island.getUnits().indexOf(oldUnit);
        island.getUnits().set(position, newUnit);
        if (!isIslandCorrect()) {
            island.getUnits().set(position, oldUnit); // put the old one back
            return;
        }
        hasChanges = true;
    }

    private void editSite(Site site) {
        CheckBox solarBox = new CheckBox("PV");
        CheckBox windBox = new CheckBox("WIND");
        CheckBox batteryBox = new CheckBox("BATTERY");
        solarBox.setSelected(site.getAllowed().contains("PV"));
        windBox.setSelected(site.getAllowed().contains("WIND"));
        batteryBox.setSelected(site.getAllowed().contains("BATTERY"));

        VBox form = new VBox(10, new Label("Τι επιτρέπεται να χτιστεί εδώ:"), solarBox, windBox, batteryBox);

        if (!showForm("Παράμετροι του " + site.getId(), form)) {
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
            showMessage("Δεν άλλαξε τίποτα. Πρέπει να επιτρέπεται τουλάχιστον ένα.");
            return;
        }
        site.setAllowed(allowed);
        hasChanges = true;

        Unit built = plan.getUnit(site.getId());
        if (built != null && !allowed.contains(built.getType())) {
            plan.remove(site.getId());
            hasPlanChanges = true;
            updateSummary();
            showMessage("Το " + built.getId() + " έφυγε από το " + site.getId() + ", γιατί δεν επιτρέπεται πια εκεί.");
        }
    }

    // choose what to build on a site, this changes the plan and not the island
    private void build(int x, int y) {
        toolLabel.setText(""); // remove the old message
        Site site = island.getSiteAt(x, y);
        if (site == null) {
            toolLabel.setText("Χτίζεις μόνο πάνω σε πινέζα.");
            return;
        }

        // only what is allowed here. Line 0 of the list is "τίποτα", so choices starts with a null
        List<Unit> choices = new ArrayList<>();
        ComboBox<String> unitBox = new ComboBox<>();
        choices.add(null);
        unitBox.getItems().add("τίποτα");
        for (Unit unit : island.getCatalog()) {
            if (site.getAllowed().contains(unit.getType())) {
                choices.add(unit);
                unitBox.getItems().add(unit.getId() + ", " + unit.getType() + ", " + formatEuro(unit.getCapex()));
            }
        }
        unitBox.getSelectionModel().select(choices.indexOf(plan.getUnit(site.getId()))); // what is there now

        if (!showForm("Χτίσιμο στο " + site.getId(), new HBox(10, new Label("Τι να χτιστεί:"), unitBox))) {
            return;
        }
        Unit chosen = choices.get(unitBox.getSelectionModel().getSelectedIndex());
        if (chosen == null) {
            plan.remove(site.getId());
        } else {
            plan.build(site.getId(), chosen);
        }
        hasPlanChanges = true;
        updateSummary();
    }

    private void changeBudget() {
        double budget;
        try {
            budget = readNumber(budgetField);
        } catch (NumberFormatException e) {
            budget = -1; // not a number, so show the message below
        }
        if (budget < 0) {
            showMessage("Ο προϋπολογισμός πρέπει να είναι αριθμός από 0 και πάνω, π.χ. 900000.");
            return;
        }
        island.setBudget(budget);
        hasChanges = true;
        budgetField.clear();
        updateSummary();
    }

    // ----- 4. Pop-ups and forms -----

    private void showMessage(String text) {
        Alert alert = new Alert(Alert.AlertType.ERROR, text);
        alert.setTitle("Σφάλμα");
        alert.setHeaderText(null);
        alert.setGraphic(null); // no icon
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE); // or else a long message is cut
        alert.showAndWait();
    }

    // all the errors together, one in each line
    private void showErrors(String title, List<ValidationError> errors) {
        String text = title + "\n";
        for (ValidationError error : errors) {
            text = text + "\n" + error;
        }
        showMessage(text);
    }

    // gives back true for Yes
    private boolean showQuestion(String text) {
        Alert question = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.YES, ButtonType.NO);
        question.setTitle("Ερώτηση");
        question.setHeaderText(null);
        question.setGraphic(null); // no icon
        question.showAndWait();
        return question.getResult() == ButtonType.YES;
    }

    // a small window with our own fields, gives back true if the user pressed OK
    private boolean showForm(String title, Pane form) {
        Alert window = new Alert(Alert.AlertType.CONFIRMATION);
        window.setTitle(title);
        window.setHeaderText(null);
        window.setGraphic(null); // no icon
        window.getDialogPane().setContent(form);
        window.showAndWait();
        return window.getResult() == ButtonType.OK;
    }

    // careful: throws NumberFormatException if the text is not a number
    private double readNumber(TextField field) {
        // not Double.parseDouble, because it accepts texts like "NaN" and "5d"
        double value = new BigDecimal(field.getText().trim()).doubleValue();
        if (Double.isInfinite(value)) { // e.g. 1e999
            throw new NumberFormatException();
        }
        return value;
    }

    // ----- 5. The simulation and the optimizer tabs -----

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
}
