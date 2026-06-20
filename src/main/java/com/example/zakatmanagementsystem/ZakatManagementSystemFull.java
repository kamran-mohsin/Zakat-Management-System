package com.example.zakatmanagementsystem;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.*;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Stop;
import javafx.scene.paint.Color;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Pair;
import java.io.*;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class ZakatManagementSystemFull extends Application {

    // Models
    public static class Donor {
        private int id;
        private String name, phone, cnic;
        private double earnings, zakatAmount;
        private LocalDate date;

        public Donor(int id, String name, String phone, String cnic,
                     double earnings, LocalDate date) {
            this.id = id;
            this.name = name;
            this.phone = phone;
            this.cnic = cnic;
            this.earnings = earnings;
            this.date = date;
            this.zakatAmount = earnings >= 125000 ?
                    Math.round(earnings * 0.025 * 100.0) / 100.0 : 0.0;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getPhone() {
            return phone;
        }

        public String getCnic() {
            return cnic;
        }

        public double getEarnings() {
            return earnings;
        }

        public double getZakatAmount() {
            return zakatAmount;
        }

        public LocalDate getDate() {
            return date;
        }

        @Override
        public String toString() {
            return id + "|" + name + "|" + phone + "|" + cnic + "|" +
                    earnings + "|" + date;
        }

        public static Donor fromString(String line) {
            String[] p = line.split("\\|");
            return new Donor(
                    Integer.parseInt(p[0]),
                    p[1],
                    p[2],
                    p[3],
                    Double.parseDouble(p[4]),
                    LocalDate.parse(p[5])
            );
        }
    }

    public static class Recipient {
        private int id;
        private String name, phone, cnic, address, reason;
        private double amountReceived;
        private LocalDate date;
        private String verificationDocPath = "";
        private boolean verified = false;

        public Recipient(int id, String name, String phone, String cnic,
                         String address, String reason, double amount,
                         LocalDate date) {
            this.id = id;
            this.name = name;
            this.phone = phone;
            this.cnic = cnic;
            this.address = address;
            this.reason = reason;
            this.amountReceived = amount;
            this.date = date;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getPhone() {
            return phone;
        }

        public String getCnic() {
            return cnic;
        }

        public String getAddress() {
            return address;
        }

        public String getReason() {
            return reason;
        }

        public double getAmountReceived() {
            return amountReceived;
        }

        public LocalDate getDate() {
            return date;
        }

        public String getVerificationDocPath() {
            return verificationDocPath;
        }

        public void setVerificationDocPath(String p) {
            verificationDocPath = p;
        }

        public boolean isVerified() {
            return verified;
        }

        public void setVerified(boolean v) {
            verified = v;
        }

        @Override
        public String toString() {
            return id + "|" + name + "|" + phone + "|" + cnic + "|" +
                    address + "|" + reason + "|" + amountReceived + "|" +
                    date + "|" + verificationDocPath + "|" +
                    (verified ? "1" : "0");
        }

        public static Recipient fromString(String line) {
            String[] p = line.split("\\|", -1);
            Recipient r = new Recipient(
                    Integer.parseInt(p[0]),
                    p[1],
                    p[2],
                    p[3],
                    p[4],
                    p[5],
                    Double.parseDouble(p[6]),
                    LocalDate.parse(p[7])
            );
            if (p.length >= 10) {
                r.setVerificationDocPath(p[8]);
                r.setVerified("1".equals(p[9]));
            }
            return r;
        }
    }

    // Data storage
    private ObservableList<Donor> donors = FXCollections.observableArrayList();
    private ObservableList<Recipient> recipients =
            FXCollections.observableArrayList();
    private int nextDonorId = 1, nextRecipientId = 1;
    private final String DONOR_FILE = "donors.txt";
    private final String RECIPIENT_FILE = "recipients.txt";
    private final String USER_FILE = "users.txt";

    // UI state
    private Stage primaryStage;
    private BorderPane mainRoot;
    private VBox sidebar;
    private Label lblTotalCollected = new Label();
    private Label lblTotalDistributed = new Label();
    private Label lblBalance = new Label();
    private String currentTheme = "NEON";

    // login state
    private String currentUser = null;
    private String currentRole = "admin";

    // date format
    private final DateTimeFormatter DF = DateTimeFormatter.ISO_LOCAL_DATE;

    // Navigation stack
    private final Deque<Node> navStack = new ArrayDeque<>();

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        loadUsers();
        loadData();
        Scene loginScene = buildLoginScene();
        primaryStage.setScene(loginScene);
        primaryStage.setTitle("Zakat Management System");
        primaryStage.setWidth(800);
        primaryStage.setHeight(600);
        primaryStage.show();
    }

    private Scene buildLoginScene() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.CENTER);

        Background bg = new Background(
                new BackgroundFill(
                        new LinearGradient(
                                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                                new Stop(0, Color.web("#128529")),
                                new Stop(0.5, Color.web("#212127")),
                                new Stop(1, Color.web("#813412"))
                        ),
                        CornerRadii.EMPTY,
                        Insets.EMPTY
                )
        );
        root.setBackground(bg);

        Node logoNode;
        try {
            InputStream is = getClass().getResourceAsStream(
                    "/logo/insta_white.png"
            );
            if (is != null) {
                ImageView logo = new ImageView(new Image(is));
                logo.setFitWidth(140);
                logo.setPreserveRatio(true);
                logoNode = logo;
            } else {
                throw new Exception("no logo");
            }
        } catch (Exception ex) {
            Label txt = new Label("Zakat Management System");
            txt.setTextFill(Color.WHITE);
            txt.setStyle(
                    "-fx-font-size:36px; -fx-font-weight:bold;"
            );
            logoNode = txt;
        }

        VBox card = new VBox(12);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(24));
        card.setMaxWidth(380);
        card.setPrefWidth(380);
        card.setStyle(
                "-fx-background-color: white; -fx-background-radius: 12;-fx-padding: 30"
        );
        card.setEffect(
                new javafx.scene.effect.DropShadow(12, Color.rgb(0, 0, 0, 0.25))
        );

        TextField email = new TextField();
        email.setPromptText("Email");
        email.setPrefWidth(280);

        PasswordField pass = new PasswordField();
        pass.setPromptText("Password");
        pass.setPrefWidth(280);

        Button loginBtn = new Button("Log in");
        loginBtn.setStyle(
                "-fx-background-color: #405de6; -fx-text-fill: white; " +
                        "-fx-font-size:16px;"
        );
        loginBtn.setPrefWidth(180);

        Label or = new Label("OR");
        or.setStyle("-fx-text-fill: #777;");

        Button fb = new Button("Forgot Password");
        fb.setPrefWidth(180);
        fb.setOnAction(e -> {
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Forgot Password");
            dialog.setHeaderText("Reset Password");
            dialog.setContentText("Enter your username:");
            Optional<String> usernameInput = dialog.showAndWait();

            usernameInput.ifPresent(username -> {
                boolean found = false;
                List<String> users = new ArrayList<>();
                File uf = new File(USER_FILE);
                if (uf.exists()) {
                    try (BufferedReader br = new BufferedReader(
                            new FileReader(uf))) {
                        users = br.lines().collect(Collectors.toList());
                    } catch (IOException ex) {
                        showAlert("Error", "Cannot read users file.");
                    }
                }

                List<String> updatedUsers = new ArrayList<>();
                for (String u : users) {
                    String[] parts = u.split("\\|");
                    if (parts[0].equals(username)) {
                        found = true;
                        TextInputDialog pwdDialog = new TextInputDialog();
                        pwdDialog.setTitle("Set New Password");
                        pwdDialog.setHeaderText("Reset Password for " + username);
                        pwdDialog.setContentText("Enter new password:");
                        Optional<String> newPwd = pwdDialog.showAndWait();

                        if (newPwd.isPresent()) {
                            updatedUsers.add(
                                    parts[0] + "|" + newPwd.get() + "|" + parts[2]
                            );
                            showInfo("Password reset successful.");
                        } else {
                            updatedUsers.add(u);
                        }
                    } else {
                        updatedUsers.add(u);
                    }
                }

                if (!found) {
                    showAlert("Not found", "Username not registered.");
                } else {
                    try (PrintWriter pw = new PrintWriter(
                            new FileWriter(USER_FILE))) {
                        updatedUsers.forEach(pw::println);
                    } catch (IOException ex) {
                        showAlert("Error", "Failed to save new password.");
                    }
                }
            });
        });

        loginBtn.setOnAction(e -> {
            String u = email.getText().trim();
            String p = pass.getText();
            if (authenticate(u, p)) {
                currentUser = u;
                currentRole = getRoleForUser(u);
                buildMainUI();
            } else {
                showAlert("Login Failed", "Invalid credentials. Default admin:");
            }
        });

        card.getChildren().addAll(email, pass, loginBtn, or, fb);
        root.getChildren().addAll(logoNode, card);
        return new Scene(root);
    }

    private void buildMainUI() {
        mainRoot = new BorderPane();
        mainRoot.setPrefSize(1200, 800);

        sidebar = buildSidebar();
        mainRoot.setLeft(sidebar);
        mainRoot.setCenter(buildDashboard());

        HBox topBar = new HBox(20);
        topBar.setPadding(new Insets(12));
        topBar.setStyle(
                "-fx-background-color: linear-gradient(to right, #111, #222);"
        );

        Label userLabel = new Label(
                "User: " + currentUser + " (" + currentRole + ")"
        );
        userLabel.setTextFill(Color.web("#e6e6e6"));

        ChoiceBox<String> themeChoice = new ChoiceBox<>(
                FXCollections.observableArrayList("NEON", "SOFT", "LIGHT")
        );
        themeChoice.setValue(currentTheme);
        themeChoice.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldV, newV) -> {
                    currentTheme = newV;
                    applyTheme(newV);
                }
        );

        Button logout = new Button("Logout");
        logout.setOnAction(e -> {
            currentUser = null;
            currentRole = "viewer";
            navStack.clear();
            primaryStage.setScene(buildLoginScene());
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        topBar.getChildren().addAll(
                userLabel, spacer, new Label("Theme:"), themeChoice, logout
        );
        mainRoot.setTop(topBar);

        applyTheme(currentTheme);

        Scene scene = new Scene(mainRoot);
        primaryStage.setScene(scene);
    }

    private VBox buildSidebar() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(12));
        box.setStyle(
                "-fx-background-color: #0f1720; -fx-pref-width: 240;"
        );

        Button btnDashboard = sidebarButton(
                "Dashboard", () -> navigateTo(buildDashboard())
        );
        Button btnDonors = sidebarButton(
                "Donors", () -> navigateTo(buildDonorsPane())
        );
        Button btnRecipients = sidebarButton(
                "Recipients", () -> navigateTo(buildRecipientsPane())
        );
        Button btnReports = sidebarButton(
                "Reports", () -> navigateTo(buildReportsPane())
        );
        Button btnSettings = sidebarButton(
                "Settings", () -> navigateTo(buildSettingsPane())
        );
        Button btnBackup = sidebarButton(
                "Backup/Restore", this::showBackupRestoreDialog
        );

        box.getChildren().addAll(
                new Label(" "), btnDashboard, btnDonors, btnRecipients,
                btnReports, btnBackup, btnSettings
        );
        return box;
    }

    private void navigateTo(Node node) {
        Node current = mainRoot.getCenter();
        if (current != null) navStack.push(current);

        StackPane wrapper = new StackPane(node);
        wrapper.setPadding(new Insets(8));
        Node wrapped = addBackButtonIfNeeded(wrapper);
        mainRoot.setCenter(wrapped);
    }

    private Node addBackButtonIfNeeded(Node content) {
        BorderPane pane = new BorderPane();
        pane.setCenter(content);

        if (!navStack.isEmpty()) {
            Button back = roundedBackButton();
            HBox topLeft = new HBox(back);
            topLeft.setPadding(new Insets(8));
            pane.setTop(topLeft);
        }
        return pane;
    }

    private Button roundedBackButton() {
        Button backBtn = new Button("◀");
        backBtn.setStyle(
                "-fx-background-color: white; -fx-background-radius: 50; " +
                        "-fx-font-size: 16; -fx-padding: 6 10; -fx-border-radius:50; " +
                        "-fx-border-color: #ddd; -fx-border-width:1;"
        );
        backBtn.setOnAction(e -> {
            if (!navStack.isEmpty()) {
                Node prev = navStack.pop();
                mainRoot.setCenter(prev);
            }
        });
        backBtn.setOnMouseEntered(e -> backBtn.setStyle(
                "-fx-background-color: #f0f0f0; -fx-background-radius: 50; " +
                        "-fx-font-size: 16; -fx-padding: 6 10; -fx-border-radius:50; " +
                        "-fx-border-color: #ccc; -fx-border-width:1;"
        ));
        backBtn.setOnMouseExited(e -> backBtn.setStyle(
                "-fx-background-color: white; -fx-background-radius: 50; " +
                        "-fx-font-size: 16; -fx-padding: 6 10; -fx-border-radius:50; " +
                        "-fx-border-color: #ddd; -fx-border-width:1;"
        ));
        return backBtn;
    }

    private Button sidebarButton(String title, Runnable action) {
        Button b = new Button(title);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle(
                "-fx-background-color: transparent; -fx-text-fill: white; " +
                        "-fx-font-weight: bold; -fx-padding: 12 10;"
        );
        b.setOnAction(e -> action.run());
        return b;
    }

    private Node buildDashboard() {
        VBox root = new VBox(18);
        root.setPadding(new Insets(18));
        root.setStyle(
                "-fx-background-color: linear-gradient(to bottom right, " +
                        "#121212, #1a1a1a);"
        );

        double collected = getTotalCollected();
        double distributed = getTotalDistributed();
        double balance = collected - distributed;

        HBox cards = new HBox(12);
        cards.setPadding(new Insets(10));
        cards.setAlignment(Pos.CENTER_LEFT);

        VBox card1 = summaryCard(
                "Total Collected",
                String.format("Rs %,.2f", collected),
                Color.web("#00ff9d")
        );
        VBox card2 = summaryCard(
                "Total Distributed",
                String.format("Rs %,.2f", distributed),
                Color.web("#ff6b6b")
        );
        VBox card3 = summaryCard(
                "Remaining Balance",
                String.format("Rs %,.2f", balance),
                Color.web("#4ecdc4")
        );

        cards.getChildren().addAll(card1, card2, card3);

        PieChart pie = new PieChart();
        pie.setTitle("Collected vs Distributed");
        pie.getData().add(
                new PieChart.Data("Collected", collected <= 0 ? 0.01 : collected)
        );
        pie.getData().add(
                new PieChart.Data("Distributed", distributed <= 0 ? 0.01 : distributed)
        );

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        BarChart<String, Number> bar = new BarChart<>(xAxis, yAxis);
        bar.setTitle("Monthly Collected (last 6 months)");
        xAxis.setLabel("Month");
        yAxis.setLabel("Amount (PKR)");

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Collected");

        Map<String, Double> monthly = monthlyCollectedMap(6);
        monthly.forEach(
                (m, val) -> series.getData().add(new XYChart.Data<>(m, val))
        );
        bar.getData().add(series);
        bar.setLegendVisible(false);

        HBox charts = new HBox(12, pie, bar);
        charts.setPrefHeight(420);

        HBox actions = new HBox(12);
        Button btnAddDonor = new Button("Add Donor");
        btnAddDonor.setOnAction(e -> navigateTo(buildDonorsPane()));

        Button btnExport = new Button("Export Report (CSV)");
        btnExport.setOnAction(e -> exportToCSV());

        Button btnPrint = new Button("Print Summary");
        btnPrint.setOnAction(e -> printNode(root));

        actions.getChildren().addAll(btnAddDonor, btnExport, btnPrint);

        root.getChildren().addAll(cards, actions, charts);
        return root;
    }

    private VBox summaryCard(String title, String value, Color color) {
        VBox v = new VBox(6);
        v.setPadding(new Insets(12));
        v.setStyle(
                "-fx-background-color: #1b1b1b; -fx-background-radius: 8; " +
                        "-fx-min-width: 300;"
        );

        Label t = new Label(title);
        t.setTextFill(Color.web("#cfcfcf"));

        Label val = new Label(value);
        val.setTextFill(color);
        val.setStyle("-fx-font-size:20px; -fx-font-weight:bold;");

        v.getChildren().addAll(t, val);
        return v;
    }

    private Map<String, Double> monthlyCollectedMap(int months) {
        Map<String, Double> m = new LinkedHashMap<>();
        LocalDate now = LocalDate.now();

        for (int i = months - 1; i >= 0; --i) {
            LocalDate dt = now.minusMonths(i);
            String key = dt.getMonth().toString().substring(0, 3) + " " +
                    dt.getYear();
            final int year = dt.getYear(), month = dt.getMonthValue();
            double sum = donors.stream()
                    .filter(d -> d.getDate().getYear() == year &&
                            d.getDate().getMonthValue() == month)
                    .mapToDouble(Donor::getZakatAmount)
                    .sum();
            m.put(key, sum);
        }
        return m;
    }

    private Node buildDonorsPane() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));

        VBox top = new VBox(8);
        top.setPadding(new Insets(8));

        Label hdr = new Label("Zakat Donors");
        hdr.setStyle(
                "-fx-font-size: 20px; -fx-text-fill: #fff; -fx-font-weight: bold;"
        );

        HBox searchRow = new HBox(8);
        TextField searchField = new TextField();
        searchField.setPromptText("Search name or CNIC...");
        DatePicker from = new DatePicker();
        DatePicker to = new DatePicker();
        Button btnClear = new Button("Clear");

        searchRow.getChildren().addAll(
                searchField, new Label("From:"), from,
                new Label("To:"), to, btnClear
        );
        top.getChildren().addAll(hdr, searchRow);

        TableView<Donor> table = new TableView<>();
        FilteredList<Donor> filtered = new FilteredList<>(donors, p -> true);
        table.setItems(filtered);

        table.getColumns().addAll(
                tableCol("ID", "id", 40),
                tableCol("Name", "name", 120),
                tableCol("Phone", "phone", 100),
                tableCol("CNIC", "cnic", 110),
                tableCol("Earnings", "earnings", 90),
                tableCol("Zakat(2.5%)", "zakatAmount", 90),
                tableCol("Date", "date", 90)
        );

        TableColumn<Donor, Void> actions = new TableColumn<>("Actions");
        actions.setPrefWidth(260);
        actions.setCellFactory(tc -> new TableCell<>() {
            final Button btnEdit = new Button("Edit");
            final Button btnDelete = new Button("Delete");
            final Button btnPrint = new Button("Receipt");
            {
                btnEdit.setOnAction(e -> {
                    Donor d = getTableView().getItems().get(getIndex());
                    showEditDonorDialog(d, updated -> {
                        int idx = donors.indexOf(d);
                        if (idx >= 0) donors.set(idx, updated);
                        saveDonors();
                        refreshDashboardAndReports();
                    });
                });

                btnDelete.setOnAction(e -> {
                    Donor d = getTableView().getItems().get(getIndex());
                    if ("viewer".equals(currentRole)) {
                        showAlert(
                                "Permission",
                                "You do not have permission to delete."
                        );
                        return;
                    }
                    if (confirm("Delete donor " + d.getName() + "?")) {
                        donors.remove(d);
                        saveDonors();
                        refreshDashboardAndReports();
                    }
                });

                btnPrint.setOnAction(e -> {
                    Donor d = getTableView().getItems().get(getIndex());
                    Node receipt = renderDonorReceiptNode(d);
                    printNode(receipt);
                });
            }

            HBox box = new HBox(8, btnEdit, btnDelete, btnPrint);
            {
                box.setAlignment(Pos.CENTER);
                setGraphic(box);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });
        table.getColumns().add(actions);

        searchField.textProperty().addListener(
                (obs, oldV, newV) -> filtered.setPredicate(
                        d -> filterDonor(d, newV, from.getValue(), to.getValue())
                )
        );
        from.valueProperty().addListener(
                (obs, oldV, newV) -> filtered.setPredicate(
                        d -> filterDonor(d, searchField.getText(), newV, to.getValue())
                )
        );
        to.valueProperty().addListener(
                (obs, oldV, newV) -> filtered.setPredicate(
                        d -> filterDonor(d, searchField.getText(), from.getValue(), newV)
                )
        );
        btnClear.setOnAction(e -> {
            searchField.clear();
            from.setValue(null);
            to.setValue(null);
            filtered.setPredicate(p -> true);
        });

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.setPadding(new Insets(8));

        TextField name = new TextField();
        TextField phone = new TextField();
        TextField cnic = new TextField();
        TextField earnings = new TextField();
        DatePicker date = new DatePicker(LocalDate.now());

        Button btnAdd = new Button("Add Donor");
        btnAdd.setOnAction(e -> {
            try {
                String nm = name.getText().trim();
                double earn = Double.parseDouble(earnings.getText().trim());
                if (nm.isEmpty() || earn <= 0) {
                    showAlert(
                            "Invalid",
                            "Please enter a valid name and earnings."
                    );
                    return;
                }
                Donor d = new Donor(
                        nextDonorId++, nm, phone.getText().trim(),
                        cnic.getText().trim(), earn, date.getValue()
                );
                donors.add(d);
                saveDonors();
                refreshDashboardAndReports();
                name.clear();
                phone.clear();
                cnic.clear();
                earnings.clear();
                showInfo("Donor added");
            } catch (Exception ex) {
                showAlert("Error", "Invalid earnings.");
            }
        });

        form.addRow(0, new Label("Name:"), name);
        form.addRow(1, new Label("Phone:"), phone);
        form.addRow(2, new Label("CNIC:"), cnic);
        form.addRow(3, new Label("Earnings:"), earnings);
        form.addRow(4, new Label("Date:"), date);
        form.add(btnAdd, 1, 5);

        root.setTop(top);
        root.setCenter(table);
        root.setRight(form);
        return root;
    }

    private boolean filterDonor(Donor d, String text,
                                LocalDate from, LocalDate to) {
        if (text != null && !text.trim().isEmpty()) {
            String t = text.toLowerCase();
            if (!(d.getName().toLowerCase().contains(t) ||
                    d.getCnic().contains(t))) {
                return false;
            }
        }
        if (from != null && d.getDate().isBefore(from)) return false;
        if (to != null && d.getDate().isAfter(to)) return false;
        return true;
    }

    private Node renderDonorReceiptNode(Donor d) {
        VBox v = new VBox(8);
        v.setPadding(new Insets(12));
        v.setStyle("-fx-background-color: white; -fx-padding: 20;");

        Label h = new Label("Zakat Receipt");
        h.setStyle("-fx-font-size:18px; -fx-font-weight:bold;");

        v.getChildren().addAll(
                h,
                new Label("Donor: " + d.getName()),
                new Label("Phone: " + d.getPhone()),
                new Label("CNIC: " + d.getCnic()),
                new Label("Earnings: Rs " +
                        String.format("%,.2f", d.getEarnings())),
                new Label("Zakat : Rs " +
                        String.format("%,.2f", d.getZakatAmount())),
                new Label("Date: " + d.getDate().format(DF))
        );
        return v;
    }

    private void showEditDonorDialog(Donor d, Consumer<Donor> onUpdated) {
        Dialog<Donor> dialog = new Dialog<>();
        dialog.setTitle("Edit Donor");

        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(8);

        TextField tName = new TextField(d.getName());
        TextField tPhone = new TextField(d.getPhone());
        TextField tCnic = new TextField(d.getCnic());
        TextField tEarnings = new TextField(String.valueOf(d.getEarnings()));
        DatePicker dp = new DatePicker(d.getDate());

        g.addRow(0, new Label("Name:"), tName);
        g.addRow(1, new Label("Phone:"), tPhone);
        g.addRow(2, new Label("CNIC:"), tCnic);
        g.addRow(3, new Label("Earnings:"), tEarnings);
        g.addRow(4, new Label("Date:"), dp);

        dialog.getDialogPane().setContent(g);
        dialog.getDialogPane().getButtonTypes().addAll(
                ButtonType.OK, ButtonType.CANCEL
        );
        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                try {
                    double earn = Double.parseDouble(tEarnings.getText());
                    Donor nd = new Donor(
                            d.getId(), tName.getText().trim(),
                            tPhone.getText().trim(), tCnic.getText().trim(),
                            earn, dp.getValue()
                    );
                    return nd;
                } catch (Exception ex) {
                    showAlert("Invalid", "Earnings must be numeric");
                    return null;
                }
            }
            return null;
        });

        Optional<Donor> res = dialog.showAndWait();
        res.ifPresent(updated -> onUpdated.accept(updated));
    }

    private Node buildRecipientsPane() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));

        VBox top = new VBox(8);
        top.setPadding(new Insets(8));

        Label hdr = new Label("Zakat Recipients");
        hdr.setStyle(
                "-fx-font-size: 20px; -fx-text-fill: #fff; -fx-font-weight: bold;"
        );

        HBox searchRow = new HBox(8);
        TextField searchField = new TextField();
        searchField.setPromptText("Search name or CNIC...");
        DatePicker from = new DatePicker();
        DatePicker to = new DatePicker();
        Button btnClear = new Button("Clear");

        searchRow.getChildren().addAll(
                searchField, new Label("From:"), from,
                new Label("To:"), to, btnClear
        );
        top.getChildren().addAll(hdr, searchRow);

        TableView<Recipient> table = new TableView<>();
        FilteredList<Recipient> filtered = new FilteredList<>(
                recipients, p -> true
        );
        table.setItems(filtered);

        table.getColumns().addAll(
                tableCol("ID", "id", 40),
                tableCol("Name", "name", 100),
                tableCol("Phone", "phone", 90),
                tableCol("CNIC", "cnic", 100),
                tableCol("Address", "address", 100),
                tableCol("Reason", "reason", 90),
                tableCol("Amount", "amountReceived", 80),
                tableCol("Date", "date", 80)
        );

        TableColumn<Recipient, Void> actionCol = new TableColumn<>("Actions");
        actionCol.setPrefWidth(300);
        actionCol.setCellFactory(tc -> new TableCell<>() {
            final Button btnEdit = new Button("Edit");
            final Button btnDelete = new Button("Delete");
            final Button btnVerify = new Button("Verify");
            final Button btnAttach = new Button("Attach Doc");
            {
                btnEdit.setOnAction(e -> {
                    Recipient r = getTableView().getItems().get(getIndex());
                    showEditRecipientDialog(r, updated -> {
                        int idx = recipients.indexOf(r);
                        if (idx >= 0) recipients.set(idx, updated);
                        saveRecipients();
                        refreshDashboardAndReports();
                    });
                });

                btnDelete.setOnAction(e -> {
                    Recipient r = getTableView().getItems().get(getIndex());
                    if ("viewer".equals(currentRole)) {
                        showAlert(
                                "Permission",
                                "You do not have permission to delete."
                        );
                        return;
                    }
                    if (confirm("Delete recipient " + r.getName() + "?")) {
                        recipients.remove(r);
                        saveRecipients();
                        refreshDashboardAndReports();
                    }
                });

                btnVerify.setOnAction(e -> {
                    Recipient r = getTableView().getItems().get(getIndex());
                    if (r.getVerificationDocPath().isEmpty()) {
                        showAlert(
                                "No doc",
                                "Attach verification document first."
                        );
                        return;
                    }
                    boolean was = r.isVerified();
                    r.setVerified(!was);
                    saveRecipients();
                    refreshDashboardAndReports();
                    showInfo(
                            "Recipient " +
                                    (r.isVerified() ? "verified" : "unverified")
                    );
                });

                btnAttach.setOnAction(e -> {
                    Recipient r = getTableView().getItems().get(getIndex());
                    FileChooser fc = new FileChooser();
                    fc.getExtensionFilters().addAll(
                            new FileChooser.ExtensionFilter(
                                    "Images", ".png", ".jpg", ".jpeg", ".pdf"
                            )
                    );
                    File f = fc.showOpenDialog(primaryStage);
                    if (f != null) {
                        r.setVerificationDocPath(f.getAbsolutePath());
                        saveRecipients();
                        refreshDashboardAndReports();
                        showInfo("Document attached");
                    }
                });
            }

            HBox box = new HBox(8, btnEdit, btnDelete, btnAttach, btnVerify);
            {
                box.setAlignment(Pos.CENTER);
                setGraphic(box);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });
        table.getColumns().add(actionCol);

        searchField.textProperty().addListener(
                (obs, oldV, newV) -> filtered.setPredicate(
                        r -> filterRecipient(r, newV, from.getValue(), to.getValue())
                )
        );
        from.valueProperty().addListener(
                (obs, oldV, newV) -> filtered.setPredicate(
                        r -> filterRecipient(
                                r, searchField.getText(), newV, to.getValue()
                        )
                )
        );
        to.valueProperty().addListener(
                (obs, oldV, newV) -> filtered.setPredicate(
                        r -> filterRecipient(
                                r, searchField.getText(), from.getValue(), newV
                        )
                )
        );
        btnClear.setOnAction(e -> {
            searchField.clear();
            from.setValue(null);
            to.setValue(null);
            filtered.setPredicate(p -> true);
        });

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.setPadding(new Insets(8));

        TextField name = new TextField();
        TextField phone = new TextField();
        TextField cnic = new TextField();
        TextField addr = new TextField();
        TextField reason = new TextField();
        TextField amount = new TextField();
        DatePicker date = new DatePicker(LocalDate.now());

        Button btnAdd = new Button("Distribute");
        btnAdd.setOnAction(e -> {
            try {
                String nm = name.getText().trim();
                double amt = Double.parseDouble(amount.getText().trim());
                if (nm.isEmpty() || amt <= 0) {
                    showAlert(
                            "Invalid",
                            "Please enter a valid name and amount."
                    );
                    return;
                }
                double balance = getTotalCollected() - getTotalDistributed();
                if (amt > balance) {
                    showAlert(
                            "Insufficient",
                            "Insufficient balance: Rs " +
                                    String.format("%,.2f", balance)
                    );
                    return;
                }
                Recipient r = new Recipient(
                        nextRecipientId++, nm, phone.getText().trim(),
                        cnic.getText().trim(), addr.getText().trim(),
                        reason.getText().trim(), amt, date.getValue()
                );
                recipients.add(r);
                saveRecipients();
                refreshDashboardAndReports();
                name.clear();
                phone.clear();
                cnic.clear();
                addr.clear();
                reason.clear();
                amount.clear();
                showInfo("Recipient added");
            } catch (Exception ex) {
                showAlert("Error", "Invalid amount.");
            }
        });

        form.addRow(0, new Label("Name:"), name);
        form.addRow(1, new Label("Phone:"), phone);
        form.addRow(2, new Label("CNIC:"), cnic);
        form.addRow(3, new Label("Address:"), addr);
        form.addRow(4, new Label("Reason:"), reason);
        form.addRow(5, new Label("Amount:"), amount);
        form.addRow(6, new Label("Date:"), date);
        form.add(btnAdd, 1, 7);

        root.setTop(top);
        root.setCenter(table);
        root.setRight(form);
        return root;
    }

    private boolean filterRecipient(Recipient r, String text,
                                    LocalDate from, LocalDate to) {
        if (text != null && !text.trim().isEmpty()) {
            String t = text.toLowerCase();
            if (!(r.getName().toLowerCase().contains(t) ||
                    r.getCnic().contains(t))) {
                return false;
            }
        }
        if (from != null && r.getDate().isBefore(from)) return false;
        if (to != null && r.getDate().isAfter(to)) return false;
        return true;
    }

    private void showEditRecipientDialog(Recipient r,
                                         Consumer<Recipient> onUpdated) {
        Dialog<Recipient> dialog = new Dialog<>();
        dialog.setTitle("Edit Recipient");

        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(8);

        TextField tName = new TextField(r.getName());
        TextField tPhone = new TextField(r.getPhone());
        TextField tCnic = new TextField(r.getCnic());
        TextField tAddr = new TextField(r.getAddress());
        TextField tReason = new TextField(r.getReason());
        TextField tAmount = new TextField(
                String.valueOf(r.getAmountReceived())
        );
        DatePicker dp = new DatePicker(r.getDate());

        g.addRow(0, new Label("Name:"), tName);
        g.addRow(1, new Label("Phone:"), tPhone);
        g.addRow(2, new Label("CNIC:"), tCnic);
        g.addRow(3, new Label("Address:"), tAddr);
        g.addRow(4, new Label("Reason:"), tReason);
        g.addRow(5, new Label("Amount:"), tAmount);
        g.addRow(6, new Label("Date:"), dp);

        dialog.getDialogPane().setContent(g);
        dialog.getDialogPane().getButtonTypes().addAll(
                ButtonType.OK, ButtonType.CANCEL
        );
        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                try {
                    double amt = Double.parseDouble(tAmount.getText());
                    Recipient nr = new Recipient(
                            r.getId(), tName.getText(), tPhone.getText(),
                            tCnic.getText(), tAddr.getText(),
                            tReason.getText(), amt, dp.getValue()
                    );
                    nr.setVerificationDocPath(r.getVerificationDocPath());
                    nr.setVerified(r.isVerified());
                    return nr;
                } catch (Exception ex) {
                    showAlert("Invalid", "Amount must be numeric");
                    return null;
                }
            }
            return null;
        });

        Optional<Recipient> res = dialog.showAndWait();
        res.ifPresent(updated -> onUpdated.accept(updated));
    }

    private Node buildReportsPane() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(12));

        Label hdr = new Label("Reports & Summary");
        hdr.setStyle("-fx-font-size:18px; -fx-font-weight:bold;");

        lblTotalCollected.setText(
                "Total Collected: Rs " +
                        String.format("%,.2f", getTotalCollected())
        );
        lblTotalDistributed.setText(
                "Total Distributed: Rs " +
                        String.format("%,.2f", getTotalDistributed())
        );
        lblBalance.setText(
                "Remaining Balance: Rs " +
                        String.format("%,.2f", getTotalCollected() - getTotalDistributed())
        );

        Button export = new Button("Export Combined Report (CSV)");
        export.setOnAction(e -> exportToCSV());

        PieChart pie = new PieChart(FXCollections.observableArrayList(
                new PieChart.Data("Collected", Math.max(0.01, getTotalCollected())),
                new PieChart.Data(
                        "Distributed", Math.max(0.01, getTotalDistributed())
                )
        ));
        pie.setLabelsVisible(true);

        root.getChildren().addAll(
                hdr, lblTotalCollected, lblTotalDistributed, lblBalance, pie, export
        );
        return root;
    }

    private Node buildSettingsPane() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(12));

        Label hdr = new Label("Settings");
        hdr.setStyle("-fx-font-size:18px; -fx-font-weight:bold;");

        VBox usersBox = new VBox(8);
        usersBox.getChildren().add(new Label("Manage Users"));

        ListView<String> listView = new ListView<>();
        listView.setPrefHeight(140);
        refreshUsersListView(listView);

        TextField userField = new TextField();
        userField.setPromptText("email");

        PasswordField passField = new PasswordField();
        passField.setPromptText("password");

        ChoiceBox<String> roleBox = new ChoiceBox<>(
                FXCollections.observableArrayList("admin", "viewer")
        );
        roleBox.setValue("viewer");

        Button btnAddUser = new Button("Add User");
        btnAddUser.setOnAction(e -> {
            if (!"admin".equals(currentRole)) {
                showAlert("Permission denied", "Only admin can add users");
                return;
            }
            if (userField.getText().trim().isEmpty() ||
                    passField.getText().trim().isEmpty()) {
                showAlert("Invalid", "Enter email & password");
                return;
            }
            addUser(
                    userField.getText().trim(),
                    passField.getText().trim(),
                    roleBox.getValue()
            );
            refreshUsersListView(listView);
            userField.clear();
            passField.clear();
        });

        Button btnDelUser = new Button("Delete Selected");
        btnDelUser.setOnAction(e -> {
            String sel = listView.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            if (!"admin".equals(currentRole)) {
                showAlert("Permission", "Only admin can delete users, other no one");
                return;
            }
            deleteUser(sel.split("\\|")[0]);
            refreshUsersListView(listView);
        });

        usersBox.getChildren().addAll(
                listView,
                new HBox(8, userField, passField, roleBox),
                new HBox(8, btnAddUser, btnDelUser)
        );

        Button neon = new Button("Neon Dark");
        neon.setOnAction(e -> {
            currentTheme = "NEON";
            applyTheme(currentTheme);
        });

        Button soft = new Button("Soft Blue");
        soft.setOnAction(e -> {
            currentTheme = "SOFT";
            applyTheme(currentTheme);
        });

        Button light = new Button("Light");
        light.setOnAction(e -> {
            currentTheme = "LIGHT";
            applyTheme(currentTheme);
        });

        root.getChildren().addAll(
                hdr, usersBox, new Separator(), new Label("Themes"),
                new HBox(10, neon, soft, light)
        );
        return root;
    }

    private void showBackupRestoreDialog() {
        Dialog<ButtonType> dlg = new Dialog<>();
        dlg.setTitle("Backup & Restore");

        VBox root = new VBox(10);
        root.setPadding(new Insets(10));

        Button export = new Button("Export All (single file)");
        Button importBtn = new Button("Import (restore) from file");

        export.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setInitialFileName("zakat_backup_" + LocalDate.now() + ".backup");
            File f = fc.showSaveDialog(primaryStage);
            if (f != null) {
                try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
                    pw.println("DONORS");
                    donors.forEach(d -> pw.println(d.toString()));
                    pw.println("RECIPIENTS");
                    recipients.forEach(r -> pw.println(r.toString()));
                    pw.println("USERS");
                    File uf = new File(USER_FILE);
                    if (uf.exists()) {
                        try (BufferedReader br = new BufferedReader(
                                new FileReader(uf))) {
                            String line;
                            while ((line = br.readLine()) != null) {
                                pw.println(line);
                            }
                        }
                    }
                    showInfo("Exported backup to: " + f.getAbsolutePath());
                } catch (Exception ex) {
                    showAlert("Export failed", ex.getMessage());
                }
            }
        });

        importBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            File f = fc.showOpenDialog(primaryStage);
            if (f == null) return;
            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                List<String> lines = br.lines().collect(Collectors.toList());
                List<String> donorLines = new ArrayList<>();
                List<String> recLines = new ArrayList<>();
                List<String> usersLines = new ArrayList<>();
                String section = "";
                for (String l : lines) {
                    if (l.equals("DONORS")) {
                        section = "D";
                        continue;
                    }
                    if (l.equals("RECIPIENTS")) {
                        section = "R";
                        continue;
                    }
                    if (l.equals("USERS")) {
                        section = "U";
                        continue;
                    }
                    if (section.equals("D")) donorLines.add(l);
                    if (section.equals("R")) recLines.add(l);
                    if (section.equals("U")) usersLines.add(l);
                }
                donors.clear();
                recipients.clear();
                donorLines.forEach(s -> {
                    if (!s.isBlank()) {
                        try {
                            donors.add(Donor.fromString(s));
                        } catch (Exception ignored) {}
                    }
                });
                recLines.forEach(s -> {
                    if (!s.isBlank()) {
                        try {
                            recipients.add(Recipient.fromString(s));
                        } catch (Exception ignored) {}
                    }
                });
                if (!usersLines.isEmpty()) {
                    try (PrintWriter pw = new PrintWriter(
                            new FileWriter(USER_FILE))) {
                        usersLines.forEach(pw::println);
                    }
                }
                nextDonorId = donors.stream()
                        .mapToInt(Donor::getId).max().orElse(0) + 1;
                nextRecipientId = recipients.stream()
                        .mapToInt(Recipient::getId).max().orElse(0) + 1;
                saveDonors();
                saveRecipients();
                showInfo("Import completed.");
            } catch (Exception ex) {
                showAlert("Import failed", ex.getMessage());
            }
        });

        root.getChildren().addAll(export, importBtn);
        dlg.getDialogPane().setContent(root);
        dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dlg.showAndWait();
    }

    private void printNode(Node node) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            showAlert("No printer", "Printer job not available on this system.");
            return;
        }
        boolean proceed = job.showPrintDialog(primaryStage);
        if (proceed) {
            boolean printed = job.printPage(node);
            if (printed) job.endJob();
        }
    }

    private void saveDonors() {
        // Pehle purana data clear karenge taake duplicate na ho aur naya save ho sake
        String truncateQuery = "TRUNCATE TABLE zakat_records";
        String insertQuery = "INSERT INTO zakat_records (id, name, phone, cnic, earnings, zakat_amount, date) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (java.sql.Connection conn = DatabaseConnection.getConnection()) {
            // Purana data saaf karain
            try (java.sql.Statement stmt = conn.createStatement()) {
                stmt.executeUpdate(truncateQuery);
            }

            // Naya sara data insert karain
            try (java.sql.PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                for (Donor d : donors) {
                    pstmt.setInt(1, d.getId());
                    pstmt.setString(2, d.getName());
                    pstmt.setString(3, d.getPhone());
                    pstmt.setString(4, d.getCnic());
                    pstmt.setDouble(5, d.getEarnings());
                    pstmt.setDouble(6, d.getZakatAmount());
                    pstmt.setDate(7, java.sql.Date.valueOf(d.getDate()));
                    pstmt.addBatch(); // Performance ke liye batch use kar rahe hain
                }
                pstmt.executeBatch();
                System.out.println("Database mein data kamyabi se save ho gaya!");
            }
        } catch (java.sql.SQLException e) {
            System.out.println("Data save karne mein masla aya: " + e.getMessage());
        }
    }
    private void loadData() {
        donors.clear();
        recipients.clear();

        // 1. Donors Load Karain
        String donorQuery = "SELECT * FROM zakat_records";
        try (java.sql.Connection conn = DatabaseConnection.getConnection();
             java.sql.Statement stmt = conn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery(donorQuery)) {

            while (rs.next()) {
                Donor d = new Donor(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("phone"),
                        rs.getString("cnic"),
                        rs.getDouble("earnings"),
                        rs.getDate("date").toLocalDate()
                );
                donors.add(d);
                if (rs.getInt("id") >= nextDonorId) {
                    nextDonorId = rs.getInt("id") + 1;
                }
            }
        } catch (java.sql.SQLException e) {
            System.out.println("Donors load error: " + e.getMessage());
        }

        // 2. Recipients Load Karain
        String recipientQuery = "SELECT * FROM zakat_recipients";
        try (java.sql.Connection conn = DatabaseConnection.getConnection();
             java.sql.Statement stmt = conn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery(recipientQuery)) {

            while (rs.next()) {
                Recipient r = new Recipient(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("phone"),
                        rs.getString("cnic"),
                        rs.getString("address"),
                        rs.getString("reason"),
                        rs.getDouble("amount_received"),
                        rs.getDate("date").toLocalDate()
                );
                recipients.add(r);
                if (rs.getInt("id") >= nextRecipientId) {
                    nextRecipientId = rs.getInt("id") + 1;
                }
            }
            System.out.println("Database se sara data (Donors + Recipients) load ho gaya!");
        } catch (java.sql.SQLException e) {
            System.out.println("Recipients load error: " + e.getMessage());
        }
    }
    private void saveRecipients() {
        String truncateQuery = "TRUNCATE TABLE zakat_recipients";
        String insertQuery = "INSERT INTO zakat_recipients (id, name, phone, cnic, address, reason, amount_received, date) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (java.sql.Connection conn = DatabaseConnection.getConnection()) {
            try (java.sql.Statement stmt = conn.createStatement()) {
                stmt.executeUpdate(truncateQuery);
            }

            try (java.sql.PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                for (Recipient r : recipients) {
                    pstmt.setInt(1, r.getId());
                    pstmt.setString(2, r.getName());
                    pstmt.setString(3, r.getPhone());
                    pstmt.setString(4, r.getCnic());
                    pstmt.setString(5, r.getAddress());
                    pstmt.setString(6, r.getReason());
                    pstmt.setDouble(7, r.getAmountReceived());
                    pstmt.setDate(8, java.sql.Date.valueOf(r.getDate()));
                    pstmt.addBatch();
                }
                pstmt.executeBatch();
                System.out.println("Recipients ka data database mein save ho gaya!");
            }
        } catch (java.sql.SQLException e) {
            System.out.println("Recipients save karne mein masla aya: " + e.getMessage());
        }
    }
    private void loadUsers() {
        File f = new File(USER_FILE);
        if (!f.exists()) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
                pw.println("admin@comsats.edu.pk|12345|admin");
            } catch (IOException ignored) {}
        }
    }

    private void addUser(String user, String pass, String role) {
        try (PrintWriter pw = new PrintWriter(
                new FileWriter(USER_FILE, true))) {
            pw.println(user + "|" + pass + "|" + role);
        } catch (IOException ignored) {}
    }

    private void deleteUser(String user) {
        File f = new File(USER_FILE);
        if (!f.exists()) return;
        try {
            List<String> lines = Files.readAllLines(f.toPath());
            List<String> keep = lines.stream()
                    .filter(l -> !l.startsWith(user + "|"))
                    .collect(Collectors.toList());
            Files.write(f.toPath(), keep);
        } catch (IOException ignored) {}
    }

    private void refreshUsersListView(ListView<String> listView) {
        listView.getItems().clear();
        File f = new File(USER_FILE);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.isBlank()) listView.getItems().add(line);
            }
        } catch (IOException ignored) {}
    }

    private void exportToCSV() {
        FileChooser fc = new FileChooser();
        fc.setInitialFileName("zakat_report_" + LocalDate.now() + ".csv");
        File f = fc.showSaveDialog(primaryStage);
        if (f == null) return;
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println("ZAKAT REPORT," + LocalDate.now());
            pw.println();
            pw.println("DONORS");
            pw.println("ID,Name,Phone,CNIC,Earnings,Zakat(2.5%),Date");
            donors.forEach(d -> pw.println(
                    String.join(",",
                            String.valueOf(d.getId()),
                            quoteCsv(d.getName()),
                            quoteCsv(d.getPhone()),
                            quoteCsv(d.getCnic()),
                            String.valueOf(d.getEarnings()),
                            String.valueOf(d.getZakatAmount()),
                            d.getDate().toString()
                    )
            ));
            pw.println();
            pw.println("RECIPIENTS");
            pw.println(
                    "ID,Name,Phone,CNIC,Address,Reason,Amount,Date,VerifDoc,Verified"
            );
            recipients.forEach(r -> pw.println(
                    String.join(",",
                            String.valueOf(r.getId()),
                            quoteCsv(r.getName()),
                            quoteCsv(r.getPhone()),
                            quoteCsv(r.getCnic()),
                            quoteCsv(r.getAddress()),
                            quoteCsv(r.getReason()),
                            String.valueOf(r.getAmountReceived()),
                            r.getDate().toString(),
                            quoteCsv(r.getVerificationDocPath()),
                            r.isVerified() ? "1" : "0"
                    )
            ));
            showInfo("Exported to " + f.getAbsolutePath());
        } catch (IOException ex) {
            showAlert("Export failed", ex.getMessage());
        }
    }

    private String quoteCsv(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private TableColumn tableCol(String header, String prop, double width) {
        TableColumn col = new TableColumn<>(header);
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        col.setPrefWidth(width);
        return col;
    }

    private void showAlert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText(title);
        a.showAndWait();
    }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }

    private boolean confirm(String question) {
        Alert a = new Alert(
                Alert.AlertType.CONFIRMATION, question,
                ButtonType.YES, ButtonType.NO
        );
        Optional<ButtonType> res = a.showAndWait();
        return res.isPresent() && res.get() == ButtonType.YES;
    }

    private void applyTheme(String theme) {
        String bg;
        switch (theme) {
            case "SOFT":
                bg = "-fx-background-color: linear-gradient(to bottom, " +
                        "#0f2a44, #123456);";
                break;
            case "LIGHT":
                bg = "-fx-background-color: linear-gradient(to bottom, " +
                        "#f5f7fa, #e8eef6);";
                break;
            default:
                bg = "-fx-background-color: linear-gradient(to bottom, " +
                        "#0b0f0b, #121212);";
                break;
        }
        if (mainRoot != null) mainRoot.setStyle(bg);
    }

    private Button mkButton(String text) {
        Button b = new Button(text);
        b.setStyle("-fx-background-radius:6; -fx-padding:8 12;");
        return b;
    }

    private void refreshDashboardAndReports() {
        Node center = mainRoot.getCenter();
        if (center != null) {
            if (center instanceof VBox &&
                    ((VBox) center).getChildren().stream()
                            .anyMatch(n -> n instanceof PieChart)) {
                mainRoot.setCenter(buildDashboard());
            } else if (center instanceof VBox &&
                    ((VBox) center).getChildren().stream()
                            .anyMatch(n -> n == lblTotalCollected ||
                                    n == lblTotalDistributed)) {
                mainRoot.setCenter(buildReportsPane());
            }
        }
        lblTotalCollected.setText(
                "Total Collected: Rs " +
                        String.format("%,.2f", getTotalCollected())
        );
        lblTotalDistributed.setText(
                "Total Distributed: Rs " +
                        String.format("%,.2f", getTotalDistributed())
        );
        lblBalance.setText(
                "Remaining Balance: Rs " +
                        String.format("%,.2f", getTotalCollected() - getTotalDistributed())
        );
        saveDonors();
        saveRecipients();
    }

    private boolean authenticate(String user, String pass) {
        File f = new File(USER_FILE);
        if (!f.exists()) return false;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String l;
            while ((l = br.readLine()) != null) {
                if (l.trim().isEmpty()) continue;
                String[] p = l.split("\\|");
                if (p.length >= 2 && p[0].equals(user) && p[1].equals(pass)) {
                    return true;
                }
            }
        } catch (IOException ignored) {}
        return false;
    }

    private String getRoleForUser(String user) {
        File f = new File(USER_FILE);
        if (!f.exists()) return "viewer";
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String l;
            while ((l = br.readLine()) != null) {
                if (l.trim().isEmpty()) continue;
                String[] p = l.split("\\|");
                if (p[0].equals(user)) {
                    return p.length >= 3 ? p[2] : "viewer";
                }
            }
        } catch (IOException ignored) {}
        return "viewer";
    }

    private TableColumn col(String title, String prop) {
        TableColumn c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(prop));
        return c;
    }

    private void showEditDonorDialogStandalone(Donor d) {
        showEditDonorDialog(d, updated -> {
            int idx = donors.indexOf(d);
            if (idx >= 0) donors.set(idx, updated);
            saveDonors();
            refreshDashboardAndReports();
        });
    }

    private double getTotalCollected() {
        return donors.stream().mapToDouble(Donor::getZakatAmount).sum();
    }

    private double getTotalDistributed() {
        return recipients.stream()
                .mapToDouble(Recipient::getAmountReceived).sum();
    }

    public static void main(String[] args) {
        launch(args);
    }
}