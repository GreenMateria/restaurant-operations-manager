package ca.foodinventory.ui;

import ca.foodinventory.dao.AlcoholSalesMappingDao;
import ca.foodinventory.dao.NewPosMenuItemDao;
import ca.foodinventory.database.DatabaseManager;
import ca.foodinventory.model.AlcoholSalesMapping;
import ca.foodinventory.model.NewPosMenuItem;
import ca.foodinventory.service.AlcoholSalesMappingApiClient;
import ca.foodinventory.service.NewPosAlcoholKey;
import ca.foodinventory.service.ProductionApiClient;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AlcoholSalesMappingsView extends ProductionModuleView<AlcoholSalesMappingsView.Beverage> {
    record Beverage(String posSku, String name, List<AlcoholSalesMapping> ingredients) {
        String summary() {
            long active = ingredients.stream().filter(AlcoholSalesMapping::isActive).count();
            return active + " active / " + ingredients.size() + " total";
        }
    }

    private final AlcoholSalesMappingDao dao = new AlcoholSalesMappingDao();
    private final AlcoholSalesMappingApiClient api = new AlcoholSalesMappingApiClient();
    private final boolean symphony;
    private FilteredList<Beverage> filteredBeverages;

    public AlcoholSalesMappingsView(boolean symphony) {
        super(symphony ? "SYMPHONY Alcohol Sales Mappings" : "MICROS Alcohol Sales Mappings",
                "Open a sold beverage to review every inventory ingredient used by one sale.");
        this.symphony = symphony;
        setupTable();
        installToolbar();
        searchField.textProperty().addListener((obs, oldValue, newValue) -> applySearch());
        loadMappings();
    }

    @Override
    protected HBox buildToolbar() {
        HBox buttons = new HBox(10,
                createPrimaryButton("Add Beverage", this::addBeverage),
                createPrimaryButton("Edit Beverage Ingredients", this::editSelected));
        if (symphony) buttons.getChildren().add(
                createPrimaryButton("Add Missing Item Name", this::addSymphonyName));
        return buttons;
    }

    private void setupTable() {
        TableColumn<Beverage, String> plu = new TableColumn<>("MICROS PLU");
        plu.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().posSku()));
        TableColumn<Beverage, String> name = new TableColumn<>("Sold Beverage");
        name.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().name()));
        TableColumn<Beverage, String> count = new TableColumn<>("Ingredients");
        count.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().summary()));
        table.getColumns().setAll(plu, name, count);
        if (symphony) table.getColumns().remove(plu);
        table.setRowFactory(view -> {
            TableRow<Beverage> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (!row.isEmpty() && event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2)
                    openBeverage(row.getItem());
            });
            return row;
        });
    }

    private void loadMappings() {
        if (!DatabaseManager.isApiDatabase()) {
            showMappings(dao.findAll());
            return;
        }
        table.setPlaceholder(new Label("Loading alcohol beverages..."));
        Task<List<AlcoholSalesMapping>> task = new Task<>() {
            @Override protected List<AlcoholSalesMapping> call() { return api.findAll(); }
        };
        task.setOnSucceeded(event -> showMappings(task.getValue()));
        task.setOnFailed(event -> new Alert(Alert.AlertType.ERROR,
                "Could not load alcohol mappings: " + task.getException().getMessage()).showAndWait());
        Thread thread = new Thread(task, "alcohol-beverage-mappings-load");
        thread.setDaemon(true);
        thread.start();
    }

    private void showMappings(List<AlcoholSalesMapping> mappings) {
        Map<String, List<AlcoholSalesMapping>> groups = new LinkedHashMap<>();
        for (AlcoholSalesMapping mapping : mappings) {
            if (NewPosAlcoholKey.isNewPos(mapping.getPosSku()) != symphony) continue;
            groups.computeIfAbsent(mapping.getPosSku(), key -> new java.util.ArrayList<>()).add(mapping);
        }
        List<Beverage> beverages = groups.entrySet().stream().map(entry -> {
            AlcoholSalesMapping first = entry.getValue().getFirst();
            String name = first.getPosItemName() == null || first.getPosItemName().isBlank()
                    ? first.getPosSku() : first.getPosItemName();
            return new Beverage(entry.getKey(), name, List.copyOf(entry.getValue()));
        }).toList();
        filteredBeverages = new FilteredList<>(FXCollections.observableArrayList(beverages));
        table.setItems(filteredBeverages);
        applySearch();
    }

    private void applySearch() {
        if (filteredBeverages == null) return;
        String search = searchField.getText();
        filteredBeverages.setPredicate(beverage -> search == null || search.isBlank()
                || containsIgnoreCase(beverage.name(), search)
                || containsIgnoreCase(beverage.posSku(), search)
                || beverage.ingredients().stream().anyMatch(ingredient ->
                        containsIgnoreCase(ingredient.getProductDescription(), search)
                                || containsIgnoreCase(ingredient.getProductSku(), search)));
    }

    private void editSelected() {
        Beverage selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Select a sold beverage first.").showAndWait();
            return;
        }
        openBeverage(selected);
    }

    private void openBeverage(Beverage beverage) {
        try {
            NewPosMenuItem item = symphony ? catalogItems().stream()
                    .filter(candidate -> NewPosAlcoholKey.of(candidate.name()).equals(beverage.posSku()))
                    .findFirst().orElse(null) : null;
            new AlcoholBeverageIngredientsDialog(beverage.ingredients().getFirst(),
                    beverage.ingredients(), item).showAndWait();
            loadMappings();
        } catch (RuntimeException error) {
            new Alert(Alert.AlertType.ERROR, error.getMessage()).showAndWait();
        }
    }

    private void addBeverage() {
        if (!symphony) {
            new AlcoholSalesMappingDialog(null).showAndWait().ifPresent(this::save);
            return;
        }
        try {
            List<NewPosMenuItem> items = catalogItems().stream().filter(NewPosMenuItem::active).toList();
            if (items.isEmpty()) {
                new Alert(Alert.AlertType.INFORMATION, "Add names in Administration > POS Catalog / PLUs > SYMPHONY first.").showAndWait();
                return;
            }
            ComboBox<NewPosMenuItem> choice = new ComboBox<>();
            choice.setPrefWidth(440);
            SearchableComboBoxSupport.makeSearchable(choice, items, new StringConverter<>() {
                @Override public String toString(NewPosMenuItem item) { return item == null ? "" : item.name(); }
                @Override public NewPosMenuItem fromString(String value) { return null; }
            });
            Dialog<ButtonType> picker = new Dialog<>();
            picker.setTitle("Choose SYMPHONY Beverage");
            picker.setHeaderText("Choose the sold item to map.");
            picker.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            picker.getDialogPane().setContent(choice);
            if (picker.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK || choice.getValue() == null) return;
            Beverage existing = filteredBeverages == null ? null : filteredBeverages.getSource().stream()
                    .filter(beverage -> NewPosAlcoholKey.of(choice.getValue().name()).equals(beverage.posSku()))
                    .findFirst().orElse(null);
            if (existing != null) openBeverage(existing);
            else new AlcoholSalesMappingDialog(null, choice.getValue()).showAndWait().ifPresent(this::save);
        } catch (RuntimeException error) {
            new Alert(Alert.AlertType.ERROR, error.getMessage()).showAndWait();
        }
    }

    private void addSymphonyName() {
        TextInputDialog input = new TextInputDialog();
        input.setTitle("Add SYMPHONY Item Name");
        input.setHeaderText("Enter the exact sold item name shown in the POS report.");
        input.showAndWait().map(String::trim).filter(name -> !name.isEmpty()).ifPresent(name -> {
            try {
                if (DatabaseManager.isApiDatabase()) new ProductionApiClient().addNewPosNames(List.of(name));
                else new NewPosMenuItemDao().addDiscoveredNames(List.of(name));
                addBeverage();
            } catch (RuntimeException error) {
                new Alert(Alert.AlertType.ERROR, error.getMessage()).showAndWait();
            }
        });
    }

    private List<NewPosMenuItem> catalogItems() {
        return DatabaseManager.isApiDatabase() ? new ProductionApiClient().findNewPosMenuItems()
                : new NewPosMenuItemDao().findAll();
    }

    private void save(AlcoholSalesMapping mapping) {
        try {
            if (DatabaseManager.isApiDatabase()) api.save(mapping);
            else dao.save(mapping);
            loadMappings();
        } catch (RuntimeException error) {
            new Alert(Alert.AlertType.ERROR, error.getMessage()).showAndWait();
        }
    }
}
