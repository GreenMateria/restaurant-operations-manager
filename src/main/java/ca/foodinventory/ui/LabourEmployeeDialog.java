package ca.foodinventory.ui;

import ca.foodinventory.model.LabourEmployee;
import ca.foodinventory.model.LabourPosition;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

public class LabourEmployeeDialog extends Dialog<LabourEmployee> {

    private final TextField nameField = new TextField();
    private final ComboBox<LabourPosition> positionComboBox = new ComboBox<>();
    private final ComboBox<LabourPosition> secondaryPositionComboBox = new ComboBox<>();
    private final TextField hourlyWageField = new TextField();
    private final DatePicker payRateEffectiveDatePicker = new DatePicker();
    private final CheckBox tipPoolEligibleCheckBox = new CheckBox("Tip-pool eligible");
    private final CheckBox uniformDeductionCheckBox = new CheckBox("Uniform deduction applicable");
    private final CheckBox activeCheckBox = new CheckBox("Active");
    private final CheckBox canOpenCheckBox = new CheckBox("Experienced to open");
    private final CheckBox canCloseCheckBox = new CheckBox("Experienced to close");
    private final CheckBox splitShiftCheckBox = new CheckBox("Can work a split shift");
    private final CheckBox pizzaSaladCheckBox = new CheckBox("Pizza Salad eligible");
    private final TextField eveningStartField = new TextField("16:00");
    private final List<CheckBox[]> availabilityChoices = new ArrayList<>();

    private final LabourEmployee existingEmployee;
    private final List<LabourPosition> positions;

    public LabourEmployeeDialog(
            LabourEmployee existingEmployee,
            List<LabourPosition> positions
    ) {
        this.existingEmployee = existingEmployee;
        this.positions = positions;

        setTitle(existingEmployee == null ? "Add Labour Employee" : "Edit Labour Employee");
        setHeaderText(existingEmployee == null ? "Create an employee" : "Update employee");

        buildDialog();
        loadPositions();
        populateFields();

        setResultConverter(button -> {
            if (button.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                return buildEmployee();
            }
            return null;
        });
    }

    private void buildDialog() {
        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        nameField.setPromptText("Employee name");
        hourlyWageField.setPromptText("Example: 17.20");
        payRateEffectiveDatePicker.setValue(LocalDate.now());
        positionComboBox.setPrefWidth(280);
        secondaryPositionComboBox.setPrefWidth(230);
        secondaryPositionComboBox.setPromptText("None");
        activeCheckBox.setSelected(true);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        grid.add(new Label("Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Primary position:"), 0, 1);
        grid.add(positionComboBox, 1, 1);
        Button clearSecondary = new Button("Clear");
        clearSecondary.setOnAction(event -> secondaryPositionComboBox.setValue(null));
        grid.add(new Label("Second position:"), 0, 2);
        grid.add(new HBox(8, secondaryPositionComboBox, clearSecondary), 1, 2);
        grid.add(new Label("Hourly Wage:"), 0, 3);
        grid.add(hourlyWageField, 1, 3);
        grid.add(new Label("Effective Date:"), 0, 4);
        grid.add(payRateEffectiveDatePicker, 1, 4);
        grid.add(new Label("Tip Pool:"), 0, 5);
        grid.add(tipPoolEligibleCheckBox, 1, 5);
        grid.add(new Label("Uniform:"), 0, 6);
        grid.add(uniformDeductionCheckBox, 1, 6);
        grid.add(new Label("Status:"), 0, 7);
        grid.add(activeCheckBox, 1, 7);

        GridPane scheduleGrid = new GridPane();
        scheduleGrid.setHgap(18);
        scheduleGrid.setVgap(10);
        scheduleGrid.setPadding(new Insets(20));
        scheduleGrid.add(new Label("Recurring availability"), 0, 0, 4, 1);
        scheduleGrid.add(new Label("Day"), 0, 1);
        scheduleGrid.add(new Label("All day"), 1, 1);
        scheduleGrid.add(new Label("Evening"), 2, 1);
        scheduleGrid.add(new Label("Unavailable"), 3, 1);
        String[] days = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
        for (int index = 0; index < days.length; index++) {
            CheckBox[] choices = {new CheckBox(), new CheckBox(), new CheckBox()};
            availabilityChoices.add(choices);
            scheduleGrid.add(new Label(days[index]), 0, index + 2);
            for (int option = 0; option < choices.length; option++) {
                CheckBox choice = choices[option];
                choice.setAccessibleText(days[index] + " " + new String[]{"all day", "evening", "unavailable"}[option]);
                choice.selectedProperty().addListener((obs, oldValue, selected) -> {
                    if (selected) for (CheckBox other : choices) if (other != choice) other.setSelected(false);
                });
                GridPane.setHalignment(choice, javafx.geometry.HPos.CENTER);
                scheduleGrid.add(choice, option + 1, index + 2);
            }
        }
        scheduleGrid.add(new Label("Leave a day blank if availability is unknown."), 0, 9, 4, 1);
        Button allDays = new Button("All days available");
        allDays.setOnAction(event -> availabilityChoices.forEach(choices -> choices[0].setSelected(true)));
        Button clearDays = new Button("Clear days");
        clearDays.setOnAction(event -> availabilityChoices.forEach(choices -> {
            for (CheckBox choice : choices) choice.setSelected(false);
        }));
        scheduleGrid.add(new HBox(10, allDays, clearDays), 0, 10, 4, 1);
        eveningStartField.setPrefColumnCount(5);
        scheduleGrid.add(new Label("Evening starts (24h)"), 0, 11, 2, 1);
        scheduleGrid.add(eveningStartField, 2, 11, 2, 1);
        scheduleGrid.add(canOpenCheckBox, 0, 12, 4, 1);
        scheduleGrid.add(canCloseCheckBox, 0, 13, 4, 1);
        scheduleGrid.add(splitShiftCheckBox, 0, 14, 4, 1);
        scheduleGrid.add(pizzaSaladCheckBox, 0, 15, 4, 1);
        getDialogPane().setContent(new HBox(16, grid, scheduleGrid));

        Node saveButton = getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (!validate()) {
                event.consume();
            }
        });
    }

    private void loadPositions() {
        positionComboBox.setItems(FXCollections.observableArrayList(positions));
        positionComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(LabourPosition position) {
                return position == null ? "" : position.getName();
            }

            @Override
            public LabourPosition fromString(String string) {
                return null;
            }
        });
        positionComboBox.setCellFactory(comboBox -> positionCell());
        positionComboBox.setButtonCell(positionCell());
        secondaryPositionComboBox.setConverter(positionComboBox.getConverter());
        secondaryPositionComboBox.setCellFactory(comboBox -> positionCell());
        secondaryPositionComboBox.setButtonCell(positionCell());
        positionComboBox.valueProperty().addListener((obs, previous, selected) -> {
            secondaryPositionComboBox.getItems().setAll(positions.stream()
                    .filter(position -> selected != null
                            && (position.isActive() || existingEmployee != null
                            && existingEmployee.getSecondaryPositionId() != null
                            && position.getId() == existingEmployee.getSecondaryPositionId())
                            && position.getId() != selected.getId()
                            && position.getLabourGroup().equals(selected.getLabourGroup()))
                    .toList());
            if (!secondaryPositionComboBox.getItems().contains(secondaryPositionComboBox.getValue()))
                secondaryPositionComboBox.setValue(null);
            pizzaSaladCheckBox.setDisable(selected == null || !"BOH".equals(selected.getLabourGroup()));
            if (pizzaSaladCheckBox.isDisabled()) pizzaSaladCheckBox.setSelected(false);
        });
    }

    private ListCell<LabourPosition> positionCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(LabourPosition position, boolean empty) {
                super.updateItem(position, empty);
                if (empty || position == null) {
                    setText(null);
                } else {
                    setText(position.getName() + " (" + position.getLabourGroup() + ")");
                }
            }
        };
    }

    private void populateFields() {
        if (existingEmployee == null) {
            hourlyWageField.setText("0.00");
            return;
        }

        nameField.setText(existingEmployee.getName());
        hourlyWageField.setText(existingEmployee.getHourlyWage() == null
                ? "0.00"
                : existingEmployee.getHourlyWage().toPlainString());
        payRateEffectiveDatePicker.setValue(existingEmployee.getPayRateEffectiveDate() == null
                ? LocalDate.now()
                : existingEmployee.getPayRateEffectiveDate());
        tipPoolEligibleCheckBox.setSelected(existingEmployee.isTipPoolEligible());
        uniformDeductionCheckBox.setSelected(existingEmployee.isUniformDeductionApplicable());
        activeCheckBox.setSelected(existingEmployee.isActive());
        String pattern = existingEmployee.getWeeklyAvailability();
        if (pattern != null && pattern.length() == 7) {
            for (int index = 0; index < 7; index++) {
                int selected = switch (pattern.charAt(index)) {
                    case 'A' -> 0;
                    case 'E' -> 1;
                    case 'D' -> 2;
                    default -> -1;
                };
                if (selected >= 0) availabilityChoices.get(index)[selected].setSelected(true);
            }
        }
        eveningStartField.setText(existingEmployee.getEveningStart());
        canOpenCheckBox.setSelected(existingEmployee.isCanOpen());
        canCloseCheckBox.setSelected(existingEmployee.isCanClose());
        splitShiftCheckBox.setSelected(existingEmployee.isSplitShiftEligible());
        pizzaSaladCheckBox.setSelected(existingEmployee.isPizzaSaladEligible());

        for (LabourPosition position : positions) {
            if (position.getId() == existingEmployee.getPositionId()) {
                positionComboBox.setValue(position);
                break;
            }
        }
        for (LabourPosition position : secondaryPositionComboBox.getItems()) {
            if (existingEmployee.getSecondaryPositionId() != null
                    && position.getId() == existingEmployee.getSecondaryPositionId()) {
                secondaryPositionComboBox.setValue(position);
                break;
            }
        }
    }

    private boolean validate() {
        if (nameField.getText() == null || nameField.getText().trim().isEmpty()) {
            showValidationError("Name is required.");
            return false;
        }
        if (positionComboBox.getValue() == null) {
            showValidationError("Position is required.");
            return false;
        }
        if (secondaryPositionComboBox.getValue() != null
                && secondaryPositionComboBox.getValue().getId() == positionComboBox.getValue().getId()) {
            showValidationError("Second position must differ from primary position.");
            return false;
        }
        try {
            BigDecimal wage = parseMoney(hourlyWageField.getText());
            if (wage.compareTo(BigDecimal.ZERO) < 0) {
                showValidationError("Hourly wage cannot be negative.");
                return false;
            }
        } catch (NumberFormatException e) {
            showValidationError("Hourly wage must be a number.");
            return false;
        }
        if (payRateEffectiveDatePicker.getValue() == null) {
            showValidationError("Effective date is required.");
            return false;
        }
        try {
            LocalDate.now().atTime(java.time.LocalTime.parse(eveningStartField.getText().trim()));
        } catch (RuntimeException error) {
            showValidationError("Evening start must use a 24-hour time such as 16:00.");
            return false;
        }
        return true;
    }

    private LabourEmployee buildEmployee() {
        LabourEmployee employee = existingEmployee == null ? new LabourEmployee() : existingEmployee;
        LabourPosition position = positionComboBox.getValue();

        employee.setName(nameField.getText().trim());
        employee.setPositionId(position.getId());
        employee.setSecondaryPositionId(secondaryPositionComboBox.getValue() == null
                ? null : secondaryPositionComboBox.getValue().getId());
        employee.setPositionName(position.getName());
        employee.setLabourGroup(position.getLabourGroup());
        employee.setHourlyWage(parseMoney(hourlyWageField.getText()));
        employee.setPayRateEffectiveDate(payRateEffectiveDatePicker.getValue());
        employee.setTipPoolEligible(tipPoolEligibleCheckBox.isSelected());
        employee.setUniformDeductionApplicable(uniformDeductionCheckBox.isSelected());
        employee.setActive(activeCheckBox.isSelected());
        StringBuilder pattern = new StringBuilder(7);
        for (CheckBox[] choices : availabilityChoices) {
            pattern.append(choices[0].isSelected() ? 'A'
                    : choices[1].isSelected() ? 'E'
                    : choices[2].isSelected() ? 'D' : '?');
        }
        employee.setWeeklyAvailability(pattern.toString());
        employee.setEveningStart(eveningStartField.getText().trim());
        employee.setCanOpen(canOpenCheckBox.isSelected());
        employee.setCanClose(canCloseCheckBox.isSelected());
        employee.setSplitShiftEligible(splitShiftCheckBox.isSelected());
        employee.setPizzaSaladEligible(pizzaSaladCheckBox.isSelected());
        return employee;
    }

    private BigDecimal parseMoney(String value) {
        if (value == null || value.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value.trim());
    }

    private void showValidationError(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Invalid Labour Employee");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
