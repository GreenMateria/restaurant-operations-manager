package ca.foodinventory.ui;

import ca.foodinventory.dao.ProductDao;
import ca.foodinventory.dao.PosMenuItemDao;
import ca.foodinventory.database.DatabaseManager;
import ca.foodinventory.model.AlcoholSalesMapping;
import ca.foodinventory.model.NewPosMenuItem;
import ca.foodinventory.model.PosMenuItem;
import ca.foodinventory.model.Product;
import ca.foodinventory.service.PosMenuItemApiClient;
import ca.foodinventory.service.ProductApiClient;
import ca.foodinventory.service.NewPosAlcoholKey;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;

import java.util.List;

public class AlcoholSalesMappingDialog extends Dialog<AlcoholSalesMapping> {

    private static final List<String> ALCOHOL_CATEGORIES = List.of(
            "BEER",
            "WINE",
            "DRAUGHT",
            "IMPORT DRAUGHT",
            "LIQUOR"
    );

    private static final List<String> USAGE_UNITS = List.of(
            "EACH",
            "OZ",
            "ML",
            "L",
            "LB"
    );

    private final PosMenuItemDao posMenuItemDao = new PosMenuItemDao();
    private final ProductDao productDao = new ProductDao();
    private final PosMenuItemApiClient posMenuItemApiClient = new PosMenuItemApiClient();
    private final ProductApiClient productApiClient = new ProductApiClient();
    private final AlcoholSalesMapping existingMapping;
    private final NewPosMenuItem newPosItem;

    private final ComboBox<PosMenuItem> posMenuItemComboBox = new ComboBox<>();
    private final TextField posSkuField = new TextField();
    private final TextField posItemNameField = new TextField();
    private final ComboBox<String> reportingCategoryBox = new ComboBox<>();
    private final ComboBox<Product> productComboBox = new ComboBox<>();
    private final TextField quantityPerSaleField = new TextField();
    private final ComboBox<String> unitBox = new ComboBox<>();
    private final CheckBox activeCheckBox = new CheckBox("Active");

    public AlcoholSalesMappingDialog(AlcoholSalesMapping existingMapping) {
        this(existingMapping, null);
    }

    public AlcoholSalesMappingDialog(AlcoholSalesMapping sourceMapping, boolean addIngredient) {
        this(addIngredient ? null : sourceMapping, null);
        if (sourceMapping != null) {
            posSkuField.setText(sourceMapping.getPosSku());
            posItemNameField.setText(sourceMapping.getPosItemName());
            posSkuField.setDisable(true);
            posItemNameField.setDisable(true);
            posMenuItemComboBox.setDisable(true);
            setTitle(addIngredient ? "Add Ingredient to Sold Item" : "Edit Beverage Ingredient");
        }
    }

    public AlcoholSalesMappingDialog(AlcoholSalesMapping existingMapping, NewPosMenuItem newPosItem) {
        this.existingMapping = existingMapping;
        this.newPosItem = newPosItem;

        setTitle(existingMapping == null ? "Add Alcohol Sales Mapping" : "Edit Alcohol Sales Mapping");
        setHeaderText("Add one inventory ingredient used by this sold item.\n"
                + "Maintain POS items in Administration > POS Catalog / PLUs.");

        buildDialog();
        if (newPosItem == null) loadPosMenuItems();
        loadProducts();
        populateFields();
        if (newPosItem != null) {
            posMenuItemComboBox.setDisable(true);
            posSkuField.setText(NewPosAlcoholKey.of(newPosItem.name()));
            posSkuField.setDisable(true);
            posItemNameField.setText(newPosItem.name());
            posItemNameField.setDisable(true);
        }

        setResultConverter(button -> {
            if (button.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                return buildMapping();
            }

            return null;
        });
    }

    private void buildDialog() {
        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        posSkuField.setPromptText("POS SKU / PLU");
        posItemNameField.setPromptText("POS item name");
        posMenuItemComboBox.setPrefWidth(440);
        reportingCategoryBox.getItems().addAll(ALCOHOL_CATEGORIES);
        reportingCategoryBox.setDisable(true);
        productComboBox.setPrefWidth(440);
        quantityPerSaleField.setPromptText("Example: 20");
        unitBox.getItems().addAll(USAGE_UNITS);
        activeCheckBox.setSelected(true);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        int row = 0;
        if (newPosItem == null) {
            grid.addRow(row++, new Label("POS Menu Item:"), posMenuItemComboBox);
            grid.addRow(row++, new Label("POS SKU / PLU:"), posSkuField);
            grid.addRow(row++, new Label("POS Item Name:"), posItemNameField);
        } else {
            grid.addRow(row++, new Label("New POS Item:"), new Label(newPosItem.name()));
        }
        grid.addRow(row++, new Label("Inventory Product:"), productComboBox);
        grid.addRow(row++, new Label("Product Category:"), reportingCategoryBox);
        grid.addRow(row++, new Label("Amount Used Per Sale:"), quantityPerSaleField);
        grid.addRow(row++, new Label("Usage Unit:"), unitBox);
        grid.addRow(row, new Label("Status:"), activeCheckBox);

        getDialogPane().setContent(grid);

        Node saveButton = getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (!validate()) {
                event.consume();
            }
        });
    }

    private void loadPosMenuItems() {
        List<PosMenuItem> activeItems = DatabaseManager.isApiDatabase()
                ? posMenuItemApiClient.findAll().stream()
                .filter(PosMenuItem::isActive)
                .toList()
                : posMenuItemDao.findActive();

        SearchableComboBoxSupport.makeSearchable(posMenuItemComboBox, activeItems, new StringConverter<>() {
            @Override
            public String toString(PosMenuItem item) {
                if (item == null) {
                    return "";
                }

                String category = item.getCategory() == null || item.getCategory().isBlank()
                        ? "Uncategorized"
                        : item.getCategory();
                return "[" + category + "] " + item.getName() + " (" + item.getPosSku() + ")";
            }

            @Override
            public PosMenuItem fromString(String string) {
                return null;
            }
        });

        posMenuItemComboBox.valueProperty().addListener((obs, oldItem, newItem) -> {
            if (newItem == null) {
                return;
            }

            posSkuField.setText(newItem.getPosSku());
            posItemNameField.setText(newItem.getName());
        });
    }

    private void loadProducts() {
        List<Product> sourceProducts = DatabaseManager.isApiDatabase()
                ? productApiClient.findAllActiveProducts()
                : productDao.getAllActiveProducts();
        List<Product> alcoholProducts = sourceProducts.stream()
                .filter(Product::isAlcoholProduct)
                .toList();

        SearchableComboBoxSupport.makeSearchable(productComboBox, alcoholProducts, new StringConverter<>() {
            @Override
            public String toString(Product product) {
                if (product == null) {
                    return "";
                }

                return "[" + product.getReportingCategory() + "] "
                        + product.getDescription()
                        + " (" + product.getSku() + ")";
            }

            @Override
            public Product fromString(String string) {
                return null;
            }
        });

        productComboBox.valueProperty().addListener((obs, oldProduct, newProduct) -> {
            if (newProduct == null) {
                return;
            }

            reportingCategoryBox.setValue(newProduct.getReportingCategory());
            if (unitBox.getValue() == null) {
                unitBox.setValue(suggestUsageUnit(newProduct));
            }
        });
    }

    private void populateFields() {
        if (existingMapping == null) {
            reportingCategoryBox.setValue("BEER");
            unitBox.setValue("EACH");
            return;
        }

        posSkuField.setText(existingMapping.getPosSku());
        posItemNameField.setText(existingMapping.getPosItemName());
        selectPosMenuItem(existingMapping.getPosSku());
        selectProduct(existingMapping.getProductId());
        quantityPerSaleField.setText(formatNumber(existingMapping.getQuantityPerSale()));
        unitBox.setValue(existingMapping.getUnit());
        activeCheckBox.setSelected(existingMapping.isActive());
    }

    private void selectPosMenuItem(String posSku) {
        if (posSku == null || posSku.isBlank()) {
            return;
        }

        for (PosMenuItem item : posMenuItemComboBox.getItems()) {
            if (posSku.equalsIgnoreCase(item.getPosSku())) {
                posMenuItemComboBox.setValue(item);
                return;
            }
        }
    }

    private void selectProduct(int productId) {
        for (Product product : productComboBox.getItems()) {
            if (product.getId() == productId) {
                productComboBox.setValue(product);
                return;
            }
        }
    }

    private boolean validate() {
        if (isBlank(posSkuField.getText())) {
            showValidationError("POS SKU / PLU is required.");
            return false;
        }

        if (reportingCategoryBox.getValue() == null) {
            showValidationError("Category is required.");
            return false;
        }

        if (productComboBox.getValue() == null) {
            showValidationError("Inventory product is required.");
            return false;
        }

        double quantity;
        try {
            quantity = Double.parseDouble(quantityPerSaleField.getText().trim());
        } catch (Exception e) {
            showValidationError("Quantity used per sale must be a number.");
            return false;
        }

        if (!Double.isFinite(quantity) || quantity <= 0) {
            showValidationError("Quantity used per sale must be greater than zero.");
            return false;
        }

        if (unitBox.getValue() == null || unitBox.getValue().isBlank()) {
            showValidationError("Usage unit is required.");
            return false;
        }

        return true;
    }

    private AlcoholSalesMapping buildMapping() {
        AlcoholSalesMapping mapping = existingMapping == null
                ? new AlcoholSalesMapping()
                : existingMapping;
        Product product = productComboBox.getValue();

        mapping.setPosSku(posSkuField.getText().trim());
        mapping.setPosItemName(blankToNull(posItemNameField.getText()));
        mapping.setReportingCategory(product.getReportingCategory());
        mapping.setProductId(product.getId());
        mapping.setProductSku(product.getSku());
        mapping.setProductDescription(product.getDescription());
        mapping.setQuantityPerSale(Double.parseDouble(quantityPerSaleField.getText().trim()));
        mapping.setUnit(unitBox.getValue().trim().toUpperCase());
        mapping.setActive(activeCheckBox.isSelected());

        return mapping;
    }

    private String suggestUsageUnit(Product product) {
        String category = product.getReportingCategory();
        return switch (category) {
            case "DRAUGHT", "IMPORT DRAUGHT", "WINE", "LIQUOR" -> "OZ";
            default -> "EACH";
        };
    }

    private String formatNumber(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }

        return String.valueOf(value);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private void showValidationError(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Invalid Alcohol Sales Mapping");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
