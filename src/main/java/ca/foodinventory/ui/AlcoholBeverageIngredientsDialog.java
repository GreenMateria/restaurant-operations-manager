package ca.foodinventory.ui;

import ca.foodinventory.dao.AlcoholSalesMappingDao;
import ca.foodinventory.database.DatabaseManager;
import ca.foodinventory.model.AlcoholSalesMapping;
import ca.foodinventory.model.NewPosMenuItem;
import ca.foodinventory.service.AlcoholSalesMappingApiClient;
import ca.foodinventory.service.NewPosAlcoholKey;
import javafx.collections.FXCollections;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/** One sold POS item and all inventory ingredients consumed by each sale. */
public class AlcoholBeverageIngredientsDialog extends Dialog<Void> {
    private final String posSku;
    private final String itemName;
    private final NewPosMenuItem symphonyItem;
    private final TableView<AlcoholSalesMapping> ingredients = new TableView<>();
    private final AlcoholSalesMappingDao dao = new AlcoholSalesMappingDao();
    private final AlcoholSalesMappingApiClient api = new AlcoholSalesMappingApiClient();

    public AlcoholBeverageIngredientsDialog(AlcoholSalesMapping beverage,
                                            List<AlcoholSalesMapping> allMappings,
                                            NewPosMenuItem symphonyItem) {
        this.posSku = beverage.getPosSku();
        this.itemName = beverage.getPosItemName() == null || beverage.getPosItemName().isBlank()
                ? beverage.getPosSku() : beverage.getPosItemName();
        this.symphonyItem = symphonyItem;
        setTitle("Alcohol Ingredients");
        setHeaderText(itemName + " — inventory used for one sale");
        getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        getDialogPane().setPrefSize(850, 540);

        TableColumn<AlcoholSalesMapping, String> product = new TableColumn<>("Inventory Product");
        product.setCellValueFactory(new PropertyValueFactory<>("productDescription"));
        TableColumn<AlcoholSalesMapping, String> category = new TableColumn<>("Category");
        category.setCellValueFactory(new PropertyValueFactory<>("reportingCategory"));
        TableColumn<AlcoholSalesMapping, Double> amount = new TableColumn<>("Amount Per Sale");
        amount.setCellValueFactory(new PropertyValueFactory<>("quantityPerSale"));
        TableColumn<AlcoholSalesMapping, String> unit = new TableColumn<>("Unit");
        unit.setCellValueFactory(new PropertyValueFactory<>("unit"));
        TableColumn<AlcoholSalesMapping, Boolean> active = new TableColumn<>("Active");
        active.setCellValueFactory(new PropertyValueFactory<>("active"));
        ingredients.getColumns().setAll(product, category, amount, unit, active);
        ingredients.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        ingredients.setItems(FXCollections.observableArrayList(allMappings.stream()
                .filter(mapping -> posSku.equals(mapping.getPosSku())).toList()));
        ingredients.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) editIngredient();
        });

        Button add = new Button("Add Ingredient");
        add.setOnAction(event -> addIngredient());
        Button edit = new Button("Edit Ingredient");
        edit.setOnAction(event -> editIngredient());
        Button deactivate = new Button("Deactivate Ingredient");
        deactivate.setOnAction(event -> deactivateIngredient());
        VBox content = new VBox(12, new Label("Select an ingredient to edit it, or add another product used by this beverage."),
                ingredients, new HBox(10, add, edit, deactivate));
        content.setStyle("-fx-padding: 16;");
        getDialogPane().setContent(content);
    }

    private void addIngredient() {
        if (NewPosAlcoholKey.isNewPos(posSku) && symphonyItem == null) {
            alert(Alert.AlertType.ERROR, "This SYMPHONY item is missing from the POS catalog.");
            return;
        }
        AlcoholSalesMappingDialog editor = symphonyItem == null
                ? new AlcoholSalesMappingDialog(ingredients.getItems().getFirst(), true)
                : new AlcoholSalesMappingDialog(null, symphonyItem);
        editor.showAndWait().ifPresent(this::save);
    }

    private void editIngredient() {
        AlcoholSalesMapping selected = ingredients.getSelectionModel().getSelectedItem();
        if (selected == null) {
            alert(Alert.AlertType.WARNING, "Select an ingredient first.");
            return;
        }
        if (NewPosAlcoholKey.isNewPos(posSku) && symphonyItem == null) {
            alert(Alert.AlertType.ERROR, "This SYMPHONY item is missing from the POS catalog.");
            return;
        }
        AlcoholSalesMappingDialog editor = symphonyItem == null
                ? new AlcoholSalesMappingDialog(selected, false)
                : new AlcoholSalesMappingDialog(selected, symphonyItem);
        editor.showAndWait().ifPresent(this::save);
    }

    private void deactivateIngredient() {
        AlcoholSalesMapping selected = ingredients.getSelectionModel().getSelectedItem();
        if (selected == null) {
            alert(Alert.AlertType.WARNING, "Select an ingredient first.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Deactivate " + selected.getProductDescription() + " for " + itemName + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            if (DatabaseManager.isApiDatabase()) api.deactivate(selected.getId());
            else dao.deactivate(selected.getId());
            reload();
        } catch (RuntimeException error) {
            alert(Alert.AlertType.ERROR, error.getMessage());
        }
    }

    private void save(AlcoholSalesMapping mapping) {
        boolean duplicateProduct = ingredients.getItems().stream().anyMatch(existing ->
                existing.getId() != mapping.getId() && existing.getProductId() == mapping.getProductId());
        if (duplicateProduct) {
            alert(Alert.AlertType.WARNING, "This inventory product is already an ingredient. Edit its existing row.");
            return;
        }
        try {
            if (DatabaseManager.isApiDatabase()) api.save(mapping);
            else dao.save(mapping);
            reload();
        } catch (RuntimeException error) {
            String detail = error.getMessage() == null ? "Unknown save error." : error.getMessage();
            if (DatabaseManager.isApiDatabase() && mapping.getId() == 0 && detail.contains("HTTP 500")) {
                detail += "\n\nThe cloud database may still have the old one-product-per-item constraint. "
                        + "An administrator needs to apply the alcohol multi-ingredient schema migration.";
            }
            alert(Alert.AlertType.ERROR, "Could not save ingredient.\n\n" + detail);
        }
    }

    private void reload() {
        List<AlcoholSalesMapping> all = DatabaseManager.isApiDatabase() ? api.findAll() : dao.findAll();
        ingredients.setItems(FXCollections.observableArrayList(all.stream()
                .filter(mapping -> posSku.equals(mapping.getPosSku())).toList()));
    }

    private void alert(Alert.AlertType type, String message) {
        new Alert(type, message).showAndWait();
    }
}
