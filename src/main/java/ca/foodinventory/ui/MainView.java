package ca.foodinventory.ui;

import ca.foodinventory.database.DatabaseManager;
import ca.foodinventory.service.AppVersionService;
import ca.foodinventory.service.ProductApiClient;
import ca.foodinventory.service.ProtectedPasswordApiClient;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import ca.foodinventory.dao.SettingsDao;
import javafx.scene.control.*;

import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.function.Supplier;

public class MainView {

    private final BorderPane root = new BorderPane();
    private final SettingsDao settingsDao = new SettingsDao();
    private final ProductApiClient productApiClient = new ProductApiClient();
    private final ProtectedPasswordApiClient protectedPasswordApiClient =
            new ProtectedPasswordApiClient();
    private final Runnable switchStoreAction;

    private final Deque<Node> navigationHistory = new ArrayDeque<>();
    private final Circle databaseStatusDot = new Circle(6);
    private final Label databaseStatusLabel = new Label("Database: Checking...");
    private Button backButton;

    public MainView() {
        this(null);
    }

    public MainView(Runnable switchStoreAction) {
        this.switchStoreAction = switchStoreAction;
    }

    public BorderPane getView() {
        root.getStyleClass().add("root-dark");

        root.setLeft(buildSidebar());
        root.setBottom(buildStatusBar());
        showHomeScreen();
        refreshDatabaseConnectionStatus();

        return root;
    }

    private HBox buildStatusBar() {
        HBox statusBar = new HBox(10);
        statusBar.getStyleClass().add("status-bar");
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.setPadding(new Insets(6, 12, 6, 12));

        Label statusLabel = new Label("Ready");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        databaseStatusDot.getStyleClass().add("database-status-checking");
        databaseStatusLabel.getStyleClass().add("database-status-label");
        HBox databaseStatus = new HBox(7, databaseStatusDot, databaseStatusLabel);
        databaseStatus.setAlignment(Pos.CENTER_LEFT);

        Label versionLabel = new Label(
                AppVersionService.getDisplayVersion()
        );

        statusBar.getChildren().addAll(
                statusLabel,
                spacer,
                databaseStatus,
                versionLabel
        );

        return statusBar;
    }

    private void refreshDatabaseConnectionStatus() {
        setDatabaseStatus("database-status-checking", "Database: Checking...");

        Task<DatabaseStatus> task = new Task<>() {
            @Override
            protected DatabaseStatus call() throws Exception {
                return checkDatabaseConnection();
            }
        };

        task.setOnSucceeded(event -> {
            DatabaseStatus status = task.getValue();
            setDatabaseStatus(
                    status.connected()
                            ? "database-status-connected"
                            : "database-status-disconnected",
                    status.message()
            );
        });

        task.setOnFailed(event -> setDatabaseStatus(
                "database-status-disconnected",
                "Database: Not connected"
        ));

        Thread thread = new Thread(task, "database-status-check");
        thread.setDaemon(true);
        thread.start();
    }

    private DatabaseStatus checkDatabaseConnection() throws Exception {
        if (DatabaseManager.isApiDatabase()) {
            productApiClient.findAllActiveProducts();
            return new DatabaseStatus(true, "Database: Cloud API connected");
        }

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT 1");
             ResultSet ignored = statement.executeQuery()) {

            return new DatabaseStatus(
                    true,
                    "Database: " + DatabaseManager.getActiveDatabaseModeLabel() + " connected"
            );
        }
    }

    private void setDatabaseStatus(String styleClass, String message) {
        databaseStatusDot.getStyleClass().removeAll(
                "database-status-checking",
                "database-status-connected",
                "database-status-disconnected"
        );
        databaseStatusDot.getStyleClass().add(styleClass);
        databaseStatusLabel.setText(message);
    }

    private VBox buildSidebar() {
        VBox menu = new VBox(10);
        menu.getStyleClass().add("side-menu");

        InputStream logoStream = getClass().getResourceAsStream("/images/logo.png");

        ImageView logo = new ImageView();

        if (logoStream != null) {
            logo.setImage(new Image(logoStream));
            logo.setFitWidth(110);
            logo.setPreserveRatio(true);
            logo.setSmooth(true);
        }

        VBox logoBox = new VBox(logo);
        logoBox.setAlignment(Pos.CENTER);
        logoBox.setPadding(new Insets(0, 0, 15, 0));

        Button homeButton = createMenuButton("Home", this::goHome);

        backButton = createMenuButton("Back", this::goBack);
        backButton.setDisable(true);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        menu.getChildren().addAll(
                logoBox,
                homeButton,
                backButton,
                spacer
        );

        if (switchStoreAction != null && DatabaseManager.isLocationLoginRequired()) {
            Button switchStoreButton = createMenuButton("Switch Store", this::confirmSwitchStore);
            switchStoreButton.getStyleClass().add("menu-secondary-button");
            menu.getChildren().add(switchStoreButton);
        }

        return menu;
    }

    private void showHomeScreen() {
        navigationHistory.clear();

        VBox page = buildHomeScreen();
        showView(createDashboardScrollPane(page), false);
    }

    private VBox buildHomeScreen() {

        VBox page = new VBox(24);
        page.getStyleClass().add("dashboard-home");
        page.setPadding(new Insets(34, 42, 34, 42));
        page.setAlignment(Pos.TOP_LEFT);

        Label title = new Label("StoreOps Manager");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label(
                "Back-office workflows for inventory, purchasing, production, reporting, and labour."
        );
        subtitle.getStyleClass().add("dashboard-subtitle");
        subtitle.setWrapText(true);

        HBox statusRow = new HBox(
                10,
                createStatusPill("Version " + AppVersionService.getDisplayVersion()),
                createStatusPill(DatabaseManager.getActiveDatabaseModeLabel()),
                createStatusPill(getLocationStatusText())
        );
        statusRow.getStyleClass().add("dashboard-status-row");
        statusRow.setAlignment(Pos.CENTER_LEFT);

        page.getChildren().addAll(
                title,
                subtitle,
                statusRow,
                createDashboardSection(
                        "Inventory & Purchasing",
                        createDashboardCard(
                                "Food Department",
                                "Products, invoices, counts, valuation, and order guides.",
                                this::showFoodMenu
                        ),
                        createDashboardCard(
                                "Alcohol Department",
                                "Inventory, invoices, profiles, sales mappings, and variance.",
                                this::showAlcoholMenu
                        ),
                        createDashboardCard(
                                "Supplies Department",
                                "Supplies products, purchasing, counts, and ordering.",
                                this::showSuppliesMenu
                        )
                ),
                createDashboardSection(
                        "Operations Planning",
                        createDashboardCard(
                                "Production",
                                "Prep planning, POS usage imports, freezer pull, and setup.",
                                this::showProductionMenu
                        ),
                        createDashboardCard(
                                "Reporting",
                                "Sales entry, invoice history, valuation, and weekly cost reports.",
                                this::showReportingMenu
                        )
                ),
                createDashboardSection(
                        "Labour",
                        createDashboardCard(
                                "Labour Management",
                                "Hours, daily labour cost, tip pool, and payout breakdowns.",
                                this::showLabourMenu
                        )
                ),
                createDashboardSection(
                        "Administration",
                        createDashboardCard(
                                "POS Catalog / PLUs",
                                "Choose MICROS or SYMPHONY to maintain POS items and mappings.",
                                this::showPosCatalogMenu
                        ),
                        createDashboardCard(
                                "System",
                                "Backup, restore, update checks, and administrator tools.",
                                this::showSystemMenu
                        ),
                        createDashboardCard(
                                "About",
                                "Version, database mode, and signed-in store details.",
                                this::showAboutDialog
                        )
                )
        );

        return page;
    }

    private Label createStatusPill(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("dashboard-status-pill");
        return label;
    }

    private VBox createDashboardSection(String titleText, Button... cards) {
        Label title = new Label(titleText);
        title.getStyleClass().add("dashboard-section-title");

        TilePane tilePane = new TilePane();
        tilePane.getStyleClass().add("dashboard-card-grid");
        tilePane.setHgap(14);
        tilePane.setVgap(14);
        tilePane.setPrefColumns(3);
        tilePane.getChildren().addAll(cards);

        VBox section = new VBox(10, title, tilePane);
        section.getStyleClass().add("dashboard-section");
        section.setMaxWidth(Double.MAX_VALUE);
        return section;
    }

    private Button createDashboardCard(String titleText, String descriptionText, Runnable action) {
        Label title = new Label(titleText);
        title.getStyleClass().add("dashboard-card-title");
        title.setWrapText(true);

        Label description = new Label(descriptionText);
        description.getStyleClass().add("dashboard-card-description");
        description.setWrapText(true);

        VBox content = new VBox(8, title, description);
        content.setAlignment(Pos.TOP_LEFT);
        content.setMouseTransparent(true);

        Button button = new Button();
        button.getStyleClass().add("dashboard-card");
        button.setGraphic(content);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setPrefSize(280, 118);
        button.setMinSize(260, 112);
        button.setMaxSize(Double.MAX_VALUE, 126);
        button.setOnAction(e -> runUiAction(titleText, action));
        return button;
    }

    private String getLocationStatusText() {
        String locationName = DatabaseManager.getConfiguredLocationName();
        if (locationName == null || locationName.isBlank()) {
            return "Store not signed in";
        }
        return "Store: " + locationName;
    }

    private void showFoodMenu() {

        showSectionMenu(
                "Food Department",

                createDashboardCard(
                        "Products",
                        "Maintain active products, pack sizes, units, categories, and costs.",
                        () -> showView(new ProductsView("FOOD").getView())
                ),

                createDashboardCard(
                        "Import Invoice",
                        "Import supplier invoices, review lines, and update product costs.",
                        () -> showView(new ImportInvoiceView().getView())
                ),

                createDashboardCard(
                        "Manual Invoice",
                        "Enter purchases manually when an import file is not available.",
                        () -> showView(new ManualInvoiceView("FOOD").getView())
                ),

                createDashboardCard(
                        "Count Templates",
                        "Build and maintain count sheets by section and product order.",
                        () -> showView(new InventoryCountTemplatesView("FOOD").getView())
                ),

                createDashboardCard(
                        "Inventory Counts",
                        "Start counts, enter quantities, complete counts, and print sheets.",
                        () -> showView(new InventoryCountsView("FOOD").getView())
                ),

                createDashboardCard(
                        "Order Guide",
                        "Generate ordering needs from the current inventory cycle.",
                        () -> showView(new OrderGuideView("FOOD").getView())
                )
        );
    }

    private void showAlcoholMenu() {

        showSectionMenu(
                "Alcohol Department",

                createDashboardCard(
                        "Manual Invoice",
                        "Enter alcohol invoices with HST, deposits, and adjustments.",
                        () -> showView(new AlcoholManualInvoiceView().getView())
                ),

                createDashboardCard(
                        "Products",
                        "Maintain alcohol products, profiles, costs, and count settings.",
                        () -> showView(new ProductsView("ALCOHOL").getView())
                ),

                createDashboardCard(
                        "Count Templates",
                        "Organize alcohol count sheets by area, shelf, and product.",
                        () -> showView(new InventoryCountTemplatesView("ALCOHOL").getView())
                ),

                createDashboardCard(
                        "Inventory Counts",
                        "Enter bottle, keg, weighted, and standard alcohol counts.",
                        () -> showView(new InventoryCountsView("ALCOHOL").getView())
                ),

                createDashboardCard(
                        "Order Guide",
                        "Build alcohol order guides from completed inventory counts.",
                        () -> showView(new OrderGuideView("ALCOHOL").getView())
                ),

                createDashboardCard(
                        "Sales Mappings",
                        "Choose MICROS or SYMPHONY to map sold items to alcohol inventory.",
                        this::showAlcoholSalesMappingsMenu
                ),

                createDashboardCard(
                        "Variance Report",
                        "Compare actual alcohol usage against mapped POS sales usage.",
                        () -> showView(new AlcoholVarianceReportView().getView())
                )
        );
    }

    private void showSuppliesMenu() {

        showSectionMenu(
                "Supplies Department",

                createDashboardCard(
                        "Manual Invoice",
                        "Enter supplies invoices and update product purchase costs.",
                        () -> showView(new ManualInvoiceView("SUPPLIES").getView())
                ),

                createDashboardCard(
                        "Products",
                        "Maintain supplies products, categories, units, and costs.",
                        () -> showView(new ProductsView("SUPPLIES").getView())
                ),

                createDashboardCard(
                        "Count Templates",
                        "Build reusable count sheets for supplies categories.",
                        () -> showView(new InventoryCountTemplatesView("SUPPLIES").getView())
                ),

                createDashboardCard(
                        "Inventory Counts",
                        "Enter supplies counts and complete count periods.",
                        () -> showView(new InventoryCountsView("SUPPLIES").getView())
                ),

                createDashboardCard(
                        "Order Guide",
                        "Generate supplies ordering needs from current counts.",
                        () -> showView(new OrderGuideView("SUPPLIES").getView())
                )
        );
    }

    private void showAlcoholSalesMappingsMenu() {
        showSectionMenu(
                "Alcohol Sales Mappings",
                createDashboardCard(
                        "MICROS (PLU numbers)",
                        "Map numbered MICROS sales items to the alcohol products they use.",
                        () -> showView(new AlcoholSalesMappingsView(false))
                ),
                createDashboardCard(
                        "SYMPHONY (item names)",
                        "Map SYMPHONY item names to the alcohol products they use.",
                        () -> showView(new AlcoholSalesMappingsView(true))
                )
        );
    }

    private void showPosCatalogMenu() {
        showSectionMenu(
                "POS Catalog / PLUs",
                createDashboardCard(
                        "MICROS",
                        "Legacy PLUs, catalog import, and production-profile assignments.",
                        () -> showView(new PosMenuItemsView())
                ),
                createDashboardCard(
                        "SYMPHONY",
                        "POS item names, report discovery, and production-profile assignments.",
                        () -> showView(new NewPosCatalogView())
                )
        );
    }

    private void showProductionMenu() {

        showSectionMenu(
                "Production",

                createDashboardCard(
                        "Production Items",
                        "Maintain prep items, units, stations, and yield factors.",
                        () -> showView(new ProductionItemsView())
                ),

                createDashboardCard(
                        "Production Stations",
                        "Organize prep work by station for clearer production sheets.",
                        () -> showView(new ProductionStationsView())
                ),

                createDashboardCard(
                        "Production Profiles",
                        "Map sold items to prep requirements and quantities.",
                        () -> showView(new ProductionProfilesView())
                ),

                createDashboardCard(
                        "Product Mappings",
                        "Connect production items to inventory products for usage reporting.",
                        () -> showView(new ProductionItemProductMappingsView())
                ),

                createDashboardCard(
                        "Weekly Production",
                        "Generate and review weekly prep from imported POS usage.",
                        () -> showView(new WeeklyProductionView())
                ),

                createDashboardCard(
                        "Freezer Pull",
                        "Plan freezer pull quantities across the operating week.",
                        () -> showView(new FreezerPullView())
                )
        );
    }

    private void openScheduleGenerator() {
        Stage stage = new Stage();
        if (root.getScene() != null) stage.initOwner(root.getScene().getWindow());
        stage.setTitle("Schedule Generator — Draft");
        Scene scene = WindowSizing.scene(new ScheduleGeneratorDraftView(), 1320, 820, stage.getOwner());
        var stylesheet = getClass().getResource("/style.css");
        if (stylesheet != null) scene.getStylesheets().add(stylesheet.toExternalForm());
        stage.setScene(scene);
        WindowSizing.fitAndCenter(stage, 1320, 820);
        stage.show();
    }

    private void showLabourMenu() {

        showSectionMenu(
                "Labour Management",

                // Restore this card when the Schedule Generator is ready for managers.
                /*
                createDashboardCard(
                        "Schedule Generator — Draft",
                        "Preview weekly demand, staffing blocks, and labour budgets from two POS reports.",
                        this::openScheduleGenerator
                ),
                */

                createDashboardCard(
                        "Labour Hours",
                        "Open saved weeks and enter shift hours in a spreadsheet layout.",
                        () -> showView(new LabourHoursView())
                ),

                createDashboardCard(
                        "Daily Labour Cost",
                        "Track daily net sales, labour dollars, and labour percentages.",
                        () -> showView(new DailyLabourView())
                ),

                createDashboardCard(
                        "Tip Pool",
                        "Allocate daily tip pool amounts from eligible employee hours.",
                        () -> showView(new TipPoolView())
                ),

                createDashboardCard(
                        "Tip Pool Breakdown",
                        "Calculate payout totals, deductions, and printable summaries.",
                        () -> showView(new TipPoolBreakdownView())
                ),

                createDashboardCard(
                        "Labour Setup",
                        "Configure positions, employees, wages, targets, and deductions.",
                        () -> showLabourSetupProtectedView(() -> new LabourSetupView())
                )
        );
    }

    private void showReportingMenu() {

        showSectionMenu(
                "Reporting",

                createDashboardCard(
                        "Invoice History",
                        "Review saved invoices, category breakdowns, and purchase history.",
                        () -> showView(new InvoiceHistoryView().getView())
                ),

                createDashboardCard(
                        "Inventory Valuation",
                        "Value completed counts by department, category, and period.",
                        () -> showView(new InventoryValuationView().getView())
                ),

                createDashboardCard(
                        "Sales",
                        "Import POS sales reports and maintain reporting-period totals.",
                        () -> showView(new SalesEntryView().getView())
                )
        );
    }

    private void showSectionMenu(String titleText, Button... buttons) {

        VBox page = new VBox(20);
        page.getStyleClass().add("dashboard-home");
        page.setPadding(new Insets(34, 42, 34, 42));
        page.setAlignment(Pos.TOP_LEFT);

        Label title = new Label(titleText);
        title.getStyleClass().add("page-title");

        Label subtitle = new Label(sectionSubtitle(titleText));
        subtitle.getStyleClass().add("dashboard-subtitle");
        subtitle.setWrapText(true);

        TilePane grid = new TilePane();
        grid.getStyleClass().add("dashboard-card-grid");
        grid.setHgap(14);
        grid.setVgap(14);
        grid.setPrefColumns(3);
        grid.getChildren().addAll(buttons);

        page.getChildren().addAll(title, subtitle, grid);

        showView(createDashboardScrollPane(page));
    }

    private ScrollPane createDashboardScrollPane(Node content) {
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.getStyleClass().add("dashboard-home-scroll");
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return scrollPane;
    }

    private String sectionSubtitle(String titleText) {
        return switch (titleText) {
            case "Food Department" -> "Manage food products, invoices, inventory counts, valuation, and ordering.";
            case "Alcohol Department" -> "Manage alcohol purchasing, inventory, profiles, order guides, and variance.";
            case "Supplies Department" -> "Manage supplies purchasing, counts, products, and order guides.";
            case "Production" -> "Maintain production setup and generate prep planning from POS usage.";
            case "Labour Management" -> "Track hours, labour cost, tip pool allocation, and payout breakdowns.";
            case "Reporting" -> "Review invoices, import sales, and produce cost-control reporting.";
            case "POS Catalog / PLUs" -> "Choose the POS system whose catalog you want to maintain.";
            case "Alcohol Sales Mappings" -> "Choose the POS system used by the sales report you want to map.";
            default -> "Choose a workflow to continue.";
        };
    }

    private Button createMenuButton(String text, Runnable action) {

        Button button = new Button(text);

        button.getStyleClass().add("menu-button");

        button.setOnAction(e -> runUiAction(text, action));

        return button;
    }

    private Button createDashboardButton(String text, Runnable action) {

        Button button = new Button(text);

        button.getStyleClass().add("dashboard-button");

        button.setPrefWidth(300);
        button.setPrefHeight(150);

        button.setOnAction(e -> runUiAction(text, action));

        return button;
    }

    private void runUiAction(String actionName, Runnable action) {
        try {
            action.run();
        } catch (Exception ex) {
            ex.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(actionName);
            alert.setHeaderText("Unable to open " + actionName);
            alert.setContentText(getRootCauseMessage(ex));

            TextArea details = new TextArea(getStackTrace(ex));
            details.setEditable(false);
            details.setWrapText(false);
            details.setMaxWidth(Double.MAX_VALUE);
            details.setMaxHeight(Double.MAX_VALUE);
            GridPane.setVgrow(details, Priority.ALWAYS);
            GridPane.setHgrow(details, Priority.ALWAYS);

            GridPane expandableContent = new GridPane();
            expandableContent.setMaxWidth(Double.MAX_VALUE);
            expandableContent.add(new Label("Details:"), 0, 0);
            expandableContent.add(details, 0, 1);

            alert.getDialogPane().setExpandableContent(expandableContent);
            alert.getDialogPane().setExpanded(true);
            alert.getDialogPane().setPrefWidth(760);
            alert.showAndWait();
        }
    }

    private String getRootCauseMessage(Throwable throwable) {
        Throwable rootCause = throwable;
        while (rootCause.getCause() != null) {
            rootCause = rootCause.getCause();
        }

        String message = rootCause.getMessage();
        if (message == null || message.isBlank()) {
            return rootCause.getClass().getSimpleName();
        }

        return rootCause.getClass().getSimpleName() + ": " + message;
    }

    private String getStackTrace(Throwable throwable) {
        StringWriter writer = new StringWriter();
        throwable.printStackTrace(new PrintWriter(writer));
        return writer.toString();
    }

    private void showComingSoon(String featureName) {
        showComingSoon(featureName, "Operations Manager");
    }

    private void showComingSoon(String featureName, String areaName) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(featureName);
        alert.setHeaderText(featureName);
        alert.setContentText(featureName + " will be added in a future " + areaName + " update.");
        alert.showAndWait();
    }

    private void showAboutDialog() {
        Dialog<Void> dialog = new Dialog<>();
        if (root.getScene() != null && root.getScene().getWindow() != null) {
            dialog.initOwner(root.getScene().getWindow());
        }
        dialog.setTitle("About StoreOps Manager");
        applyDialogStyles(dialog.getDialogPane());
        dialog.setHeaderText("StoreOps Manager");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        GridPane details = new GridPane();
        details.setHgap(16);
        details.setVgap(10);
        details.setPadding(new Insets(8, 0, 0, 0));

        addAboutRow(details, 0, "Version", AppVersionService.getDisplayVersion());
        addAboutRow(details, 1, "Database", DatabaseManager.getActiveDatabaseModeLabel());
        addAboutRow(details, 2, "Store", getLocationStatusText().replace("Store: ", ""));
        addAboutRow(details, 3, "Scope", "Inventory, purchasing, production, reporting, and labour operations");

        Label note = new Label(
                "Built to standardize recurring back-office workflows and reduce manual spreadsheet work."
        );
        note.setWrapText(true);
        note.setMaxWidth(420);
        note.setStyle("-fx-text-fill: #202020;");

        VBox content = new VBox(14, details, note);
        content.setPrefWidth(WindowSizing.width(460));
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private void confirmSwitchStore() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        if (root.getScene() != null && root.getScene().getWindow() != null) {
            alert.initOwner(root.getScene().getWindow());
        }
        alert.setTitle("Switch Store");
        applyDialogStyles(alert.getDialogPane());
        alert.setHeaderText("Switch to a different store?");
        alert.setContentText("You will return to Store Login. Unsaved work on the current screen should be saved first.");

        ButtonType switchButton = new ButtonType("Switch Store", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(switchButton, cancelButton);

        if (alert.showAndWait().orElse(cancelButton) == switchButton) {
            switchStoreAction.run();
        }
    }

    private void applyDialogStyles(DialogPane pane) {
        String stylesheet = getClass().getResource("/style.css") == null
                ? null
                : getClass().getResource("/style.css").toExternalForm();
        if (stylesheet != null && !pane.getStylesheets().contains(stylesheet)) {
            pane.getStylesheets().add(stylesheet);
        }
        if (!pane.getStyleClass().contains("standard-dialog")) {
            pane.getStyleClass().add("standard-dialog");
        }
    }

    private void addAboutRow(GridPane details, int row, String labelText, String valueText) {
        Label label = new Label(labelText + ":");
        label.setStyle("-fx-text-fill: #202020; -fx-font-weight: bold;");

        Label value = new Label(valueText == null || valueText.isBlank() ? "Not configured" : valueText);
        value.setWrapText(true);
        value.setStyle("-fx-text-fill: #202020;");

        details.add(label, 0, row);
        details.add(value, 1, row);
    }

    private void showSystemMenu() {
        showAdminProtectedView("System", () -> new SystemView().getView());
    }

    private void showLabourSetupProtectedView(Supplier<Node> protectedViewSupplier) {
        if (isProtectedPasswordInitialized(ProtectedPasswordApiClient.LABOUR_SETUP_SCOPE)) {
            showAdminProtectedView(
                    "Labour Setup",
                    "Labour Setup",
                    () -> isProtectedPasswordInitialized(ProtectedPasswordApiClient.LABOUR_SETUP_SCOPE),
                    password -> setProtectedPassword(ProtectedPasswordApiClient.LABOUR_SETUP_SCOPE, password),
                    password -> verifyProtectedPassword(ProtectedPasswordApiClient.LABOUR_SETUP_SCOPE, password),
                    protectedViewSupplier
            );
            return;
        }

        Optional<String> temporaryPassword = promptPassword(
                "Labour Setup Login",
                "Enter the temporary Labour Setup password."
        );
        if (temporaryPassword.isEmpty()) {
            return;
        }

        if (!verifyProtectedPassword(
                ProtectedPasswordApiClient.LABOUR_SETUP_SCOPE,
                temporaryPassword.get()
        )) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Invalid Password");
            alert.showAndWait();
            return;
        }

        Optional<String> newPassword = promptNewPassword(
                "Create Labour Setup Password",
                DatabaseManager.isApiDatabase()
                        ? "Create a new Labour Setup password for this signed-in store."
                        : "Create a new Labour Setup password for this PC."
        );
        if (newPassword.isEmpty()) {
            return;
        }

        setProtectedPassword(ProtectedPasswordApiClient.LABOUR_SETUP_SCOPE, newPassword.get());

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText("Password Created");
        alert.showAndWait();

        showView(protectedViewSupplier.get());
    }

    private void showAdminProtectedView(String viewName, Supplier<Node> protectedViewSupplier) {
        showAdminProtectedView(
                viewName,
                "Administrator",
                () -> isProtectedPasswordInitialized(ProtectedPasswordApiClient.ADMIN_SCOPE),
                password -> setProtectedPassword(ProtectedPasswordApiClient.ADMIN_SCOPE, password),
                password -> verifyProtectedPassword(ProtectedPasswordApiClient.ADMIN_SCOPE, password),
                protectedViewSupplier
        );
    }

    private boolean isProtectedPasswordInitialized(String scope) {
        if (DatabaseManager.isApiDatabase()) {
            return protectedPasswordApiClient.isPasswordInitialized(scope);
        }

        if (ProtectedPasswordApiClient.LABOUR_SETUP_SCOPE.equals(scope)) {
            return settingsDao.isLabourSetupPasswordInitialized();
        }

        return settingsDao.isPasswordInitialized();
    }

    private boolean verifyProtectedPassword(String scope, String password) {
        if (DatabaseManager.isApiDatabase()) {
            return protectedPasswordApiClient.verifyPassword(scope, password);
        }

        if (ProtectedPasswordApiClient.LABOUR_SETUP_SCOPE.equals(scope)) {
            return settingsDao.isLabourSetupPasswordInitialized()
                    ? settingsDao.verifyLabourSetupPassword(password)
                    : settingsDao.verifyDefaultLabourSetupPassword(password);
        }

        return settingsDao.verifyPassword(password);
    }

    private void setProtectedPassword(String scope, String password) {
        if (DatabaseManager.isApiDatabase()) {
            protectedPasswordApiClient.setPassword(scope, password);
            return;
        }

        if (ProtectedPasswordApiClient.LABOUR_SETUP_SCOPE.equals(scope)) {
            settingsDao.setLabourSetupPassword(password);
        } else {
            settingsDao.setPassword(password);
        }
    }

    private void showAdminProtectedView(
            String viewName,
            String passwordLabel,
            Supplier<Boolean> passwordInitializedSupplier,
            java.util.function.Consumer<String> passwordSetter,
            java.util.function.Predicate<String> passwordVerifier,
            Supplier<Node> protectedViewSupplier
    ) {

        if (!passwordInitializedSupplier.get()) {

            Optional<String> password = promptNewPassword(
                    "Create " + passwordLabel + " Password",
                    DatabaseManager.isApiDatabase()
                            ? "Create a new " + passwordLabel + " password for this signed-in store."
                            : "Create a new " + passwordLabel + " password for this PC."
            );
            if (password.isPresent()) {
                passwordSetter.accept(password.get());

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setHeaderText("Password Created");
                alert.showAndWait();

                showView(protectedViewSupplier.get());
            }

            return;
        }

        promptPassword(
                passwordLabel + " Login",
                "Enter the " + passwordLabel + " password."
        ).ifPresent(password -> {

            if (passwordVerifier.test(password)) {

                showView(protectedViewSupplier.get());

            } else {

                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setHeaderText("Invalid Password");
                alert.showAndWait();
            }
        });
    }

    private Optional<String> promptPassword(String title, String headerText) {
        PasswordField passwordField = new PasswordField();

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(headerText);

        ButtonType loginButton =
                new ButtonType("Login", ButtonBar.ButtonData.OK_DONE);

        dialog.getDialogPane().getButtonTypes().addAll(
                loginButton,
                ButtonType.CANCEL
        );

        VBox box = new VBox(10);
        box.getChildren().addAll(
                new Label("Password"),
                passwordField
        );
        dialog.getDialogPane().setContent(box);

        dialog.setResultConverter(button -> {
            if (button == loginButton) {
                return passwordField.getText();
            }

            return null;
        });

        return dialog.showAndWait();
    }

    private Optional<String> promptNewPassword(String title, String headerText) {
        PasswordField newPasswordField = new PasswordField();
        PasswordField confirmPasswordField = new PasswordField();

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(headerText);

        ButtonType saveButton =
                new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton,
                ButtonType.CANCEL
        );

        VBox box = new VBox(
                10,
                new Label("New Password"),
                newPasswordField,
                new Label("Confirm Password"),
                confirmPasswordField
        );
        dialog.getDialogPane().setContent(box);

        dialog.setResultConverter(button -> {
            if (button != saveButton) {
                return null;
            }

            String newPassword = newPasswordField.getText();
            if (newPassword == null || newPassword.isBlank()) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setHeaderText("Password cannot be blank");
                alert.showAndWait();
                return null;
            }

            if (!newPassword.equals(confirmPasswordField.getText())) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setHeaderText("Passwords do not match");
                alert.showAndWait();
                return null;
            }

            return newPassword;
        });

        return dialog.showAndWait();
    }

    private VBox buildPlaceholderView(String titleText, String messageText) {
        VBox page = new VBox(18);
        page.setPadding(new Insets(40));
        page.setAlignment(Pos.TOP_CENTER);

        Label title = new Label(titleText);
        title.getStyleClass().add("page-title");

        Label message = new Label(messageText);
        message.getStyleClass().add("section-title");

        page.getChildren().addAll(title, message);
        return page;
    }

    private void goHome() {
        navigationHistory.clear();
        showView(buildHomeScreen(), false);
    }

    private void goBack() {
        if (navigationHistory.isEmpty()) {
            updateBackButton();
            return;
        }

        Node previousView = navigationHistory.pop();
        root.setCenter(previousView);
        updateBackButton();
    }

    private void showView(Node view) {
        showView(view, true);
    }

    private void showView(Node view, boolean rememberCurrentView) {
        Node currentView = root.getCenter();

        if (rememberCurrentView && currentView != null) {
            navigationHistory.push(currentView);
        }

        root.setCenter(view);
        updateBackButton();
    }

    private void updateBackButton() {
        if (backButton != null) {
            backButton.setDisable(navigationHistory.isEmpty());
        }
    }

    private record DatabaseStatus(boolean connected, String message) {
    }
}
