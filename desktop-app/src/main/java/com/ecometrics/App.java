package com.ecometrics;

import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.Tweaks;
import com.ecometrics.Models.*;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.YearMonth;
import java.util.List;

public class App extends Application {

    private final ApiClient api = new ApiClient();

    // Form Controls
    private final TextField monthField = new TextField(YearMonth.now().toString());
    private final TextField kwhField = new TextField("250");
    private final ComboBox<String> dietBox = new ComboBox<>(
            FXCollections.observableArrayList("vegan", "vegetarian", "pescatarian", "mixed", "meat_heavy"));
    private final TextField carField = new TextField("120");
    private final TextField bikeField = new TextField("40");
    private final TextField busField = new TextField("60");
    private final TextField railField = new TextField("50");
    private final TextField flightField = new TextField("0");
    private final TextField lpgField = new TextField("14");
    private final TextField wasteField = new TextField("20");

    // Calculator Output Controls
    private final Label totalLabel = new Label("Total: -- kg CO2e / month");
    private final PieChart breakdownChart = new PieChart();
    private final ListView<String> recsList = new ListView<>();

    // History Controls
    private final TableView<FootprintRecord> historyTable = new TableView<>();

    // Community Stats Controls
    private final Label statsSummaryLabel = new Label("Loading community stats...");
    private final LineChart<String, Number> trendChart = createLineChart("Monthly Community Average", "Month", "Avg kg CO2e");
    private final BarChart<String, Number> benchmarkChart = createBarChart("Community vs. Global Benchmarks", "Category", "kg CO2e / month");
    private final BarChart<String, Number> distributionChart = createBarChart("Footprint Distribution (Histogram)", "Range (kg CO2e)", "Entries");
    private final PieChart dietPieChart = new PieChart();

    private final Label statusLabel = new Label("Ready");

    @Override
    public void start(Stage stage) {
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());

        dietBox.setValue("mixed");
        dietBox.setMaxWidth(Double.MAX_VALUE);

        totalLabel.getStyleClass().addAll(Styles.TITLE_2, Styles.SUCCESS);
        breakdownChart.setTitle("Emissions Breakdown");
        breakdownChart.setLabelsVisible(true);

        // Top Header with Theme Switcher
        Label appTitle = new Label("Ecometrics");
        appTitle.getStyleClass().add(Styles.TITLE_3);

        Label subtitle = new Label("Personal Carbon Footprint Tracker");
        subtitle.getStyleClass().add(Styles.TEXT_MUTED);

        VBox titleBox = new VBox(2, appTitle, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        List<Theme> themes = List.of(
                new PrimerLight(),
                new PrimerDark(),
                new NordLight(),
                new NordDark()
        );
        ComboBox<String> themeSwitcher = new ComboBox<>(
                FXCollections.observableArrayList(themes.stream().map(Theme::getName).toList())
        );
        themeSwitcher.setValue("Primer Light");
        themeSwitcher.setOnAction(e -> {
            int idx = themeSwitcher.getSelectionModel().getSelectedIndex();
            if (idx >= 0) {
                Application.setUserAgentStylesheet(themes.get(idx).getUserAgentStylesheet());
            }
        });

        HBox header = new HBox(12, titleBox, spacer, new Label("Theme:"), themeSwitcher);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(12, 16, 12, 16));

        // Tabs
        TabPane tabs = new TabPane(
                new Tab("Calculator & Tracker", buildCalculatorTab()),
                new Tab("Saved History", buildHistoryTab()),
                new Tab("Community Stats", buildStatsTab())
        );
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getStyleClass().add(Styles.TABS_CLASSIC);

        VBox topContainer = new VBox(header, new Separator(), tabs);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        // Status Bar
        statusLabel.getStyleClass().add(Styles.TEXT_SMALL);
        HBox statusBar = new HBox(statusLabel);
        statusBar.setPadding(new Insets(6, 16, 6, 16));
        VBox bottomContainer = new VBox(new Separator(), statusBar);

        BorderPane root = new BorderPane(topContainer, null, null, bottomContainer, null);
        Scene scene = new Scene(root, 1100, 760);

        stage.setTitle("Ecometrics Desktop");
        stage.setScene(scene);
        stage.show();

        refreshHistory();
        refreshStats();
    }

    private HBox buildCalculatorTab() {
        Label formHeading = new Label("Monthly Activity Inputs");
        formHeading.getStyleClass().add(Styles.TITLE_4);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);

        int r = 0;
        grid.addRow(r++, new Label("Month (YYYY-MM)"), monthField);
        grid.addRow(r++, new Label("Electricity (kWh)"), kwhField);
        grid.addRow(r++, new Label("Diet"), dietBox);
        grid.addRow(r++, new Label("Car (km)"), carField);
        grid.addRow(r++, new Label("Bike (km)"), bikeField);
        grid.addRow(r++, new Label("Bus (km)"), busField);
        grid.addRow(r++, new Label("Rail (km)"), railField);
        grid.addRow(r++, new Label("Flight (km)"), flightField);
        grid.addRow(r++, new Label("LPG (kg)"), lpgField);
        grid.addRow(r++, new Label("Waste (kg)"), wasteField);

        Button calcBtn = new Button("Calculate Only");
        calcBtn.getStyleClass().add(Styles.BUTTON_OUTLINED);
        calcBtn.setOnAction(e -> handleCalculate());

        Button saveBtn = new Button("Calculate & Save");
        saveBtn.getStyleClass().addAll(Styles.ACCENT);
        saveBtn.setOnAction(e -> handleSave());

        HBox buttons = new HBox(10, calcBtn, saveBtn);
        buttons.setPadding(new Insets(12, 0, 0, 0));

        VBox leftCard = new VBox(14, formHeading, grid, buttons);
        leftCard.setPadding(new Insets(18));

        ScrollPane leftScroll = new ScrollPane(leftCard);
        leftScroll.setFitToWidth(true);
        leftScroll.setMinWidth(350);
        leftScroll.setStyle("-fx-background-color: transparent;");

        Label recsHeading = new Label("Top Reduction Recommendations");
        recsHeading.getStyleClass().add(Styles.TITLE_4);
        recsList.getStyleClass().add(Tweaks.EDGE_TO_EDGE);

        VBox rightPane = new VBox(12, totalLabel, breakdownChart, recsHeading, recsList);
        rightPane.setPadding(new Insets(18));
        VBox.setVgrow(recsList, Priority.ALWAYS);

        HBox container = new HBox(12, leftScroll, new Separator(Orientation.VERTICAL), rightPane);
        HBox.setHgrow(rightPane, Priority.ALWAYS);
        return container;
    }

    private VBox buildHistoryTab() {
        TableColumn<FootprintRecord, String> monthCol = new TableColumn<>("Month");
        monthCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().month()));

        TableColumn<FootprintRecord, String> totalCol = new TableColumn<>("Total (kg CO2e)");
        totalCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().result() != null ? String.valueOf(c.getValue().result().totalKgCO2e()) : "0"));

        TableColumn<FootprintRecord, String> elecCol = new TableColumn<>("Electricity");
        elecCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().result() != null ? String.valueOf(c.getValue().result().breakdown().electricity()) : "0"));

        TableColumn<FootprintRecord, String> transCol = new TableColumn<>("Transport");
        transCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().result() != null ? String.valueOf(c.getValue().result().breakdown().transport()) : "0"));

        TableColumn<FootprintRecord, String> foodCol = new TableColumn<>("Food");
        foodCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().result() != null ? String.valueOf(c.getValue().result().breakdown().food()) : "0"));

        historyTable.getColumns().addAll(monthCol, totalCol, elecCol, transCol, foodCol);
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historyTable.getStyleClass().addAll(Styles.BORDERED, Styles.STRIPED);

        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add(Styles.BUTTON_OUTLINED);
        refreshBtn.setOnAction(e -> refreshHistory());

        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.getStyleClass().addAll(Styles.DANGER);
        deleteBtn.setOnAction(e -> {
            FootprintRecord selected = historyTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                setStatus("Deleting " + selected.month() + "...");
                api.deleteFootprint(selected._id())
                        .thenRun(this::refreshHistory)
                        .exceptionally(ex -> { showError(ex); return null; });
            }
        });

        HBox toolbar = new HBox(10, refreshBtn, deleteBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(12, toolbar, historyTable);
        box.setPadding(new Insets(18));
        VBox.setVgrow(historyTable, Priority.ALWAYS);
        return box;
    }

    private ScrollPane buildStatsTab() {
        Label heading = new Label("Community Insights & Benchmarks");
        heading.getStyleClass().add(Styles.TITLE_3);

        Button refreshStatsBtn = new Button("Refresh Charts");
        refreshStatsBtn.getStyleClass().add(Styles.ACCENT);
        refreshStatsBtn.setOnAction(e -> refreshStats());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(12, heading, spacer, refreshStatsBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);

        statsSummaryLabel.getStyleClass().add(Styles.TEXT_BOLD);

        dietPieChart.setTitle("Community Diet Share (%)");
        dietPieChart.setLabelsVisible(true);

        // Configure 2x2 responsive chart grid
        GridPane chartsGrid = new GridPane();
        chartsGrid.setHgap(16);
        chartsGrid.setVgap(16);

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(50);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(50);
        chartsGrid.getColumnConstraints().addAll(col1, col2);

        trendChart.setPrefHeight(300);
        benchmarkChart.setPrefHeight(300);
        distributionChart.setPrefHeight(300);
        dietPieChart.setPrefHeight(300);

        chartsGrid.add(trendChart, 0, 0);
        chartsGrid.add(benchmarkChart, 1, 0);
        chartsGrid.add(distributionChart, 0, 1);
        chartsGrid.add(dietPieChart, 1, 1);

        VBox content = new VBox(16, topBar, statsSummaryLabel, new Separator(), chartsGrid);
        content.setPadding(new Insets(20));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private LineChart<String, Number> createLineChart(String title, String xLabel, String yLabel) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel(xLabel);
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(yLabel);
        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        return chart;
    }

    private BarChart<String, Number> createBarChart(String title, String xLabel, String yLabel) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel(xLabel);
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(yLabel);
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        return chart;
    }

    private void handleCalculate() {
        try {
            CalcRequest req = new CalcRequest(
                    parse(kwhField),
                    dietBox.getValue(),
                    new KmInput(parse(carField), parse(bikeField), parse(busField), parse(railField), parse(flightField)),
                    parse(lpgField),
                    parse(wasteField)
            );
            setStatus("Calculating...");
            api.calculate(req)
                    .thenAccept(res -> Platform.runLater(() -> {
                        displayResult(res);
                        setStatus("Calculated.");
                    }))
                    .exceptionally(ex -> { showError(ex); return null; });
        } catch (NumberFormatException ex) {
            setStatus("Invalid numeric input.");
        }
    }

    private void handleSave() {
        try {
            SaveFootprintRequest req = new SaveFootprintRequest(
                    monthField.getText().trim(),
                    parse(kwhField),
                    dietBox.getValue(),
                    new KmInput(parse(carField), parse(bikeField), parse(busField), parse(railField), parse(flightField)),
                    parse(lpgField),
                    parse(wasteField)
            );
            setStatus("Saving footprint...");
            api.saveFootprint(req)
                    .thenAccept(saved -> Platform.runLater(() -> {
                        if (saved.result() != null) displayResult(saved.result());
                        refreshHistory();
                        refreshStats();
                        setStatus("Saved month " + saved.month());
                    }))
                    .exceptionally(ex -> { showError(ex); return null; });
        } catch (NumberFormatException ex) {
            setStatus("Invalid numeric input.");
        }
    }

    private void displayResult(CalcResult res) {
        totalLabel.setText(String.format("Total: %.1f kg CO2e / month", res.totalKgCO2e()));
        Breakdown b = res.breakdown();
        breakdownChart.setData(FXCollections.observableArrayList(
                new PieChart.Data("Electricity (" + b.electricity() + ")", b.electricity()),
                new PieChart.Data("Transport (" + b.transport() + ")", b.transport()),
                new PieChart.Data("Food (" + b.food() + ")", b.food()),
                new PieChart.Data("Household (" + b.household() + ")", b.household())
        ));
        recsList.setItems(FXCollections.observableArrayList(
                res.recommendations().stream()
                        .map(r -> String.format("%s — Save %.1f kg/mo", r.action(), r.savingKgPerMonth()))
                        .toList()
        ));
    }

    private void refreshHistory() {
        api.listFootprints()
                .thenAccept(list -> Platform.runLater(() -> historyTable.setItems(FXCollections.observableArrayList(list))))
                .exceptionally(ex -> { showError(ex); return null; });
    }

    private void refreshStats() {
        api.getStats().thenCombine(api.getBenchmarks(), (s, b) -> {
            Platform.runLater(() -> {
                if (!s.enoughData()) {
                    statsSummaryLabel.setText(String.format(
                            "Contributors: %d / %d required to show community averages. Run 'npm run seed' in backend to populate sample users.",
                            s.users(), s.minUsers()));
                    trendChart.getData().clear();
                    benchmarkChart.getData().clear();
                    distributionChart.getData().clear();
                    dietPieChart.getData().clear();
                    return;
                }

                statsSummaryLabel.setText(String.format(
                        "Contributors: %d users (%d monthly entries)   |   Community Avg: %.1f kg CO2e/mo   |   Median: %.1f kg CO2e/mo",
                        s.users(), s.entries(), s.avgMonthlyKg(), s.medianMonthlyKg()));

                // 1. Monthly Trend LineChart
                XYChart.Series<String, Number> trendSeries = new XYChart.Series<>();
                if (s.trend() != null) {
                    for (TrendPoint pt : s.trend()) {
                        trendSeries.getData().add(new XYChart.Data<>(pt.month(), pt.avgKg()));
                    }
                }
                trendChart.getData().setAll(trendSeries);

                // 2. Benchmarks Comparison BarChart
                XYChart.Series<String, Number> benchSeries = new XYChart.Series<>();
                benchSeries.getData().add(new XYChart.Data<>("Community Avg", s.avgMonthlyKg()));
                benchSeries.getData().add(new XYChart.Data<>("Community Median", s.medianMonthlyKg()));
                if (b.perCapita() != null) {
                    for (PerCapitaBenchmark pc : b.perCapita()) {
                        benchSeries.getData().add(new XYChart.Data<>(pc.region() + " Avg", pc.monthlyKgCO2()));
                    }
                }
                benchmarkChart.getData().setAll(benchSeries);

                // 3. Distribution Histogram BarChart
                XYChart.Series<String, Number> distSeries = new XYChart.Series<>();
                if (s.distribution() != null) {
                    for (DistBucket bucket : s.distribution()) {
                        distSeries.getData().add(new XYChart.Data<>(bucket.range(), bucket.count()));
                    }
                }
                distributionChart.getData().setAll(distSeries);

                // 4. Diet Breakdown PieChart
                if (s.diets() != null) {
                    dietPieChart.setData(FXCollections.observableArrayList(
                            s.diets().stream()
                                    .map(d -> new PieChart.Data(d.diet() + " (" + d.share() + "%)", d.share()))
                                    .toList()
                    ));
                }
            });
            return null;
        }).exceptionally(ex -> {
            showError(ex);
            return null;
        });
    }

    private double parse(TextField f) {
        String text = f.getText().trim();
        return text.isEmpty() ? 0.0 : Double.parseDouble(text);
    }

    private void setStatus(String msg) {
        Platform.runLater(() -> statusLabel.setText(msg));
    }

    private void showError(Throwable ex) {
        Platform.runLater(() -> {
            setStatus("Error: " + ex.getMessage());
            Alert alert = new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK);
            alert.showAndWait();
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}