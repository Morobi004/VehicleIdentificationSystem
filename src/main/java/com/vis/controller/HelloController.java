package com.vis.controller;

import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import com.vis.database.*;
import com.vis.model.Session;
import com.vis.model.*;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.collections.*;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.net.URL;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

//Main Controller — MVC Pattern.//
public class HelloController implements Initializable {

    // ── DAOs — each handles SQL queries for one DB table
    private final VehicleDAO       vehicleDAO       = new VehicleDAO();
    private final CustomerDAO      customerDAO      = new CustomerDAO();
    private final ServiceRecordDAO serviceRecordDAO = new ServiceRecordDAO();
    private final PoliceReportDAO  policeReportDAO  = new PoliceReportDAO();

    //Rows per page for paginated tables
    private static final int PAGE_SIZE = 12;

    // In-memory data lists — ObservableList auto-refreshes the TableView
    private ObservableList<Vehicle>       allVehicles  = FXCollections.observableArrayList();
    private ObservableList<Customer>      allCustomers = FXCollections.observableArrayList();
    private ObservableList<ServiceRecord> allServices  = FXCollections.observableArrayList();
    private ObservableList<PoliceReport>  allReports   = FXCollections.observableArrayList();

    //  Navigation buttons (sidebar)
    @FXML private Button btnDashboard, btnVehicles, btnCustomers, btnWorkshop, btnPolice;

    // Status bar labels and live clock
    @FXML private Label  lblDbStatus, lblStatus, lblClock, lblCurrentUser;

    // Quick Search button
    @FXML private Button btnSearch;

    //Layout  one panel per module, only one visible at a time
    @FXML private StackPane contentStack;
    @FXML private VBox      pnlDashboard, pnlVehicles, pnlCustomers, pnlWorkshop, pnlPolice;

    // Dashboard KPI labels, fleet ProgressBar and recent vehicles table
    @FXML private Label             kpiVehicles, kpiCustomers, kpiServices, kpiReports;
    @FXML private ProgressBar       progressBarFleet;   // shows % of active vehicles
    @FXML private ProgressIndicator progressIndicator;
    @FXML private Label             lblFleetPct;
    @FXML private TableView<Vehicle>           tblDashRecent;
    @FXML private TableColumn<Vehicle,String>  dashColReg, dashColMake, dashColModel, dashColOwner, dashColStatus;
    @FXML private TableColumn<Vehicle,Integer> dashColYear;

    //  Vehicles module
    @FXML private TextField                    txtVehicleSearch;
    @FXML private TableView<Vehicle>           tblVehicles;
    @FXML private TableColumn<Vehicle,Integer> vColId, vColYear;
    @FXML private TableColumn<Vehicle,String>  vColReg, vColMake, vColModel, vColOwner, vColStatus;
    @FXML private TableColumn<Vehicle,Void>    vColActions;
    @FXML private Pagination                   vehiclePagination;

    //  Customers module
    @FXML private TextField                     txtCustomerSearch;
    @FXML private TableView<Customer>           tblCustomers;
    @FXML private TableColumn<Customer,Integer> cColId;
    @FXML private TableColumn<Customer,String>  cColName, cColAddress, cColPhone, cColEmail;
    @FXML private TableColumn<Customer,Void>    cColActions;
    @FXML private Pagination                    customerPagination;

    // Workshop module — vboxServiceTypes sits inside a ScrollPane
    @FXML private VBox                               vboxServiceTypes;
    @FXML private TextField                          txtServiceSearch;
    @FXML private TableView<ServiceRecord>           tblServices;
    @FXML private TableColumn<ServiceRecord,Integer> sColId;
    @FXML private TableColumn<ServiceRecord,String>  sColReg, sColDate, sColType, sColDesc;
    @FXML private TableColumn<ServiceRecord,Double>  sColCost;
    @FXML private TableColumn<ServiceRecord,Void>    sColActions;

    //Police module
    @FXML private TextField                         txtReportSearch;
    @FXML private TableView<PoliceReport>           tblReports;
    @FXML private TableColumn<PoliceReport,Integer> pColId;
    @FXML private TableColumn<PoliceReport,String>  pColReg, pColDate, pColType, pColDesc, pColOfficer, pColStatus;
    @FXML private TableColumn<PoliceReport,Void>    pColActions;
    @FXML private Pagination                        policePagination;


    // INITIALIZE

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTableColumns();
        setupActionColumns();
        setupDropShadow();
        setupFadeTransition();
        populateScrollPaneItems();
        startClock();
        testDbConnection();
        loadAllData();
        applyRoleAccess();

        // Enter key triggers search in Workshop and Police
        txtServiceSearch.setOnAction(e -> onServiceSearch());
        txtReportSearch.setOnAction(e -> onReportSearch());
    }


    // ROLE-BASED ACCESS — reads Session singleton set during login


    /**
     * Shows/hides nav buttons based on the logged-in user's role.
     * ADMIN=all, OFFICER=police, TECHNICIAN=workshop, RECEPTIONIST=vehicles+customers.
     */
    private void applyRoleAccess() {
        Session s = Session.getInstance();
        if (!s.isLoggedIn()) return;

        // Show username and role in the header
        if (lblCurrentUser != null)
            lblCurrentUser.setText("\ud83d\udc64 " + s.getCurrentUser().getFullName()
                    + "  [" + s.getCurrentUser().getRole() + "]");

        // Hide nav buttons the role cannot access
        if (btnVehicles  != null) btnVehicles.setVisible(s.canAccessVehicles());
        if (btnCustomers != null) btnCustomers.setVisible(s.canAccessCustomers());
        if (btnWorkshop  != null) btnWorkshop.setVisible(s.canAccessWorkshop());
        if (btnPolice    != null) btnPolice.setVisible(s.canAccessPolice());

        // Navigate to the first allowed panel
        if      (s.canAccessVehicles()) onShowVehicles();
        else if (s.canAccessWorkshop()) onShowWorkshop();
        else if (s.canAccessPolice())   onShowPolice();
        else                            onShowDashboard();
    }

    // TABLE COLUMN SETUP — binds each column to a model getter via reflection
    private void setupTableColumns() {
        // Dashboard recent vehicles
        dashColReg.setCellValueFactory(new PropertyValueFactory<>("registrationNumber"));
        dashColMake.setCellValueFactory(new PropertyValueFactory<>("make"));
        dashColModel.setCellValueFactory(new PropertyValueFactory<>("model"));
        dashColYear.setCellValueFactory(new PropertyValueFactory<>("year"));
        dashColOwner.setCellValueFactory(new PropertyValueFactory<>("ownerName"));
        dashColStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        styleStatusColumn(dashColStatus);

        // Vehicles
        vColId.setCellValueFactory(new PropertyValueFactory<>("id"));
        vColReg.setCellValueFactory(new PropertyValueFactory<>("registrationNumber"));
        vColMake.setCellValueFactory(new PropertyValueFactory<>("make"));
        vColModel.setCellValueFactory(new PropertyValueFactory<>("model"));
        vColYear.setCellValueFactory(new PropertyValueFactory<>("year"));
        vColOwner.setCellValueFactory(new PropertyValueFactory<>("ownerName"));
        vColStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        styleStatusColumn(vColStatus);

        // Customers
        cColId.setCellValueFactory(new PropertyValueFactory<>("id"));
        cColName.setCellValueFactory(new PropertyValueFactory<>("name"));
        cColAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        cColPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        cColEmail.setCellValueFactory(new PropertyValueFactory<>("email"));

        // Workshop
        sColId.setCellValueFactory(new PropertyValueFactory<>("id"));
        sColReg.setCellValueFactory(new PropertyValueFactory<>("registrationNumber"));
        sColDate.setCellValueFactory(new PropertyValueFactory<>("serviceDate"));
        sColType.setCellValueFactory(new PropertyValueFactory<>("serviceType"));
        sColDesc.setCellValueFactory(new PropertyValueFactory<>("description"));
        sColCost.setCellValueFactory(new PropertyValueFactory<>("cost"));

        // Police
        pColId.setCellValueFactory(new PropertyValueFactory<>("id"));
        pColReg.setCellValueFactory(new PropertyValueFactory<>("registrationNumber"));
        pColDate.setCellValueFactory(new PropertyValueFactory<>("reportDate"));
        pColType.setCellValueFactory(new PropertyValueFactory<>("reportType"));
        pColDesc.setCellValueFactory(new PropertyValueFactory<>("description"));
        pColOfficer.setCellValueFactory(new PropertyValueFactory<>("officerName"));
        pColStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        styleStatusColumn(pColStatus);
    }



     // Polymorphism: works for Vehicle, PoliceReport, or any type T.

    @SuppressWarnings("unchecked")
    private <T> void styleStatusColumn(TableColumn<T, String> col) {
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                switch (item.toLowerCase()) {
                    case "active": case "closed": case "paid":
                        setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold;"); break;
                    case "stolen": case "open": case "unpaid":
                        setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;"); break;
                    default:
                        setStyle("-fx-text-fill: #f39c12; -fx-font-weight: bold;");
                }
            }
        });
    }

    // ACTION COLUMNS Edit & Delete buttons per row

    private void setupActionColumns() {
        setupVehicleActions();
        setupCustomerActions();
        setupServiceActions();
        setupPoliceActions();
    }

    // Returns a styled button for table row actions
    private Button actionBtn(String text, String color) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color:" + color + "; -fx-text-fill:white; "
                + "-fx-font-size:11px; -fx-padding:3 8; -fx-background-radius:4; "
                + "-fx-cursor:hand; -fx-border-width:0;");
        return b;
    }

    // Edit opens a pre-filled form; Delete selects the row then confirms deletion
    private void setupVehicleActions() {
        vColActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit   = actionBtn("\u270f Edit",         "#4f8ef7");
            private final Button btnDelete = actionBtn("\ud83d\uddd1 Delete", "#c0392b");
            private final HBox   box       = new HBox(6, btnEdit, btnDelete);
            {
                box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                btnEdit.setOnAction(e -> onVehicleEditRow(getTableView().getItems().get(getIndex())));
                btnDelete.setOnAction(e -> {
                    tblVehicles.getSelectionModel().select(getTableView().getItems().get(getIndex()));
                    onVehicleDelete();
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty); setGraphic(empty ? null : box);
            }
        });
    }

    private void setupCustomerActions() {
        cColActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit   = actionBtn("\u270f Edit",         "#4f8ef7");
            private final Button btnDelete = actionBtn("\ud83d\uddd1 Delete", "#c0392b");
            private final HBox   box       = new HBox(6, btnEdit, btnDelete);
            {
                box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                btnEdit.setOnAction(e -> onCustomerEditRow(getTableView().getItems().get(getIndex())));
                btnDelete.setOnAction(e -> {
                    tblCustomers.getSelectionModel().select(getTableView().getItems().get(getIndex()));
                    onCustomerDelete();
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty); setGraphic(empty ? null : box);
            }
        });
    }

    private void setupServiceActions() {
        sColActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit   = actionBtn("\u270f Edit",         "#4f8ef7");
            private final Button btnDelete = actionBtn("\ud83d\uddd1 Delete", "#c0392b");
            private final HBox   box       = new HBox(6, btnEdit, btnDelete);
            {
                box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                btnEdit.setOnAction(e -> onServiceEditRow(getTableView().getItems().get(getIndex())));
                btnDelete.setOnAction(e -> onServiceDeleteRow(getTableView().getItems().get(getIndex())));
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty); setGraphic(empty ? null : box);
            }
        });
    }

    private void setupPoliceActions() {
        pColActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit   = actionBtn("\u270f Edit",         "#4f8ef7");
            private final Button btnDelete = actionBtn("\ud83d\uddd1 Delete", "#c0392b");
            private final HBox   box       = new HBox(6, btnEdit, btnDelete);
            {
                box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                btnEdit.setOnAction(e -> onReportEditRow(getTableView().getItems().get(getIndex())));
                btnDelete.setOnAction(e -> onReportDeleteRow(getTableView().getItems().get(getIndex())));
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty); setGraphic(empty ? null : box);
            }
        });
    }


    // ROW EDIT / DELETE HANDLER


    private void onVehicleEditRow(Vehicle v) {
        buildVehicleDialog(v, edited -> {
            v.setRegistrationNumber(edited.getRegistrationNumber());
            v.setMake(edited.getMake());
            v.setModel(edited.getModel());
            v.setYear(edited.getYear());
            try { vehicleDAO.update(v); } catch (SQLException ignored) {}
            tblVehicles.refresh(); refreshDashboard();
            setStatus("Vehicle '" + v.getRegistrationNumber() + "' updated.");
        });
    }

    // Persists current Vehicle state to DB; falls back to local update if offline
    private void onVehicleUpdateRow(Vehicle v) {
        try { vehicleDAO.update(v); setStatus("Vehicle '" + v.getRegistrationNumber() + "' saved to DB."); }
        catch (SQLException e) { setStatus("Demo \u2014 vehicle updated locally."); }
        tblVehicles.refresh(); refreshDashboard();
    }

    // Opens pre-filled Customer form; saves to DB on confirm
    private void onCustomerEditRow(Customer c) {
        buildCustomerDialog(c, edited -> {
            c.setName(edited.getName()); c.setAddress(edited.getAddress());
            c.setPhone(edited.getPhone()); c.setEmail(edited.getEmail());
            try { customerDAO.update(c); } catch (SQLException ignored) {}
            tblCustomers.refresh();
            setStatus("Customer '" + c.getName() + "' updated.");
        });
    }

    // Persists current Customer state to DB
    private void onCustomerUpdateRow(Customer c) {
        try { customerDAO.update(c); setStatus("Customer '" + c.getName() + "' saved to DB."); }
        catch (SQLException e) { setStatus("Demo \u2014 customer updated locally."); }
        tblCustomers.refresh();
    }

    // Opens pre-filled Service Record form; saves to DB on confirm
    private void onServiceEditRow(ServiceRecord sr) {
        buildServiceDialog(sr, edited -> {
            sr.setServiceType(edited.getServiceType());
            sr.setDescription(edited.getDescription());
            sr.setCost(edited.getCost());
            try { serviceRecordDAO.update(sr); } catch (SQLException ignored) {}
            tblServices.refresh();
            setStatus("Service record updated.");
        });
    }

    // Persists current ServiceRecord to DB
    private void onServiceUpdateRow(ServiceRecord sr) {
        try { serviceRecordDAO.update(sr); setStatus("Service record #" + sr.getId() + " saved to DB."); }
        catch (SQLException e) { setStatus("Demo \u2014 record updated locally."); }
        tblServices.refresh();
    }

    // Confirms then deletes service record from DB and removes from UI list
    private void onServiceDeleteRow(ServiceRecord sr) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete service record #" + sr.getId() + "?", ButtonType.YES, ButtonType.NO);
        styleDialog(confirm);
        confirm.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                try { serviceRecordDAO.delete(sr.getId()); } catch (SQLException ignored) {}
                allServices.remove(sr);
                tblServices.setItems(allServices);
                refreshDashboard();
                setStatus("Service record #" + sr.getId() + " deleted.");
            }
        });
    }

    // Opens pre-filled Police Report form; saves to DB on confirm
    private void onReportEditRow(PoliceReport r) {
        buildReportDialog(r, edited -> {
            r.setReportType(edited.getReportType()); r.setDescription(edited.getDescription());
            r.setOfficerName(edited.getOfficerName()); r.setStatus(edited.getStatus());
            try { policeReportDAO.update(r); } catch (SQLException ignored) {}
            tblReports.refresh();
            setStatus("Report #" + r.getId() + " updated.");
        });
    }

    // Persists current PoliceReport to DB
    private void onReportUpdateRow(PoliceReport r) {
        try { policeReportDAO.update(r); setStatus("Report #" + r.getId() + " saved to DB."); }
        catch (SQLException e) { setStatus("Demo \u2014 report updated locally."); }
        tblReports.refresh();
    }

    // Confirms then deletes police report from DB and removes from UI list
    private void onReportDeleteRow(PoliceReport r) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete report #" + r.getId() + "?", ButtonType.YES, ButtonType.NO);
        styleDialog(confirm);
        confirm.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                try { policeReportDAO.delete(r.getId()); } catch (SQLException ignored) {}
                allReports.remove(r); refreshPolicePage(0); refreshDashboard();
                setStatus("Report #" + r.getId() + " deleted.");
            }
        });
    }




    // Vehicle form — validates year (NumberFormatException) and empty registration
    private void buildVehicleDialog(Vehicle existing, java.util.function.Consumer<Vehicle> callback) {
        GridPane grid = formGrid();
        TextField tfReg   = styled(new TextField(), existing == null ? "" : existing.getRegistrationNumber());
        TextField tfMake  = styled(new TextField(), existing == null ? "" : existing.getMake());
        TextField tfModel = styled(new TextField(), existing == null ? "" : existing.getModel());
        TextField tfYear  = styled(new TextField(), existing == null ? "2024" : String.valueOf(existing.getYear()));
        grid.add(lbl("Registration:"), 0,0); grid.add(tfReg,   1,0);
        grid.add(lbl("Make:"),         0,1); grid.add(tfMake,  1,1);
        grid.add(lbl("Model:"),        0,2); grid.add(tfModel, 1,2);
        grid.add(lbl("Year:"),         0,3); grid.add(tfYear,  1,3);
        showFormStage(existing == null ? "Add Vehicle" : "Edit Vehicle", grid, x -> {
            try {
                String reg = tfReg.getText().trim();
                if (reg.isEmpty()) { alert("Required", "Registration cannot be empty."); return null; }
                return new Vehicle(existing == null ? 0 : existing.getId(),
                        reg, tfMake.getText(), tfModel.getText(),
                        Integer.parseInt(tfYear.getText()),
                        1, "Unknown", existing == null ? "Active" : existing.getStatus());
            } catch (NumberFormatException e) {
                alert("Invalid Input", "Year must be a number."); return null;
            }
        }, callback);
    }

    // Customer form — validates name not empty
    private void buildCustomerDialog(Customer existing, java.util.function.Consumer<Customer> callback) {
        GridPane grid = formGrid();
        TextField tfName    = styled(new TextField(), existing == null ? "" : existing.getName());
        TextField tfAddress = styled(new TextField(), existing == null ? "" : existing.getAddress());
        TextField tfPhone   = styled(new TextField(), existing == null ? "" : existing.getPhone());
        TextField tfEmail   = styled(new TextField(), existing == null ? "" : existing.getEmail());
        grid.add(lbl("Name:"),    0,0); grid.add(tfName,    1,0);
        grid.add(lbl("Address:"), 0,1); grid.add(tfAddress, 1,1);
        grid.add(lbl("Phone:"),   0,2); grid.add(tfPhone,   1,2);
        grid.add(lbl("Email:"),   0,3); grid.add(tfEmail,   1,3);
        showFormStage(existing == null ? "Add Customer" : "Edit Customer", grid, x -> {
            String n = tfName.getText().trim();
            if (n.isEmpty()) { alert("Required", "Name cannot be empty."); return null; }
            return new Customer(existing == null ? 0 : existing.getId(),
                    n, tfAddress.getText(), tfPhone.getText(), tfEmail.getText());
        }, callback);
    }

    // Service form  validates cost (NumberFormatException caught)
    private void buildServiceDialog(ServiceRecord existing, java.util.function.Consumer<ServiceRecord> callback) {
        GridPane grid = formGrid();
        TextField tfType = styled(new TextField(), existing == null ? "" : existing.getServiceType());
        TextField tfDesc = styled(new TextField(), existing == null ? "" : existing.getDescription());
        TextField tfCost = styled(new TextField(), existing == null ? "0.00" : String.valueOf(existing.getCost()));
        grid.add(lbl("Type:"),        0,0); grid.add(tfType, 1,0);
        grid.add(lbl("Description:"), 0,1); grid.add(tfDesc, 1,1);
        grid.add(lbl("Cost (M):"),    0,2); grid.add(tfCost, 1,2);
        showFormStage(existing == null ? "Add Service Record" : "Edit Service Record", grid, x -> {
            try {
                return new ServiceRecord(
                        existing == null ? 0 : existing.getId(),
                        existing == null ? 0 : existing.getVehicleId(),
                        existing == null ? "" : existing.getRegistrationNumber(),
                        existing == null ? LocalDate.now() : existing.getServiceDate(),
                        tfType.getText(), tfDesc.getText(), Double.parseDouble(tfCost.getText()));
            } catch (NumberFormatException e) {
                alert("Invalid Input", "Cost must be a number."); return null;
            }
        }, callback);
    }

    // Police Report form
    private void buildReportDialog(PoliceReport existing, java.util.function.Consumer<PoliceReport> callback) {
        GridPane grid = formGrid();
        TextField tfType    = styled(new TextField(), existing == null ? "" : existing.getReportType());
        TextField tfDesc    = styled(new TextField(), existing == null ? "" : existing.getDescription());
        TextField tfOfficer = styled(new TextField(), existing == null ? "" : existing.getOfficerName());
        TextField tfStatus  = styled(new TextField(), existing == null ? "Open" : existing.getStatus());
        grid.add(lbl("Type:"),    0,0); grid.add(tfType,    1,0);
        grid.add(lbl("Desc:"),    0,1); grid.add(tfDesc,    1,1);
        grid.add(lbl("Officer:"), 0,2); grid.add(tfOfficer, 1,2);
        grid.add(lbl("Status:"),  0,3); grid.add(tfStatus,  1,3);
        showFormStage(existing == null ? "File Police Report" : "Edit Police Report", grid, x ->
                        new PoliceReport(existing == null ? 0 : existing.getId(),
                                existing == null ? 0 : existing.getVehicleId(),
                                existing == null ? "" : existing.getRegistrationNumber(),
                                existing == null ? LocalDate.now() : existing.getReportDate(),
                                tfType.getText(), tfDesc.getText(),
                                tfOfficer.getText(), tfStatus.getText()),
                callback);
    }


    // VISUAL EFFECTS


    // DropShadow on Quick Search button blue glow effect
    private void setupDropShadow() {
        DropShadow ds = new DropShadow();
        ds.setColor(Color.web("#4f8ef7", 0.7));
        ds.setRadius(14);
        ds.setSpread(0.2);
        if (btnSearch != null) btnSearch.setEffect(ds);
    }

    // FadeTransition — Quick Search button pulses between opacity 1.0 and 0.45 forever
    private void setupFadeTransition() {
        if (btnSearch == null) return;
        FadeTransition ft = new FadeTransition(Duration.seconds(1.6), btnSearch);
        ft.setFromValue(1.0);
        ft.setToValue(0.45);
        ft.setAutoReverse(true);
        ft.setCycleCount(Animation.INDEFINITE);
        ft.play();
    }


    // SCROLL PANE — fills Workshop service type list

    private void populateScrollPaneItems() {
        if (vboxServiceTypes == null) return;
        String[] types = {
                "Oil Change", "Tyre Rotation", "Brake Inspection", "Engine Tune-up",
                "Air Filter Replacement", "Transmission Service", "Coolant Flush",
                "Battery Replacement", "Wheel Alignment", "Suspension Check",
                "AC Service", "Exhaust Inspection", "Fuel System Cleaning",
                "Timing Belt Replacement", "Spark Plug Replacement", "Clutch Service",
                "Differential Service", "Power Steering Flush", "Windscreen Repair",
                "Bodywork & Paint", "Electrical Diagnostics", "Safety Inspection"
        };
        for (String t : types) {
            Label lbl = new Label(t);
            lbl.getStyleClass().add("scroll-item"); // styled in styles.css
            lbl.setMaxWidth(Double.MAX_VALUE);
            VBox.setMargin(lbl, new Insets(2, 0, 2, 0));
            vboxServiceTypes.getChildren().add(lbl);
        }
    }


    // LIVE CLOCK — updates lblClock every second via Timeline

    private void startClock() {
        Timeline clock = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (lblClock != null)
                lblClock.setText(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        }));
        clock.setCycleCount(Animation.INDEFINITE);
        clock.play();
    }


    // DATABASE — connection test and data loading (JDBC / PostgreSQL)



    private void testDbConnection() {
        new Thread(() -> {
            try (Connection conn = DBConnection.getConnection()) {
                if (conn != null && !conn.isClosed()) {
                    Platform.runLater(() -> {
                        lblDbStatus.setText("\u2714 Connected");
                        lblDbStatus.getStyleClass().setAll("status-badge-ok");
                        setStatus("Database connected successfully.");
                    });
                }
            } catch (SQLException e) {
                // DB offline — show error and switch to demo data
                Platform.runLater(() -> {
                    lblDbStatus.setText("\u2718 Not Connected\n(demo mode)");
                    lblDbStatus.getStyleClass().setAll("status-badge-error");
                    setStatus("DB offline \u2014 showing demo data. " + e.getMessage());
                    loadDemoData();
                });
            }
        }, "db-test-thread").start();
    }


    private void loadAllData() {
        progressIndicator.setProgress(-1); // indeterminate spinner
        new Thread(() -> {
            try {
                List<Vehicle>       v = vehicleDAO.findAll();
                List<Customer>      c = customerDAO.findAll();
                List<ServiceRecord> s = serviceRecordDAO.findAll();
                List<PoliceReport>  p = policeReportDAO.findAll();
                Platform.runLater(() -> {
                    allVehicles.setAll(v);
                    allCustomers.setAll(c);
                    allServices.setAll(s);
                    allReports.setAll(p);
                    refreshDashboard();
                    bindPagination();
                    progressIndicator.setProgress(1.0); // done
                    setStatus("Data loaded \u2014 " + v.size() + " vehicles.");
                });
            } catch (SQLException e) {
                Platform.runLater(() -> {
                    progressIndicator.setProgress(0);
                    setStatus("Load error: " + e.getMessage());
                    loadDemoData();
                });
            }
        }, "data-load-thread").start();
    }

    // Hardcoded sample data used when DB is offline
    private void loadDemoData() {
        allVehicles.setAll(
                new Vehicle(1,"ABC-001","Toyota","Corolla",2020,1,"Thabo Nkosi","Active"),
                new Vehicle(2,"LES-202","Ford","Ranger",2019,2,"Mpho Lesotho","Active"),
                new Vehicle(3,"MSU-303","Hyundai","Tucson",2022,3,"Lerato Molefe","Active"),
                new Vehicle(4,"STO-404","Nissan","NP200",2018,4,"T\u0161epang Mokoena","Expired"),
                new Vehicle(5,"JHB-505","VW","Polo",2021,5,"Palesa Dlamini","Active"),
                new Vehicle(6,"DUR-606","BMW","318i",2023,6,"Rethabile Sithole","Active"),
                new Vehicle(7,"CPT-707","Mercedes","C200",2017,7,"Neo Molapo","Stolen"),
                new Vehicle(8,"PTA-808","Kia","Sportage",2022,8,"Sello Tau","Active")
        );
        allCustomers.setAll(
                new Customer(1,"Thabo Nkosi","123 Kingsway, Maseru","22201234","thabo@example.com"),
                new Customer(2,"Mpho Lesotho","45 Main Road, Leribe","22205678","mpho@example.com"),
                new Customer(3,"Lerato Molefe","78 Pioneer Rd, Mafeteng","22209012","lerato@example.com"),
                new Customer(4,"T\u0161epang Mokoena","12 Ha Abia, Maseru","22203456","tsepang@example.com"),
                new Customer(5,"Palesa Dlamini","34 Moshoeshoe Rd","22207890","palesa@example.com")
        );
        allServices.setAll(
                new ServiceRecord(1,1,"ABC-001",LocalDate.of(2024,3,12),"Oil Change","Full synthetic 5W-30",450.00),
                new ServiceRecord(2,2,"LES-202",LocalDate.of(2024,4,5),"Brake Inspection","Rear pads replaced",1200.00),
                new ServiceRecord(3,3,"MSU-303",LocalDate.of(2024,4,18),"Tyre Rotation","All 4 tyres rotated",250.00),
                new ServiceRecord(4,1,"ABC-001",LocalDate.of(2024,5,1),"Air Filter","Replacement",180.00)
        );
        allReports.setAll(
                new PoliceReport(1,7,"CPT-707",LocalDate.of(2024,3,25),"Theft","Vehicle stolen from parking lot","Insp. Mohlomi","Open"),
                new PoliceReport(2,4,"STO-404",LocalDate.of(2024,2,14),"Accident","Minor collision on Kingsway","Sgt. Lefoka","Closed"),
                new PoliceReport(3,5,"JHB-505",LocalDate.of(2024,4,10),"Violation","Speeding fine M200","Cpl. Rammusi","Closed")
        );
        refreshDashboard();
        bindPagination();
        progressIndicator.setProgress(1.0);
    }


    // DASHBOARD — updates KPIs, fleet ProgressBar and recent vehicles table

    private void refreshDashboard() {
        kpiVehicles.setText(String.valueOf(allVehicles.size()));
        kpiCustomers.setText(String.valueOf(allCustomers.size()));
        kpiServices.setText(String.valueOf(allServices.size()));
        kpiReports.setText(String.valueOf(allReports.size()));

        // Fleet active percentage for ProgressBar
        long activeCount = allVehicles.stream()
                .filter(v -> "Active".equalsIgnoreCase(v.getStatus())).count();
        double pct = allVehicles.isEmpty() ? 0 : (double) activeCount / allVehicles.size();
        progressBarFleet.setProgress(pct); // 0.0=empty, 1.0=full
        lblFleetPct.setText(String.format("%.0f%% of fleet active (%d / %d)",
                pct * 100, activeCount, allVehicles.size()));

        // Show last 5 vehicles added, newest first
        ObservableList<Vehicle> recent = FXCollections.observableArrayList(
                allVehicles.size() > 5
                        ? allVehicles.subList(allVehicles.size() - 5, allVehicles.size())
                        : allVehicles);
        FXCollections.reverse(recent);
        tblDashRecent.setItems(recent);
    }


    // PAGINATION — slices data list into pages of PAGE_SIZE rows
    private void bindPagination() {
        // Vehicles
        int vPages = Math.max(1, (int) Math.ceil((double) allVehicles.size() / PAGE_SIZE));
        vehiclePagination.setPageCount(vPages);
        vehiclePagination.currentPageIndexProperty().addListener(
                (ob, o, n) -> refreshVehiclesPage(n.intValue()));
        refreshVehiclesPage(0);

        // Customers
        int cPages = Math.max(1, (int) Math.ceil((double) allCustomers.size() / PAGE_SIZE));
        customerPagination.setPageCount(cPages);
        customerPagination.currentPageIndexProperty().addListener(
                (ob, o, n) -> refreshCustomersPage(n.intValue()));
        refreshCustomersPage(0);

        // Police
        int pPages = Math.max(1, (int) Math.ceil((double) allReports.size() / PAGE_SIZE));
        policePagination.setPageCount(pPages);
        policePagination.currentPageIndexProperty().addListener(
                (ob, o, n) -> refreshPolicePage(n.intValue()));
        refreshPolicePage(0);

        tblServices.setItems(allServices); // Workshop has no pagination
    }

    private void refreshVehiclesPage(int page) {
        int from = page * PAGE_SIZE, to = Math.min(from + PAGE_SIZE, allVehicles.size());
        tblVehicles.setItems(FXCollections.observableArrayList(
                from < to ? allVehicles.subList(from, to) : Collections.emptyList()));
    }

    private void refreshCustomersPage(int page) {
        int from = page * PAGE_SIZE, to = Math.min(from + PAGE_SIZE, allCustomers.size());
        tblCustomers.setItems(FXCollections.observableArrayList(
                from < to ? allCustomers.subList(from, to) : Collections.emptyList()));
    }

    private void refreshPolicePage(int page) {
        int from = page * PAGE_SIZE, to = Math.min(from + PAGE_SIZE, allReports.size());
        tblReports.setItems(FXCollections.observableArrayList(
                from < to ? allReports.subList(from, to) : Collections.emptyList()));
    }

    // NAVIGATION

    @FXML private void onShowDashboard() { showPanel(pnlDashboard, btnDashboard); }
    @FXML private void onShowVehicles()  { showPanel(pnlVehicles,  btnVehicles);  }
    @FXML private void onShowCustomers() { showPanel(pnlCustomers, btnCustomers); }
    @FXML private void onShowWorkshop()  { showPanel(pnlWorkshop,  btnWorkshop);  }
    @FXML private void onShowPolice()    { showPanel(pnlPolice,    btnPolice);    }

    private void showPanel(VBox panel, Button activeBtn) {
        // Hide all panels then show the selected one
        pnlDashboard.setVisible(false);
        pnlVehicles.setVisible(false);
        pnlCustomers.setVisible(false);
        pnlWorkshop.setVisible(false);
        pnlPolice.setVisible(false);
        panel.setVisible(true);

        // Remove active style from all nav buttons then set it on the clicked one
        for (Button b : new Button[]{btnDashboard, btnVehicles, btnCustomers, btnWorkshop, btnPolice})
            b.getStyleClass().remove("nav-btn-active");
        if (activeBtn != null) activeBtn.getStyleClass().add("nav-btn-active");
    }


    // VEHICLE MODULE ACTIONS


    // Filters table by registration/make/model; falls back to local filter if DB offline
    @FXML
    private void onVehicleSearch() {
        String q = txtVehicleSearch.getText().trim();
        if (q.isEmpty()) { refreshVehiclesPage(0); return; }
        try {
            List<Vehicle> results = vehicleDAO.search(q);
            tblVehicles.setItems(FXCollections.observableArrayList(results));
            setStatus("Found " + results.size() + " vehicle(s) matching \"" + q + "\".");
        } catch (SQLException e) {
            // DB offline — filter in-memory list instead
            ObservableList<Vehicle> filtered = allVehicles.filtered(v ->
                    v.getRegistrationNumber().toLowerCase().contains(q.toLowerCase()) ||
                            v.getMake().toLowerCase().contains(q.toLowerCase()) ||
                            v.getModel().toLowerCase().contains(q.toLowerCase()));
            tblVehicles.setItems(filtered);
            setStatus("Offline search \u2014 " + filtered.size() + " result(s).");
        }
    }

    @FXML private void onVehicleRefresh() { txtVehicleSearch.clear(); loadAllData(); }

    // Opens Add Vehicle form; inserts to DB or adds locally in demo mode
    @FXML
    private void onVehicleAdd() {
        buildVehicleDialog(null, v -> {
            try { vehicleDAO.insert(v); setStatus("Vehicle " + v.getRegistrationNumber() + " added."); loadAllData(); }
            catch (SQLException e) { allVehicles.add(v); refreshDashboard(); bindPagination(); setStatus("Demo \u2014 vehicle added locally."); }
        });
    }

    // Confirms then deletes selected vehicle from DB and removes from list
    @FXML
    private void onVehicleDelete() {
        Vehicle sel = tblVehicles.getSelectionModel().getSelectedItem();
        if (sel == null) { alert("No Selection", "Please select a vehicle to delete."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete " + sel.getRegistrationNumber() + "?", ButtonType.YES, ButtonType.NO);
        styleDialog(confirm);
        confirm.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                try { vehicleDAO.delete(sel.getId()); } catch (SQLException e) { /* demo */ }
                allVehicles.remove(sel); refreshDashboard(); bindPagination();
                setStatus("Deleted " + sel.getRegistrationNumber() + ".");
            }
        });
    }


    // CUSTOMER MODULE ACTIONS


    // Filters by name, email, or phone using in-memory observable list
    @FXML
    private void onCustomerSearch() {
        String q = txtCustomerSearch.getText().trim().toLowerCase();
        if (q.isEmpty()) { refreshCustomersPage(0); return; }
        tblCustomers.setItems(allCustomers.filtered(c ->
                c.getName().toLowerCase().contains(q) ||
                        c.getEmail().toLowerCase().contains(q) ||
                        c.getPhone().toLowerCase().contains(q)));
    }

    // Opens Add Customer form (all 4 fields); inserts to DB or adds locally
    @FXML
    private void onCustomerAdd() {
        buildCustomerDialog(null, c -> {
            try { customerDAO.insert(c); loadAllData(); }
            catch (SQLException e) { allCustomers.add(c); refreshDashboard(); bindPagination(); }
            setStatus("Customer '" + c.getName() + "' added.");
        });
    }

    // Deletes selected customer from DB and removes from list
    @FXML
    private void onCustomerDelete() {
        Customer sel = tblCustomers.getSelectionModel().getSelectedItem();
        if (sel == null) { alert("No Selection", "Please select a customer."); return; }
        try { customerDAO.delete(sel.getId()); } catch (SQLException e) { /* demo */ }
        allCustomers.remove(sel); refreshDashboard(); bindPagination();
        setStatus("Deleted customer: " + sel.getName());
    }


    // WORKSHOP MODULE ACTIONS



    @FXML
    private void onServiceAdd() {
        if (allVehicles.isEmpty()) { alert("No Vehicles", "Add vehicles first."); return; }
        GridPane grid = formGrid();
        ComboBox<Vehicle> cbVehicle = new ComboBox<>(allVehicles);
        cbVehicle.getSelectionModel().selectFirst();
        cbVehicle.setMaxWidth(Double.MAX_VALUE);
        cbVehicle.setStyle("-fx-background-color:#ffffff; -fx-border-color:#cbd5e1; "
                + "-fx-border-radius:4; -fx-background-radius:4; -fx-font-size:13px;");
        TextField tfType = styled(new TextField(), "Oil Change");
        TextField tfDesc = styled(new TextField(), "Routine maintenance");
        TextField tfCost = styled(new TextField(), "0.00");
        grid.add(lbl("Vehicle:"),     0,0); grid.add(cbVehicle, 1,0);
        grid.add(lbl("Type:"),        0,1); grid.add(tfType,    1,1);
        grid.add(lbl("Description:"), 0,2); grid.add(tfDesc,    1,2);
        grid.add(lbl("Cost (M):"),    0,3); grid.add(tfCost,    1,3);
        showFormStage("Add Service Record", grid, x -> {
            Vehicle v = cbVehicle.getValue();
            if (v == null) { alert("Required", "Please select a vehicle."); return null; }
            try {
                return new ServiceRecord(0, v.getId(), v.getRegistrationNumber(),
                        LocalDate.now(), tfType.getText(), tfDesc.getText(),
                        Double.parseDouble(tfCost.getText()));
            } catch (NumberFormatException e) { alert("Invalid Input", "Cost must be a number."); return null; }
        }, sr -> {
            try { serviceRecordDAO.insert(sr); loadAllData(); }
            catch (SQLException e) { allServices.add(sr); tblServices.setItems(allServices); refreshDashboard(); }
            setStatus("Service record added for " + sr.getRegistrationNumber());
        });
    }

    @FXML private void onServiceRefresh() { loadAllData(); }

    // Filters service records by registration, type or description
    @FXML
    private void onServiceSearch() {
        String q = txtServiceSearch.getText().trim().toLowerCase();
        if (q.isEmpty()) { tblServices.setItems(allServices); return; }
        ObservableList<ServiceRecord> filtered = allServices.filtered(sr ->
                sr.getRegistrationNumber().toLowerCase().contains(q) ||
                        sr.getServiceType().toLowerCase().contains(q) ||
                        sr.getDescription().toLowerCase().contains(q));
        tblServices.setItems(filtered);
        setStatus("Workshop search: " + filtered.size() + " record(s) found.");
    }


    // POLICE MODULE ACTIONS

    @FXML
    private void onReportAdd() {
        if (allVehicles.isEmpty()) { alert("No Vehicles", "Add vehicles first."); return; }
        GridPane grid = formGrid();
        ComboBox<Vehicle> cbVehicle = new ComboBox<>(allVehicles);
        cbVehicle.getSelectionModel().selectFirst();
        cbVehicle.setMaxWidth(Double.MAX_VALUE);
        cbVehicle.setStyle("-fx-background-color:#ffffff; -fx-border-color:#cbd5e1; "
                + "-fx-border-radius:4; -fx-background-radius:4; -fx-font-size:13px;");
        TextField tfType    = styled(new TextField(), "Theft");
        TextField tfDesc    = styled(new TextField(), "Report filed");
        TextField tfOfficer = styled(new TextField(), "Officer on Duty");
        ComboBox<String> cbStatus = new ComboBox<>();
        cbStatus.getItems().addAll("Open", "Under Investigation", "Closed", "Resolved");
        cbStatus.setValue("Open");
        cbStatus.setMaxWidth(Double.MAX_VALUE);
        cbStatus.setStyle("-fx-background-color:#ffffff; -fx-border-color:#cbd5e1; "
                + "-fx-border-radius:4; -fx-background-radius:4; -fx-font-size:13px;");
        grid.add(lbl("Vehicle:"),     0,0); grid.add(cbVehicle, 1,0);
        grid.add(lbl("Type:"),        0,1); grid.add(tfType,    1,1);
        grid.add(lbl("Description:"), 0,2); grid.add(tfDesc,    1,2);
        grid.add(lbl("Officer:"),     0,3); grid.add(tfOfficer, 1,3);
        grid.add(lbl("Status:"),      0,4); grid.add(cbStatus,  1,4);
        showFormStage("File Police Report", grid, x -> {
            Vehicle v = cbVehicle.getValue();
            if (v == null) { alert("Required", "Please select a vehicle."); return null; }
            // Polymorphism — Officer IS-A Person; getSummary() overridden from Person
            Officer officer = new Officer(0, tfOfficer.getText(), "22200000",
                    "police@vis.ls", "BADGE-001", "Central");
            System.out.println(officer.getSummary()); // polymorphic call
            return new PoliceReport(0, v.getId(), v.getRegistrationNumber(),
                    LocalDate.now(), tfType.getText(), tfDesc.getText(),
                    officer.getName(), cbStatus.getValue());
        }, r -> {
            try { policeReportDAO.insert(r); loadAllData(); }
            catch (SQLException e) { allReports.add(r); refreshPolicePage(0); refreshDashboard(); }
            setStatus("Report filed for " + r.getRegistrationNumber());
        });
    }

    @FXML private void onReportRefresh() { loadAllData(); }

    // Filters reports by registration, type, officer, status or description
    @FXML
    private void onReportSearch() {
        String q = txtReportSearch.getText().trim().toLowerCase();
        if (q.isEmpty()) { refreshPolicePage(0); return; }
        ObservableList<PoliceReport> filtered = allReports.filtered(r ->
                r.getRegistrationNumber().toLowerCase().contains(q) ||
                        r.getReportType().toLowerCase().contains(q) ||
                        r.getOfficerName().toLowerCase().contains(q) ||
                        r.getStatus().toLowerCase().contains(q) ||
                        r.getDescription().toLowerCase().contains(q));
        tblReports.setItems(filtered);
        setStatus("Police search: " + filtered.size() + " report(s) found.");
    }


    // MENU

    @FXML private void onRefresh()     { loadAllData(); setStatus("Data refreshed."); }
    @FXML private void onExport()      { alert("Export", "CSV export \u2014 connect DB to enable."); }
    @FXML private void onExit()        { Platform.exit(); }
    @FXML private void onQuickSearch() { onShowVehicles(); txtVehicleSearch.requestFocus(); }

    // Clears session and returns to LoginView
    @FXML
    private void onLogout() {
        Session.getInstance().logout();
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/com/vis/view/LoginView.fxml"));
            javafx.scene.Scene scene = new javafx.scene.Scene(loader.load(), 480, 620);
            scene.getStylesheets().add(
                    getClass().getResource("/com/vis/view/styles.css").toExternalForm());
            Stage stage = (Stage) btnSearch.getScene().getWindow();
            stage.setTitle("Vehicle Identification System \u2014 Login");
            stage.setResizable(false);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            setStatus("Logout error: " + e.getMessage());
        }
    }

    @FXML private void onAbout() {
        alert("About",
                "Vehicle Identification System\n" +
                        "OOP2 Assignment 2026\n\n" +
                        "Technologies: JavaFX \u00b7 PostgreSQL \u00b7 JDBC \u00b7 MVC\n" +
                        "Pattern: Model \u2013 View \u2013 Controller\n" +
                        "OOP Concepts: Inheritance, Polymorphism, Encapsulation");
    }



    // Updates the status bar message at the bottom of the window
    private void setStatus(String msg) { if (lblStatus != null) lblStatus.setText(msg); }

    // Shows a styled information alert dialog
    private void alert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(null);
        styleDialog(a);
        a.showAndWait();
    }

    // Applies CSS stylesheet to any dialog; makes it resizable
    private void styleDialog(Dialog<?> dlg) {
        try {
            dlg.getDialogPane().getStylesheets().add(
                    getClass().getResource("/com/vis/view/styles.css").toExternalForm());
        } catch (Exception ignored) {}
        dlg.getDialogPane().getScene().getWindow().setOnShown(e -> {
            try { ((Stage) dlg.getDialogPane().getScene().getWindow()).setResizable(true); }
            catch (Exception ignored) {}
        });
    }

    /**
     Generic resizable modal Stage used by all Add/Edit forms.
     Polymorphism: <T> means it works for Vehicle, Customer, ServiceRecord,
     */
    private <T> void showFormStage(String title, javafx.scene.Node content,
                                   javafx.util.Callback<Void, T> onSave,
                                   java.util.function.Consumer<T> onResult) {
        Stage stage = new Stage();
        stage.setTitle(title);
        stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        stage.setResizable(true);
        stage.setMinWidth(480);
        stage.setMinHeight(340);

        Button btnSave   = new Button("\ud83d\udcbe  Save");
        Button btnCancel = new Button("\u2716  Cancel");
        btnSave.setStyle("-fx-background-color:#2563eb; -fx-text-fill:white; "
                + "-fx-font-size:13px; -fx-padding:8 24; -fx-background-radius:6; "
                + "-fx-font-weight:bold; -fx-cursor:hand;");
        btnCancel.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#1e293b; "
                + "-fx-font-size:13px; -fx-padding:8 24; -fx-background-radius:6; "
                + "-fx-font-weight:bold; -fx-cursor:hand;");

        HBox buttons = new HBox(12, btnSave, btnCancel);
        buttons.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        buttons.setStyle("-fx-padding:16 20 16 20; -fx-border-color:#e2e8f0; "
                + "-fx-border-width:1 0 0 0; -fx-background-color:#f8fafc;");

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color:#ffffff; -fx-border-width:0;");

        VBox root = new VBox(scroll, buttons);
        VBox.setVgrow(scroll, javafx.scene.layout.Priority.ALWAYS);
        root.setStyle("-fx-background-color:#ffffff;");

        Scene scene = new Scene(root, 520, 440);
        try {
            scene.getStylesheets().add(
                    getClass().getResource("/com/vis/view/styles.css").toExternalForm());
        } catch (Exception ignored) {}
        stage.setScene(scene);

        // Close and pass result to callback only if Save returns a non-null value
        btnSave.setOnAction(e -> {
            T result = onSave.call(null);
            if (result != null) { stage.close(); onResult.accept(result); }
        });
        btnCancel.setOnAction(e -> stage.close());
        stage.showAndWait();
    }

    // Returns a configured GridPane used as the layout for all form dialogs
    private GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(16); grid.setVgap(14);
        grid.setPadding(new Insets(24));
        grid.setStyle("-fx-background-color:#ffffff;");
        ColumnConstraints c0 = new ColumnConstraints(140);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c0, c1);
        return grid;
    }

    // Applies light-theme styling to a TextField and sets its initial value
    private TextField styled(TextField tf, String val) {
        tf.setText(val);
        tf.setStyle("-fx-background-color:#ffffff; -fx-text-fill:#1e293b; "
                + "-fx-border-color:#cbd5e1; -fx-border-radius:4; -fx-background-radius:4; "
                + "-fx-padding:6 10; -fx-min-width:200;");
        return tf;
    }

    // Returns a bold label used as a form field heading
    private Label lbl(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill:#475569; -fx-font-weight:bold;");
        return l;
    }
}