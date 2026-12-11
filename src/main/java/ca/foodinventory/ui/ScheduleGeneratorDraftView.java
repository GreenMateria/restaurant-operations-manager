package ca.foodinventory.ui;

import ca.foodinventory.dao.LabourEmployeeDao;
import ca.foodinventory.dao.LabourPositionDao;
import ca.foodinventory.database.DatabaseManager;
import ca.foodinventory.model.LabourEmployee;
import ca.foodinventory.model.LabourPosition;
import ca.foodinventory.service.LabourApiClient;
import ca.foodinventory.service.ScheduleDraftPreviewService;
import ca.foodinventory.service.ScheduleEmployeeAssignmentService;
import ca.foodinventory.service.ScheduleStaffingRecommendationService;
import ca.foodinventory.service.ScheduleShiftDraftService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.IdentityHashMap;
import java.util.function.Function;

/** In-app draft of the scheduling workflow. It only reads reports and previews staffing rules. */
public class ScheduleGeneratorDraftView extends BorderPane {
    private record HourRow(LocalTime hour, double food, double alcohol) {
        double total() { return food + alcohol; }
    }
    private record BohTeam(List<LabourEmployee> employees, List<LabourPosition> positions) { }

    private final ScheduleDraftPreviewService previewService = new ScheduleDraftPreviewService();
    private final ScheduleStaffingRecommendationService staffingService = new ScheduleStaffingRecommendationService();
    private final ScheduleShiftDraftService shiftService = new ScheduleShiftDraftService();
    private final ScheduleEmployeeAssignmentService assignmentService = new ScheduleEmployeeAssignmentService();
    private final LabourApiClient labourApiClient = new LabourApiClient();
    private final LabourEmployeeDao employeeDao = new LabourEmployeeDao();
    private final LabourPositionDao positionDao = new LabourPositionDao();
    private final IdentityHashMap<ScheduleShiftDraftService.Shift,
            ScheduleEmployeeAssignmentService.Assignment> assignments = new IdentityHashMap<>();
    private List<LabourEmployee> configuredEmployees;
    private int employeeLoadVersion;
    private final Label serviceFileLabel = new Label("Choose Service by Weekday...");
    private final Label hourlyFileLabel = new Label("Choose Hourly Sales by Day of Week...");
    private final Label summary = new Label("Import both reports from the same completed week.");
    private final Label budget = new Label("Role budgets appear after import.");
    private final Label roleBudgets = new Label("");
    private final Label coverageSummary = new Label("Suggested service hours appear after import.");
    private final Label shiftHeadline = new Label("Import both reports to generate shifts.");
    private final Label assignmentStatus = new Label("BOH assignments appear after draft generation.");
    private final ComboBox<LabourPosition> cookPosition = new ComboBox<>();
    private final ComboBox<LabourPosition> dishwasherPosition = new ComboBox<>();
    private final Label draftCost = new Label("Generate a draft to see proposed service hours by role.");
    private final Label roleCostStatus = new Label("");
    private final HBox weekOverview = new HBox(8);
    private final DatePicker scheduleMonday = new DatePicker();
    private final TableView<ScheduleDraftPreviewService.Day> dailyTable = new TableView<>();
    private final TableView<ScheduleStaffingRecommendationService.HourPlan> fohTable = new TableView<>();
    private final TableView<ScheduleStaffingRecommendationService.HourPlan> bohTable = new TableView<>();
    private final ObservableList<ScheduleStaffingRecommendationService.HourPlan> coverageRows = FXCollections.observableArrayList();
    private final FilteredList<ScheduleStaffingRecommendationService.HourPlan> visibleCoverage = new FilteredList<>(coverageRows);
    private final ComboBox<LocalDate> coverageDay = new ComboBox<>();
    private final LineChart<Number, Number> fohCoverageChart = createCoverageChart();
    private final LineChart<Number, Number> bohCoverageChart = createCoverageChart();
    private final TableView<ScheduleShiftDraftService.Shift> shiftTable = new TableView<>();
    private final ObservableList<ScheduleShiftDraftService.Shift> draftShifts = FXCollections.observableArrayList();
    private final FilteredList<ScheduleShiftDraftService.Shift> visibleShifts = new FilteredList<>(draftShifts);
    private final ComboBox<String> shiftDayFilter = new ComboBox<>();
    private final ComboBox<String> shiftDepartmentFilter = new ComboBox<>();
    private final TextField recentVolumeWeight = new TextField("70");
    private final TextField salesPatternWeight = new TextField("25");
    private final TextField hostThreshold = new TextField("4.5");
    private final TextField dishwasherThreshold = new TextField("3");
    private final TableView<HourRow> hourlyTable = new TableView<>();
    private final ComboBox<ScheduleDraftPreviewService.Day> hourlyDay = new ComboBox<>();
    private File serviceFile;
    private File hourlyFile;
    private ScheduleDraftPreviewService.Preview currentPreview;

    public ScheduleGeneratorDraftView() {
        getStyleClass().add("root-dark");
        getStyleClass().add("schedule-draft");
        Label title = new Label("Schedule Generator");
        title.getStyleClass().add("page-title");
        Button chooseService = button("Service by Weekday", () -> {
            File selected = choose("Select Service by Weekday report");
            if (selected != null) { serviceFile = selected; serviceFileLabel.setText(selected.getName()); }
        });
        Button chooseHourly = button("Hourly Sales", () -> {
            File selected = choose("Select Hourly Sales by Day of Week report");
            if (selected != null) { hourlyFile = selected; hourlyFileLabel.setText(selected.getName()); }
        });
        Button analyze = button("Generate Draft", this::previewWeek);
        Button applyRules = button("Regenerate", this::refreshStaffing);
        for (TextField field : List.of(recentVolumeWeight, salesPatternWeight, hostThreshold, dishwasherThreshold))
            field.setPrefColumnCount(5);
        scheduleMonday.valueProperty().addListener((obs, oldValue, newValue) -> refreshStaffing());
        summary.setWrapText(true);
        coverageSummary.setWrapText(true);
        draftCost.setWrapText(true);
        roleCostStatus.setWrapText(true);
        assignmentStatus.setWrapText(true);
        for (ComboBox<LabourPosition> selector : List.of(cookPosition, dishwasherPosition)) {
            selector.setPrefWidth(190);
            selector.setPromptText("Choose position");
            selector.setConverter(new javafx.util.StringConverter<>() {
                @Override public String toString(LabourPosition position) {
                    return position == null ? "" : position.getName();
                }
                @Override public LabourPosition fromString(String value) { return null; }
            });
            selector.valueProperty().addListener((obs, oldValue, newValue) -> {
                if (configuredEmployees != null) assignConfiguredBoh();
            });
        }
        FlowPane files = new FlowPane(12, 8,
                new HBox(8, chooseService, serviceFileLabel),
                new HBox(8, chooseHourly, hourlyFileLabel));
        GridPane ruleGrid = new GridPane();
        ruleGrid.setHgap(12);
        ruleGrid.setVgap(8);
        ruleGrid.addRow(0, new Label("Recent guest volume %"), recentVolumeWeight,
                new Label("Hourly sales influence %"), salesPatternWeight);
        ruleGrid.addRow(1, new Label("Host at FOH demand"), hostThreshold,
                new Label("Dishwasher at BOH demand"), dishwasherThreshold);
        VBox ruleContent = new VBox(10, ruleGrid, applyRules,
                new Label("Changes to these assumptions regenerate the draft and replace temporary shift edits."));
        ruleContent.setPadding(new Insets(10));
        TitledPane planningSettings = new TitledPane("Planning settings", ruleContent);
        planningSettings.setExpanded(false);
        planningSettings.setAnimated(false);
        VBox top = new VBox(9, title, files,
                new HBox(10, new Label("Schedule week"), scheduleMonday, analyze),
                planningSettings, summary);
        top.setPadding(new Insets(0, 0, 12, 0));
        setTop(top);

        setupDailyTable();
        setupStaffingTables();
        setupShiftTable();
        setupHourlyTable();
        Tab demandTab = new Tab("Demand & Sales", dailyTable);
        hourlyDay.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(ScheduleDraftPreviewService.Day day) {
                return day == null ? "" : day.date().getDayOfWeek().toString() + " " + day.date();
            }
            @Override public ScheduleDraftPreviewService.Day fromString(String text) { return null; }
        });
        hourlyDay.valueProperty().addListener((obs, oldValue, newValue) -> showHourly(newValue));
        VBox hourlyContent = new VBox(10, new HBox(10, new Label("Day:"), hourlyDay), hourlyTable);
        hourlyContent.setPadding(new Insets(16));
        VBox.setVgrow(hourlyTable, Priority.ALWAYS);
        Tab hourlyTab = new Tab("Hourly Food & Alcohol", hourlyContent);
        coverageDay.setPromptText("Select day");
        coverageDay.setConverter(new javafx.util.StringConverter<>() {
            private final DateTimeFormatter format = DateTimeFormatter.ofPattern("EEE MMM d, yyyy", Locale.CANADA);
            @Override public String toString(LocalDate date) { return date == null ? "" : date.format(format); }
            @Override public LocalDate fromString(String value) { return null; }
        });
        coverageDay.valueProperty().addListener((obs, oldValue, newValue) -> refreshCoverage());
        ScrollPane fohContent = staffingContent(fohTable, fohCoverageChart);
        ScrollPane bohContent = staffingContent(bohTable, bohCoverageChart);
        Tab fohTab = new Tab("FOH Staffing", fohContent);
        Tab bohTab = new Tab("BOH Staffing", bohContent);
        shiftDayFilter.setItems(FXCollections.observableArrayList("All days"));
        shiftDayFilter.setValue("All days");
        shiftDepartmentFilter.setItems(FXCollections.observableArrayList("All teams", "FOH", "BOH"));
        shiftDepartmentFilter.setValue("All teams");
        shiftDayFilter.valueProperty().addListener((obs, oldValue, newValue) -> refreshShiftFilter());
        shiftDepartmentFilter.valueProperty().addListener((obs, oldValue, newValue) -> refreshShiftFilter());
        VBox shiftContent = new VBox(12,
                weekOverview,
                new HBox(10, new Label("Day"), shiftDayFilter, new Label("Team"), shiftDepartmentFilter),
                new HBox(10, new Label("Cook position"), cookPosition,
                        new Label("Dishwasher position"), dishwasherPosition),
                new HBox(10,
                        button("Add Shift", () -> editShift(null)),
                        button("Edit Selected", () -> editShift(shiftTable.getSelectionModel().getSelectedItem())),
                        button("Remove Selected", this::removeShift),
                        button("Assign Employee", this::assignSelectedEmployee),
                        button("Leave Unassigned", this::unassignSelectedEmployee),
                        button("Refresh BOH Team", this::loadAndAssignBoh)),
                shiftHeadline,
                assignmentStatus,
                shiftTable);
        shiftContent.setPadding(new Insets(16));
        VBox.setVgrow(shiftTable, Priority.ALWAYS);
        Tab shiftsTab = new Tab("Schedule", shiftContent);
        TitledPane roleDetails = new TitledPane("Reference targets and forecast details",
                new VBox(10, budget, roleBudgets, coverageSummary));
        roleDetails.setExpanded(false);
        roleDetails.setAnimated(false);
        Tab budgetTab = new Tab("Budget", new VBox(16,
                new Label("Draft service hours by role"), draftCost, roleCostStatus,
                new Label("Wage cost needs individual wages and complete paid times, including closing and breaks."),
                roleDetails));
        for (Tab tab : List.of(demandTab, hourlyTab, fohTab, bohTab, shiftsTab, budgetTab)) tab.setClosable(false);
        ((VBox) budgetTab.getContent()).setPadding(new Insets(20));
        TabPane coverageTeams = new TabPane(fohTab, bohTab);
        VBox coverageContent = new VBox(10,
                new HBox(10, new Label("Day"), coverageDay,
                        new Label("Demand is the average staff needed during each hour.")),
                coverageTeams);
        coverageContent.setPadding(new Insets(12));
        VBox.setVgrow(coverageTeams, Priority.ALWAYS);
        Tab coverageTab = new Tab("Coverage", coverageContent);
        Tab reportsTab = new Tab("Source Reports", new TabPane(demandTab, hourlyTab));
        coverageTab.setClosable(false);
        reportsTab.setClosable(false);
        TabPane tabs = new TabPane(shiftsTab, coverageTab, budgetTab, reportsTab);
        setCenter(tabs);
        setBottom(new Label("Draft preview only — shift edits stay on this screen and are not saved or published."));
        BorderPane.setMargin(getBottom(), new Insets(10, 20, 14, 20));
        refreshCoverage();
    }

    private void setupDailyTable() {
        dailyTable.getColumns().setAll(
                column("Day", day -> day.date().getDayOfWeek().toString().substring(0, 3) + " " + day.date()),
                column("Checks", day -> whole(day.checks())),
                column("Guests", day -> whole(day.guests())),
                column("Food Sales", day -> money(day.foodSales())),
                column("Alcohol Sales", day -> money(day.alcoholSales())),
                column("Net Sales", day -> money(day.netSales())),
                column("22.5% Reference", day -> money(day.netSales() * .225)),
                column("Peak Sales Hour", day -> day.busiestHour() == null ? "—"
                        : day.busiestHour().format(DateTimeFormatter.ofPattern("h a", Locale.CANADA)))
        );
        dailyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        dailyTable.setPlaceholder(new Label("Import both weekly reports to see the demand preview."));
    }

    private ScrollPane staffingContent(TableView<ScheduleStaffingRecommendationService.HourPlan> table,
                                 LineChart<Number, Number> chart) {
        TitledPane details = new TitledPane("Show hourly details", table);
        details.setExpanded(false);
        table.setPrefHeight(220);
        VBox content = new VBox(8, chart, details);
        content.setPadding(new Insets(10));
        details.setMinHeight(35);
        ScrollPane scroll = new ScrollPane(content);
        scroll.getStyleClass().add("coverage-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private void setupStaffingTables() {
        fohTable.getColumns().setAll(
                column("Day", plan -> plan.date().getDayOfWeek().toString().substring(0, 3) + " " + plan.date()),
                column("Hour", plan -> plan.hour().format(DateTimeFormatter.ofPattern("h a", Locale.CANADA))),
                column("Est. Guests", plan -> whole(plan.estimatedGuests())),
                column("Demand Hrs", plan -> String.format(Locale.CANADA, "%.2f", plan.fohDemand())),
                column("Servers", plan -> Integer.toString(plan.servers())),
                column("Usual Servers", plan -> Integer.toString(plan.baselineServers())),
                column("Bartender", plan -> Integer.toString(plan.bartender())),
                column("Host", plan -> Integer.toString(plan.host()))
        );
        bohTable.getColumns().setAll(
                column("Day", plan -> plan.date().getDayOfWeek().toString().substring(0, 3) + " " + plan.date()),
                column("Hour", plan -> plan.hour().format(DateTimeFormatter.ofPattern("h a", Locale.CANADA))),
                column("Est. Guests", plan -> whole(plan.estimatedGuests())),
                column("Demand Hrs", plan -> String.format(Locale.CANADA, "%.2f", plan.bohDemand())),
                column("Cooks", plan -> Integer.toString(plan.cooks())),
                column("Usual Cooks", plan -> Integer.toString(plan.baselineCooks())),
                column("Dishwasher", plan -> Integer.toString(plan.dishwasher()))
        );
        for (TableView<ScheduleStaffingRecommendationService.HourPlan> table : List.of(fohTable, bohTable)) {
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            table.setPlaceholder(new Label("Import both reports to see hourly staffing suggestions."));
            table.setItems(visibleCoverage);
        }
    }

    private LineChart<Number, Number> createCoverageChart() {
        NumberAxis hours = new NumberAxis(11, 23, 1);
        hours.setLabel("Hour starting");
        hours.setMinorTickVisible(false);
        hours.setTickLabelFormatter(new javafx.util.StringConverter<>() {
            @Override public String toString(Number value) {
                int hour = value.intValue();
                return hour < 12 ? hour + "a" : hour == 12 ? "12p" : (hour - 12) + "p";
            }
            @Override public Number fromString(String value) { return 11; }
        });
        NumberAxis people = new NumberAxis();
        people.setLabel("People");
        people.setForceZeroInRange(true);
        LineChart<Number, Number> chart = new LineChart<>(hours, people);
        chart.getStyleClass().add("coverage-chart");
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendSide(Side.BOTTOM);
        chart.setPrefHeight(360);
        chart.setMinHeight(300);
        return chart;
    }

    private void refreshCoverage() {
        LocalDate selected = coverageDay.getValue();
        visibleCoverage.setPredicate(plan -> selected != null && plan.date().equals(selected));
        showCoverageChart(fohCoverageChart, true);
        showCoverageChart(bohCoverageChart, false);
    }

    private void showCoverageChart(LineChart<Number, Number> chart, boolean frontOfHouse) {
        boolean hasRows = !visibleCoverage.isEmpty();
        chart.setVisible(hasRows);
        chart.setManaged(hasRows);
        XYChart.Series<Number, Number> demand = new XYChart.Series<>();
        demand.setName("Estimated demand");
        XYChart.Series<Number, Number> suggested = new XYChart.Series<>();
        suggested.setName("Suggested coverage");
        XYChart.Series<Number, Number> usual = new XYChart.Series<>();
        usual.setName("Usual coverage");
        for (var plan : visibleCoverage) {
            int hour = plan.hour().getHour();
            double need = frontOfHouse ? plan.fohDemand() : plan.bohDemand();
            int proposed = frontOfHouse ? plan.servers() + plan.bartender() + plan.host()
                    : plan.cooks() + plan.dishwasher();
            boolean dinner = hour >= 15 && hour < 20;
            boolean usualDishwasherDay = switch (plan.date().getDayOfWeek()) {
                case TUESDAY, FRIDAY, SATURDAY, SUNDAY -> true;
                default -> false;
            };
            int baseline = frontOfHouse ? plan.baselineServers() + plan.bartender() + (dinner ? 1 : 0)
                    : plan.baselineCooks() + (dinner && usualDishwasherDay ? 1 : 0);
            demand.getData().add(new XYChart.Data<>(hour, need));
            suggested.getData().add(new XYChart.Data<>(hour, proposed));
            usual.getData().add(new XYChart.Data<>(hour, baseline));
        }
        chart.getData().setAll(demand, suggested, usual);
    }

    private void setupHourlyTable() {
        hourlyTable.getColumns().setAll(
                column("Hour Starting", row -> row.hour().format(DateTimeFormatter.ofPattern("h:mm a", Locale.CANADA))),
                column("Food Sales", row -> money(row.food())),
                column("Alcohol Sales", row -> money(row.alcohol())),
                column("Total Sales", row -> money(row.total()))
        );
        hourlyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        hourlyTable.setPlaceholder(new Label("Select a day after importing both reports."));
    }

    private void setupShiftTable() {
        shiftTable.getColumns().setAll(
                column("Department", ScheduleShiftDraftService.Shift::department),
                column("Role", ScheduleShiftDraftService.Shift::role),
                column("Employee / issue", shift -> {
                    if (!"BOH".equals(shift.department())) return "FOH setup pending";
                    var assignment = assignments.get(shift);
                    return assignment == null ? "BOH team not loaded" : assignment.filled()
                            ? assignment.employee().getName() : "Unassigned: " + assignment.issue();
                }),
                column("Start", shift -> shift.start().format(DateTimeFormatter.ofPattern("h:mm a", Locale.CANADA))),
                column("Service", shift -> shift.serviceStart().format(DateTimeFormatter.ofPattern("h:mm a", Locale.CANADA))),
                column("End", shift -> shift.end().format(DateTimeFormatter.ofPattern("h:mm a", Locale.CANADA))),
                column("Scheduled Hrs", shift -> String.format(Locale.CANADA, "%.2f", shift.paidHours()))
        );
        shiftTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        shiftTable.setPlaceholder(new Label("Import both reports to see suggested shifts."));
        shiftTable.setItems(new SortedList<>(visibleShifts,
                java.util.Comparator.comparing(ScheduleShiftDraftService.Shift::department)
                        .thenComparing(ScheduleShiftDraftService.Shift::role)
                        .thenComparing(ScheduleShiftDraftService.Shift::start)));
    }

    private void showHourly(ScheduleDraftPreviewService.Day day) {
        if (day == null) { hourlyTable.getItems().clear(); return; }
        List<HourRow> rows = day.hourlySales().keySet().stream()
                .sorted(java.util.Comparator.comparingInt(hour -> hour.getHour() < 6
                        ? hour.getHour() + 24 : hour.getHour()))
                .map(hour -> new HourRow(hour,
                        day.hourlyFoodSales().getOrDefault(hour, 0.0),
                        day.hourlyAlcoholSales().getOrDefault(hour, 0.0)))
                .toList();
        hourlyTable.setItems(FXCollections.observableArrayList(rows));
    }

    private void previewWeek() {
        if (serviceFile == null || hourlyFile == null) {
            new Alert(Alert.AlertType.WARNING, "Choose both weekly reports first.").showAndWait();
            return;
        }
        try {
            var preview = previewService.preview(serviceFile, hourlyFile);
            currentPreview = preview;
            dailyTable.setItems(FXCollections.observableArrayList(preview.days()));
            hourlyDay.setItems(FXCollections.observableArrayList(preview.days()));
            hourlyDay.setValue(preview.days().getFirst());
            if (scheduleMonday.getValue() == null) scheduleMonday.setValue(preview.end().plusDays(1));
            else refreshStaffing();
            summary.setText("Source " + preview.start() + "–" + preview.end() + " · " + preview.location()
                    + " · " + whole(preview.weeklyGuests()) + " guests · "
                    + money(preview.weeklySales()) + " net sales");
            budget.setText("Reference sales " + money(preview.weeklySales())
                    + " · 22.5% target " + money(preview.weeklySales() * .225)
                    + " · 23% ceiling " + money(preview.weeklySales() * .23));
            roleBudgets.setText("Cooks " + money(preview.weeklySales() * .11)
                    + "   ·   Dishwasher " + money(preview.weeklySales() * .01)
                    + "   ·   Servers " + money(preview.weeklySales() * .08)
                    + "   ·   Bartender " + money(preview.weeklySales() * .015)
                    + "   ·   Hosts " + money(preview.weeklySales() * .01));
        } catch (RuntimeException error) {
            dailyTable.getItems().clear();
            coverageRows.clear();
            refreshCoverage();
            draftShifts.clear();
            assignments.clear();
            configuredEmployees = null;
            employeeLoadVersion++;
            assignmentStatus.setText("BOH assignments appear after draft generation.");
            refreshShiftFilter();
            refreshBudgetSummary();
            currentPreview = null;
            hourlyDay.getItems().clear();
            hourlyTable.getItems().clear();
            summary.setText("Reports need review before a draft can be generated.");
            new Alert(Alert.AlertType.ERROR, error.getMessage()).showAndWait();
        }
    }

    private void refreshStaffing() {
        if (currentPreview == null || scheduleMonday.getValue() == null) return;
        if (scheduleMonday.getValue().getDayOfWeek() != DayOfWeek.MONDAY) {
            coverageRows.clear();
            refreshCoverage();
            draftShifts.clear();
            assignments.clear();
            configuredEmployees = null;
            employeeLoadVersion++;
            assignmentStatus.setText("Choose a Monday to assign BOH employees.");
            refreshShiftFilter();
            fohTable.setPlaceholder(new Label("Choose a Monday for the week to schedule."));
            bohTable.setPlaceholder(new Label("Choose a Monday for the week to schedule."));
            return;
        }
        try {
            var rules = new ScheduleStaffingRecommendationService.Rules(
                    threshold(recentVolumeWeight) / 100.0,
                    threshold(salesPatternWeight) / 100.0,
                    threshold(hostThreshold), threshold(dishwasherThreshold));
            var rows = FXCollections.observableArrayList(
                    staffingService.recommend(currentPreview.days(), scheduleMonday.getValue(), rules));
            coverageRows.setAll(rows);
            updateCoverageDays();
            var shifts = shiftService.shifts(rows);
            draftShifts.setAll(shifts);
            updateShiftDayOptions();
            loadAndAssignBoh();
            refreshBudgetSummary();
            coverageSummary.setText("Forecast " + whole(rows.stream().mapToDouble(
                    ScheduleStaffingRecommendationService.HourPlan::estimatedGuests).sum())
                    + " guests · BOH demand " + String.format(Locale.CANADA, "%.1f", rows.stream().mapToDouble(
                    ScheduleStaffingRecommendationService.HourPlan::bohDemand).sum())
                    + " hours · FOH demand " + String.format(Locale.CANADA, "%.1f", rows.stream().mapToDouble(
                    ScheduleStaffingRecommendationService.HourPlan::fohDemand).sum())
                    + " hours. Hourly coverage need: Cooks " + rows.stream().mapToInt(
                    ScheduleStaffingRecommendationService.HourPlan::cooks).sum()
                    + " · Servers " + rows.stream().mapToInt(ScheduleStaffingRecommendationService.HourPlan::servers).sum()
                    + " · Bartender " + rows.stream().mapToInt(ScheduleStaffingRecommendationService.HourPlan::bartender).sum()
                    + " · Host " + rows.stream().mapToInt(ScheduleStaffingRecommendationService.HourPlan::host).sum()
                    + " · Dishwasher " + rows.stream().mapToInt(ScheduleStaffingRecommendationService.HourPlan::dishwasher).sum()
                    + ". Suggested shifts total " + String.format(Locale.CANADA, "%.1f", shifts.stream()
                    .mapToDouble(ScheduleShiftDraftService.Shift::hours).sum())
                    + " service hours after extending short peak coverage. One opening cook starts at 9:00 AM; Pizza Salad starts at 10:30 AM. Breaks and closing time are not included.");
        } catch (IllegalArgumentException error) {
            new Alert(Alert.AlertType.WARNING, error.getMessage()).showAndWait();
        }
    }

    private double threshold(TextField field) {
        try { return Double.parseDouble(field.getText().trim()); }
        catch (NumberFormatException error) {
            throw new IllegalArgumentException("Enter valid dollar amounts for the staffing rules.", error);
        }
    }

    private void refreshBudgetSummary() {
        double hours = draftShifts.stream().mapToDouble(ScheduleShiftDraftService.Shift::hours).sum();
        double scheduled = draftShifts.stream().mapToDouble(ScheduleShiftDraftService.Shift::paidHours).sum();
        draftCost.setText(String.format(Locale.CANADA,
                "%d shifts · %.1f service hours · %.1f scheduled hours including opening prep",
                draftShifts.size(), hours, scheduled));
        var parts = new java.util.ArrayList<String>();
        for (String role : List.of("Cook", "Dishwasher", "Server", "Bartender", "Host")) {
            double roleHours = draftShifts.stream().filter(shift -> shift.role().equals(role)
                            || "Cook".equals(role) && "Pizza Salad".equals(shift.role()))
                    .mapToDouble(ScheduleShiftDraftService.Shift::hours).sum();
            parts.add(String.format(Locale.CANADA, "%s: %.1f h", role, roleHours));
        }
        roleCostStatus.setText(String.join("   ·   ", parts));
    }

    private void removeShift() {
        var selected = shiftTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        draftShifts.remove(selected);
        shiftDraftChanged();
    }

    private void editShift(ScheduleShiftDraftService.Shift existing) {
        if (currentPreview == null || scheduleMonday.getValue() == null) return;
        Dialog<ScheduleShiftDraftService.Shift> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Draft Shift" : "Edit Draft Shift");
        DatePicker date = new DatePicker(existing == null
                ? "All days".equals(shiftDayFilter.getValue()) ? scheduleMonday.getValue()
                : LocalDate.parse(shiftDayFilter.getValue()) : existing.date());
        ComboBox<String> role = new ComboBox<>(FXCollections.observableArrayList(
                "Cook", "Pizza Salad", "Dishwasher", "Server", "Bartender", "Host"));
        role.setValue(existing == null ? "Server" : existing.role());
        TextField start = new TextField(existing == null ? "17:00" : existing.start().toString());
        TextField serviceStart = new TextField(existing == null ? "17:00" : existing.serviceStart().toString());
        TextField end = new TextField(existing == null ? "20:00" : existing.end().toString());
        VBox inputs = new VBox(10, new HBox(10, new Label("Date"), date, new Label("Role"), role),
                new HBox(10, new Label("Start (24h)"), start,
                        new Label("Service starts"), serviceStart, new Label("End (24h)"), end),
                new Label("Time before service is opening prep and counts toward scheduled hours."));
        inputs.setPadding(new Insets(16));
        dialog.getDialogPane().setContent(inputs);
        ButtonType save = new ButtonType("Apply", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        Node saveButton = dialog.getDialogPane().lookupButton(save);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            try {
                LocalTime startTime = LocalTime.parse(start.getText().trim());
                LocalTime serviceTime = LocalTime.parse(serviceStart.getText().trim());
                LocalTime endTime = LocalTime.parse(end.getText().trim());
                if (date.getValue() == null || date.getValue().isBefore(scheduleMonday.getValue())
                        || date.getValue().isAfter(scheduleMonday.getValue().plusDays(6))
                        || serviceTime.isBefore(startTime) || !endTime.isAfter(serviceTime))
                    throw new IllegalArgumentException("Choose a date in the schedule week and ordered shift times.");
            } catch (RuntimeException error) {
                new Alert(Alert.AlertType.WARNING,
                        "Use a date in the schedule week and times ordered Start, Service starts, End (for example 09:00, 11:00, 15:00).").showAndWait();
                event.consume();
            }
        });
        dialog.setResultConverter(button -> {
            if (button != save) return null;
            String department = role.getValue().equals("Cook") || role.getValue().equals("Pizza Salad")
                    || role.getValue().equals("Dishwasher") ? "BOH" : "FOH";
            return new ScheduleShiftDraftService.Shift(date.getValue(), department, role.getValue(),
                    LocalTime.parse(start.getText().trim()), LocalTime.parse(serviceStart.getText().trim()),
                    LocalTime.parse(end.getText().trim()));
        });
        dialog.showAndWait().ifPresent(updated -> {
            if (existing == null) draftShifts.add(updated);
            else draftShifts.set(draftShifts.indexOf(existing), updated);
            shiftDraftChanged();
        });
    }

    private void shiftDraftChanged() {
        coverageSummary.setText("Edited draft shifts: " + draftShifts.size() + " shifts · "
                + String.format(Locale.CANADA, "%.1f", draftShifts.stream()
                .mapToDouble(ScheduleShiftDraftService.Shift::hours).sum())
                + " service hours. Recheck hourly coverage after edits.");
        refreshBudgetSummary();
        assignConfiguredBoh();
        refreshWeekOverview();
        refreshShiftFilter();
    }

    private void loadAndAssignBoh() {
        if (draftShifts.isEmpty()) return;
        int request = ++employeeLoadVersion;
        configuredEmployees = null;
        assignments.clear();
        shiftTable.refresh();
        assignmentStatus.setText("Loading BOH employees...");
        Task<BohTeam> load = new Task<>() {
            @Override protected BohTeam call() {
                return DatabaseManager.isApiDatabase()
                        ? new BohTeam(labourApiClient.findEmployees(), labourApiClient.findPositions())
                        : new BohTeam(employeeDao.findAll(), positionDao.findAll());
            }
        };
        load.setOnSucceeded(event -> {
            if (request != employeeLoadVersion) return;
            var team = load.getValue();
            int oldCookId = cookPosition.getValue() == null ? 0 : cookPosition.getValue().getId();
            int oldDishwasherId = dishwasherPosition.getValue() == null ? 0 : dishwasherPosition.getValue().getId();
            var positions = team.positions().stream().filter(LabourPosition::isActive)
                    .filter(position -> "BOH".equalsIgnoreCase(position.getLabourGroup())).toList();
            cookPosition.getItems().setAll(positions);
            dishwasherPosition.getItems().setAll(positions);
            cookPosition.setValue(selectPosition(positions, oldCookId, "Cook"));
            dishwasherPosition.setValue(selectPosition(positions, oldDishwasherId, "Dishwasher"));
            configuredEmployees = team.employees();
            assignConfiguredBoh();
        });
        load.setOnFailed(event -> {
            if (request != employeeLoadVersion) return;
            configuredEmployees = null;
            assignments.clear();
            shiftTable.refresh();
            assignmentStatus.setText("BOH team could not be loaded: " + load.getException().getMessage());
        });
        Thread worker = new Thread(load, "load-boh-schedule-team");
        worker.setDaemon(true);
        worker.start();
    }

    private LabourPosition selectPosition(List<LabourPosition> positions, int priorId, String suggestedName) {
        return positions.stream().filter(position -> position.getId() == priorId).findFirst()
                .orElseGet(() -> positions.stream().filter(position ->
                        position.getName().equalsIgnoreCase(suggestedName)).findFirst().orElse(null));
    }

    private java.util.Map<String, Integer> rolePositions() {
        java.util.Map<String, Integer> mapping = new java.util.HashMap<>();
        if (cookPosition.getValue() != null) mapping.put("Cook", cookPosition.getValue().getId());
        if (cookPosition.getValue() != null) mapping.put("Pizza Salad", cookPosition.getValue().getId());
        if (dishwasherPosition.getValue() != null && (cookPosition.getValue() == null
                || dishwasherPosition.getValue().getId() != cookPosition.getValue().getId()))
            mapping.put("Dishwasher", dishwasherPosition.getValue().getId());
        return mapping;
    }

    private void assignConfiguredBoh() {
        assignments.clear();
        if (configuredEmployees == null) {
            assignmentStatus.setText("BOH team not loaded. Select Refresh BOH Team to try again.");
            shiftTable.refresh();
            return;
        }
        for (var assignment : assignmentService.assignBoh(draftShifts, configuredEmployees, rolePositions())) {
            assignments.put(assignment.shift(), assignment);
        }
        updateAssignmentStatus();
        shiftTable.refresh();
    }

    private void updateAssignmentStatus() {
        long filled = assignments.values().stream().filter(assignment -> "BOH".equals(assignment.shift().department())
                && assignment.filled()).count();
        long unfilled = draftShifts.stream().filter(shift -> "BOH".equals(shift.department())).count() - filled;
        assignmentStatus.setText("BOH preview: " + filled + " assigned, " + unfilled
                + " unassigned. Availability, role, Pizza Salad, opener/closer experience, "
                + "split-shift eligibility, 40 scheduled hours per week, and 10 hours between days are applied. "
                + "Changing shifts or refreshing the team replaces manual names. FOH assignment is pending.");
    }

    private void assignSelectedEmployee() {
        var shift = shiftTable.getSelectionModel().getSelectedItem();
        if (shift == null || !"BOH".equals(shift.department()) || configuredEmployees == null) return;
        var target = assignments.get(shift);
        if (target == null) return;
        var current = List.copyOf(assignments.values());
        var options = configuredEmployees.stream().filter(employee ->
                assignmentService.replacementIssue(target, employee, current, rolePositions()).isEmpty())
                .sorted(java.util.Comparator.comparing(LabourEmployee::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        if (options.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "No BOH employee meets this shift's availability, role, "
                    + "experience, and hours rules.").showAndWait();
            return;
        }
        var choices = new java.util.LinkedHashMap<String, LabourEmployee>();
        for (var employee : options) {
            boolean duplicateName = options.stream().filter(other ->
                    other.getName().equalsIgnoreCase(employee.getName())).count() > 1;
            choices.put(employee.getName() + (duplicateName ? " (#" + employee.getId() + ")" : ""), employee);
        }
        String selected = choices.entrySet().stream().filter(entry -> entry.getValue() == target.employee())
                .map(java.util.Map.Entry::getKey).findFirst().orElse(choices.keySet().iterator().next());
        ChoiceDialog<String> dialog = new ChoiceDialog<>(selected, choices.keySet());
        dialog.setTitle("Assign BOH Employee");
        dialog.setHeaderText(shift.role() + " · " + shift.date() + " · " + shift.start() + "–" + shift.end());
        dialog.setContentText("Employee");
        dialog.showAndWait().ifPresent(name -> {
            assignments.put(shift, new ScheduleEmployeeAssignmentService.Assignment(
                    shift, choices.get(name), "", target.opener(), target.closer()));
            updateAssignmentStatus();
            shiftTable.refresh();
        });
    }

    private void unassignSelectedEmployee() {
        var shift = shiftTable.getSelectionModel().getSelectedItem();
        if (shift == null || !"BOH".equals(shift.department())) return;
        var target = assignments.get(shift);
        if (target == null) return;
        assignments.put(shift, new ScheduleEmployeeAssignmentService.Assignment(
                shift, null, "Left unassigned by manager", target.opener(), target.closer()));
        updateAssignmentStatus();
        shiftTable.refresh();
    }

    private void updateShiftDayOptions() {
        String prior = shiftDayFilter.getValue();
        var days = new java.util.ArrayList<String>();
        days.add("All days");
        for (int day = 0; day < 7; day++) days.add(scheduleMonday.getValue().plusDays(day).toString());
        shiftDayFilter.getItems().setAll(days);
        shiftDayFilter.setValue(days.contains(prior) && !"All days".equals(prior)
                ? prior : scheduleMonday.getValue().toString());
        refreshShiftFilter();
        refreshWeekOverview();
    }

    private void refreshWeekOverview() {
        weekOverview.getChildren().clear();
        if (scheduleMonday.getValue() == null || draftShifts.isEmpty()) return;
        for (int offset = 0; offset < 7; offset++) {
            LocalDate date = scheduleMonday.getValue().plusDays(offset);
            long count = draftShifts.stream().filter(shift -> shift.date().equals(date)).count();
            Button day = new Button(date.format(DateTimeFormatter.ofPattern("EEE MMM d", Locale.CANADA))
                    + "\n" + count + " shifts");
            day.getStyleClass().add("schedule-day-button");
            if (date.toString().equals(shiftDayFilter.getValue())) day.getStyleClass().add("selected");
            day.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(day, Priority.ALWAYS);
            day.setOnAction(event -> shiftDayFilter.setValue(date.toString()));
            weekOverview.getChildren().add(day);
        }
    }

    private void updateCoverageDays() {
        LocalDate prior = coverageDay.getValue();
        var days = java.util.stream.IntStream.range(0, 7)
                .mapToObj(offset -> scheduleMonday.getValue().plusDays(offset)).toList();
        coverageDay.getItems().setAll(days);
        coverageDay.setValue(days.contains(prior) ? prior : days.getFirst());
        refreshCoverage();
    }

    private void refreshShiftFilter() {
        String day = shiftDayFilter.getValue();
        String department = shiftDepartmentFilter.getValue();
        visibleShifts.setPredicate(shift -> (day == null || "All days".equals(day)
                || shift.date().toString().equals(day))
                && (department == null || "All teams".equals(department)
                || shift.department().equals(department)));
        refreshWeekOverview();
        shiftHeadline.setText(draftShifts.isEmpty() ? "Import both reports to generate shifts."
                : "Showing " + visibleShifts.size() + " shifts · Week total " + draftShifts.size()
                + " shifts / " + String.format(Locale.CANADA, "%.1f", draftShifts.stream()
                .mapToDouble(ScheduleShiftDraftService.Shift::hours).sum()) + " service hours");
    }

    private <T> TableColumn<T, String> column(String title, Function<T, String> value) {
        TableColumn<T, String> result = new TableColumn<>(title);
        result.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(value.apply(cell.getValue())));
        return result;
    }

    private Button button(String title, Runnable action) {
        Button result = new Button(title);
        result.getStyleClass().add("primary-button");
        result.setOnAction(event -> action.run());
        return result;
    }

    private File choose(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel workbooks", "*.xlsx"));
        return chooser.showOpenDialog(getScene().getWindow());
    }

    private String money(double value) { return String.format(Locale.CANADA, "$%,.2f", value); }
    private String whole(double value) { return String.format(Locale.CANADA, "%,.0f", value); }
}
