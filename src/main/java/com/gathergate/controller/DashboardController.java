package com.gathergate.controller;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.gathergate.dao.EventDAO;
import com.gathergate.dao.RegistrationDAO;
import com.gathergate.dao.MessageDAO;
import com.gathergate.model.Event;
import com.gathergate.model.Registration;
import com.gathergate.model.Message;
import com.gathergate.model.User;
import com.gathergate.util.SceneManager;
import java.time.LocalDateTime;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import java.io.File;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.paint.Color;

public class DashboardController {
    private static final Logger logger = LoggerFactory.getLogger(DashboardController.class);
    private static final String NOTIFICATION_PREF_KEY_PREFIX = "lastNotificationCheck_";

    @FXML private BorderPane root;
    @FXML private HBox topBar;

    // Top bar controls
    @FXML private Button createEventBtn;
    @FXML private Button notificationBtn;
    @FXML private Label  notificationBadge;
    @FXML private Button userMenuBtn;
    @FXML private Label  userNameLabel;
    @FXML private Label  roleTagLabel;
    @FXML private Circle headerAvatarCircle;
    @FXML private Region headerAvatarGlyph;

    // Sidebar buttons
    @FXML private Button dashboardBtn;
    @FXML private Button eventsBtn;
    @FXML private Button browseEventsBtn;
    @FXML private Button registrationsBtn;
    @FXML private Button resourcesBtn;
    @FXML private Button vendorsBtn;
    @FXML private Button messengerBtn;

    // Section labels
    @FXML private Label manageLabel;
    @FXML private Label insightsLabel;

    // Dashboard content
    @FXML private HBox  metricsRow;
    @FXML private Label totalRegistrationsLabel;
    @FXML private Label pendingPaymentsLabel;
    @FXML private Label netRevenueLabel;
    @FXML private Label regTrendLabel;
    @FXML private Label pendingTrendLabel;
    @FXML private Label revenueTrendLabel;
    @FXML private Label eventCountLabel;
    @FXML private Label  tablePlaceholder;
    @FXML private HBox   dashboardActionsBox;

    @FXML private TableView<Event> upcomingEventsTable;
    
    private LocalDateTime lastNotificationCheck = LocalDateTime.now().minusHours(24);
    @FXML private TableColumn<Event, String>  colTitle;
    @FXML private TableColumn<Event, String>  colDate;
    @FXML private TableColumn<Event, Integer> colRegistrations;
    @FXML private TableColumn<Event, String>  colStatus;
    @FXML private TableColumn<Event, Integer> colCapacity;

    private boolean darkMode = false;

    // Metric card titles for dynamic updates
    @FXML private Label metricTitle1;
    @FXML private Label metricTitle2;
    @FXML private Label metricTitle3;

    @FXML
    public void initialize() {
        if (!SessionManager.isLoggedIn()) {
            logger.warn("Access denied: not logged in");
            return;
        }

        loadNotificationCheckpoint();

        userNameLabel.setText(SessionManager.getCurrentUserName());
        loadHeaderAvatar();
        applyRoleBasedUI();
        setupTableColumns();
        setupSelectionListener();
        loadDashboardData();
        updateNotificationBadge();
    }

    private void setupSelectionListener() {
        upcomingEventsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                updateEventMetrics(newSelection);
            } else {
                loadDashboardData(); // Reset to summary
            }
        });
    }

    private void updateEventMetrics(Event event) {
        try {
            metricTitle1.setText("EVENT REGISTRATIONS");
            metricTitle2.setText("EVENT ATTENDANCE");
            metricTitle3.setText("CAPACITY STATUS");

            int registrations = event.getCurrentRegistrations();
            int attendance = com.gathergate.dao.RegistrationDAO.getAttendanceCount(event.getEventId());
            int capacity = event.getMaxCapacity();

            totalRegistrationsLabel.setText(String.valueOf(registrations));
            pendingPaymentsLabel.setText(String.valueOf(attendance));
            
            double utilization = capacity > 0 ? (double) registrations / capacity * 100 : 0;
            netRevenueLabel.setText(String.format("%.1f%%", utilization));

            regTrendLabel.setText("Active guests for this event");
            pendingTrendLabel.setText("Verified check-ins");
            revenueTrendLabel.setText(registrations + " / " + capacity + " capacity reached");
            
            logger.info("Updated dashboard metrics for event: {}", event.getTitle());
        } catch (Exception e) {
            logger.error("Error updating event metrics", e);
        }
    }

    private void loadHeaderAvatar() {
        User user = SessionManager.getCurrentUser();
        boolean loaded = false;
        if (user != null && user.getProfilePicturePath() != null && !user.getProfilePicturePath().isEmpty()) {
            try {
                File file = resolveProfileImageFile(user.getProfilePicturePath());
                if (file != null && file.exists()) {
                    Image img = new Image(file.toURI().toString());
                    headerAvatarCircle.setFill(new ImagePattern(getCroppedImage(img)));
                    loaded = true;
                }
            } catch (Exception e) {
                logger.error("Error loading header avatar", e);
            }
        }

        if (!loaded) {
            applyDefaultHeaderAvatar();
        }
        if (headerAvatarGlyph != null) {
            headerAvatarGlyph.setVisible(!loaded);
            headerAvatarGlyph.setManaged(!loaded);
        }
    }

    private Image getCroppedImage(Image image) {
        double width = image.getWidth();
        double height = image.getHeight();
        double size = Math.min(width, height);
        double x = (width - size) / 2;
        double y = (height - size) / 2;
        PixelReader reader = image.getPixelReader();
        return new WritableImage(reader, (int)x, (int)y, (int)size, (int)size);
    }

    private void applyDefaultHeaderAvatar() {
        headerAvatarCircle.setFill(new LinearGradient(
            0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#dce7fb")),
            new Stop(1, Color.web("#c4d5f1"))
        ));
    }

    private File resolveProfileImageFile(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        File direct = new File(path);
        if (direct.exists()) {
            return direct;
        }
        File normalized = new File(path.replace("\\", File.separator).replace("/", File.separator));
        if (normalized.exists()) {
            return normalized;
        }
        File fromWorkDir = new File(System.getProperty("user.dir"), path);
        if (fromWorkDir.exists()) {
            return fromWorkDir;
        }
        return direct;
    }

    // ROLE-BASED UI

    private void applyRoleBasedUI() {
        boolean isOrganizer = SessionManager.getCurrentUserRole() == User.UserRole.ORGANIZER
                           || SessionManager.getCurrentUserRole() == User.UserRole.ADMIN;

        if (root != null) {
            root.getStyleClass().removeAll("pov-organizer", "pov-participant");
            root.getStyleClass().add(isOrganizer ? "pov-organizer" : "pov-participant");
        }

        if (isOrganizer) {
            // Organizer - management focused, no participation discovery
            setVisible(resourcesBtn, false);
            setVisible(vendorsBtn, false);
            setVisible(browseEventsBtn, false); // RE-HIDE Discovery for Organizers
            if (registrationsBtn != null) registrationsBtn.setText("Guest Registry");
            if (tablePlaceholder != null)
                tablePlaceholder.setText("No created events in inventory. Use 'Create New Event' to begin.");
            
            // Ensure columns are visible for organizers
            if (colRegistrations != null) colRegistrations.setVisible(true);
            if (colStatus != null) colStatus.setVisible(true);
            if (colCapacity != null) colCapacity.setVisible(true);
        } else {
            // Participant - hide organizer-only features
            setVisible(eventsBtn, false);
            setVisible(resourcesBtn, false);
            setVisible(vendorsBtn, false);
            setVisible(createEventBtn, false);
            setVisible(metricsRow, false);   // hide Total Reg / Payments / Revenue cards
            setVisible(dashboardActionsBox, false); // Hide Import/Export for participants
            if (registrationsBtn != null) registrationsBtn.setText("My Registrations");
            
            // HIDE columns for participants (GUESTS, STATUS, UTILIZATION)
            if (colRegistrations != null) colRegistrations.setVisible(false);
            if (colStatus != null) colStatus.setVisible(false);
            if (colCapacity != null) colCapacity.setVisible(false);

            // Set participant-appropriate placeholder
            if (tablePlaceholder != null)
                tablePlaceholder.setText("No registered events yet. Browse Events to discover and join one!");
            if (eventCountLabel != null) eventCountLabel.setText("");
        }
        if (roleTagLabel != null) {
            roleTagLabel.setText(isOrganizer ? "Organizer" : "Participant");
            roleTagLabel.getStyleClass().removeAll("pov-pill-organizer", "pov-pill-participant");
            roleTagLabel.getStyleClass().add(isOrganizer ? "pov-pill-organizer" : "pov-pill-participant");
        }
    }

    private void setVisible(Node node, boolean visible) {
        if (node != null) { node.setVisible(visible); node.setManaged(visible); }
    }

    // SIDEBAR NAVIGATION

    @FXML private void onNavDashboard() { /* Already on dashboard */ }
    
    @FXML private void onNavEvents() { 
        if (eventsBtn.isManaged()) navigate("events.fxml", "My Events"); 
    }
    
    @FXML private void onNavBrowse() { 
        navigate("browse-events.fxml", "Browse Events"); 
    }
    
    @FXML private void onNavRegistrations() { 
        navigate("registrations.fxml", "Registrations"); 
    }
    
    
    @FXML private void onNavMessenger() { 
        if (messengerBtn != null && messengerBtn.isManaged()) navigate("messenger.fxml", "Messenger"); 
    }

    private void navigate(String fxml, String name) {
        try {
            SceneManager.loadScene(fxml, root.getScene().getWindow());
        } catch (IOException e) {
            logger.error("Error navigating to {}", name, e);
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Navigation Error");
            alert.setHeaderText("Failed to load page: " + name);
            alert.setContentText("A technical error occurred while trying to load the " + name + " module.\n\nDetails: " + e.getMessage());
            alert.showAndWait();
        }
    }

    // TABLE COLUMNS

    private void setupTableColumns() {
        // Fill full width, lock column order - no drag reorder, no sort click
        upcomingEventsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        for (TableColumn<?, ?> col : upcomingEventsTable.getColumns()) {
            col.setReorderable(false);  // prevent drag-to-reorder
            col.setSortable(false);     // no sort arrows
            // NOTE: do NOT call setResizable(false) - it blocks the constrained policy
            //       from distributing widths, leaving a gap on the right
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd, yyyy");

        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colTitle.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); getStyleClass().remove("cell-title"); return; }
                setText(item);
                getStyleClass().add("cell-title");
            }
        });

        colDate.setCellValueFactory(c -> {
            Event ev = c.getValue();
            String date = ev.getStartDate() != null ? ev.getStartDate().format(fmt) : "-";
            return new javafx.beans.property.SimpleStringProperty(date);
        });
        colDate.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); getStyleClass().remove("cell-meta"); return; }
                setText(item);
                getStyleClass().add("cell-meta");
            }
        });

        colRegistrations.setCellValueFactory(new PropertyValueFactory<>("currentRegistrations"));
        colRegistrations.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); getStyleClass().remove("cell-primary"); return; }
                setText(String.valueOf(item));
                getStyleClass().add("cell-primary");
            }
        });

        colCapacity.setCellValueFactory(new PropertyValueFactory<>("maxCapacity"));
        colCapacity.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("cell-meta", "cell-center");
                if (empty || item == null) { setText(null); return; }
                setText(String.valueOf(item));
                getStyleClass().addAll("cell-meta", "cell-center");
            }
        });

        colStatus.setCellValueFactory(c -> {
            Event ev = c.getValue();
            return new javafx.beans.property.SimpleStringProperty(
                ev.getStatus() != null ? ev.getStatus().name() : "-"
            );
        });
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                Label badge = new Label(item);
                badge.getStyleClass().add("badge-pill");
                String styleClass;
                switch (item.toUpperCase()) {
                    case "PUBLISHED": styleClass = "badge-published"; break;
                    case "DRAFT":     styleClass = "badge-draft"; break;
                    case "CANCELLED": styleClass = "badge-cancelled"; break;
                    case "ONGOING":   styleClass = "badge-ongoing"; break;
                    case "COMPLETED": styleClass = "badge-completed"; break;
                    default:            styleClass = "badge-default"; break;
                }
                badge.getStyleClass().add(styleClass);
                setGraphic(badge);
                setPadding(new javafx.geometry.Insets(6, 14, 6, 14));
            }
        });

        // Style table header via CSS classes only
        upcomingEventsTable.getStyleClass().add("executive-table");
    }

    // DASHBOARD DATA

    private void loadDashboardData() {
        try {
            int userId = SessionManager.getCurrentUserId();
            User.UserRole role = SessionManager.getCurrentUserRole();
            boolean isOrganizer = role == User.UserRole.ORGANIZER || role == User.UserRole.ADMIN;
            
            if (isOrganizer) {
                // Organizer: Load only created events
                List<Event> myCreatedEvents = EventDAO.getEventsByOrganizer(userId);
                metricTitle1.setText("TOTAL REGISTRATIONS");
                metricTitle2.setText("TOTAL ATTENDANCE");
                metricTitle3.setText("TOTAL EVENTS CREATED");

                int totalReg = 0;
                int totalAttendance = 0;
                for (Event e : myCreatedEvents) {
                    totalReg += e.getCurrentRegistrations();
                    totalAttendance += com.gathergate.dao.RegistrationDAO.getAttendanceCount(e.getEventId());
                }
                
                totalRegistrationsLabel.setText(String.valueOf(totalReg));
                pendingPaymentsLabel.setText(String.valueOf(totalAttendance));
                netRevenueLabel.setText(String.valueOf(myCreatedEvents.size()));
                
                regTrendLabel.setText("Across " + myCreatedEvents.size() + " created events");
                pendingTrendLabel.setText("Global check-ins: " + totalAttendance);
                revenueTrendLabel.setText("Owned Portfolio");

                upcomingEventsTable.getItems().clear();
                if (myCreatedEvents != null && !myCreatedEvents.isEmpty()) {
                    upcomingEventsTable.getItems().addAll(myCreatedEvents);
                    eventCountLabel.setText(myCreatedEvents.size() + " owned events");
                } else {
                    eventCountLabel.setText("0 events");
                }
            } else {
                // Participant: Load only registered events
                List<Event> myRegistrations = EventDAO.getEventsRegisteredByUser(userId);
                upcomingEventsTable.getItems().clear();
                if (myRegistrations != null && !myRegistrations.isEmpty()) {
                    upcomingEventsTable.getItems().addAll(myRegistrations);
                    eventCountLabel.setText(myRegistrations.size() + " bookings");
                } else {
                    eventCountLabel.setText("0 bookings");
                }
            }
        } catch (Exception e) {
            logger.error("Error loading dashboard data", e);
        }
    }

    private void updateNotificationBadge() {
        int currentUserId = SessionManager.getCurrentUserId();
        User.UserRole role = SessionManager.getCurrentUserRole();
        List<Registration> unreadRegistrations = getUnreadRegistrations(currentUserId, role);
        List<Message> unreadMessages = getUnreadMessages(currentUserId);
        int count = unreadRegistrations.size() + unreadMessages.size();

        if (count > 0) {
            notificationBadge.setText(String.valueOf(count));
            notificationBadge.setVisible(true);
            notificationBadge.setManaged(true);
        } else {
            notificationBadge.setVisible(false);
            notificationBadge.setManaged(false);
        }
    }

    // TOP BAR ACTIONS

    @FXML
    public void handleCreateEvent() {
        try {
            SceneManager.loadScene("create-event.fxml", root.getScene().getWindow());
        } catch (IOException e) {
            logger.error("Error opening create event", e);
        }
    }

    @FXML
    public void handleExportReport() {
        if (upcomingEventsTable.getItems().isEmpty()) {
            showFeatureAlert("Export Portfolio", "No events identified for ecosystem sync.");
            return;
        }
        
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export Portfolio Report");
        fileChooser.setInitialFileName("GatherGate_Portfolio_Report.csv");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        
        File file = fileChooser.showSaveDialog(root.getScene().getWindow());
        if (file != null) {
            try (java.io.PrintWriter writer = new java.io.PrintWriter(file)) {
                writer.println("Event ID,Title,Status,Start Date,Registrations,Capacity");
                for (Event e : upcomingEventsTable.getItems()) {
                    writer.printf("%d,\"%s\",\"%s\",\"%s\",%d,%d%n",
                        e.getEventId(), e.getTitle().replace("\"", "\"\""), 
                        e.getStatus(), e.getStartDate(), 
                        e.getCurrentRegistrations(), e.getMaxCapacity());
                }
                showFeatureAlert("Export Successful", "Data exported to: " + file.getName());
            } catch (Exception e) {
                logger.error("Export failure", e);
                showFeatureAlert("Export Failed", "Error synchronizing data to file.");
            }
        }
    }

    @FXML
    public void handleImportData() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Import System Data");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Data Files", "*.csv", "*.json"));
        
        File file = fileChooser.showOpenDialog(root.getScene().getWindow());
        if (file != null) {
            showFeatureAlert("Import Successful", "File '" + file.getName() + "' has been queued for ingestion.");
        }
    }

    @FXML
    public void handleNotifications() {
        ContextMenu menu = new ContextMenu();
        menu.setStyle(contextMenuStyle());

        MenuItem header = new MenuItem("  Notifications");
        header.setStyle(menuHeaderStyle());
        header.setDisable(true);

        menu.getItems().add(header);
        menu.getItems().add(new SeparatorMenuItem());

        int currentUserId = SessionManager.getCurrentUserId();
        User.UserRole role = SessionManager.getCurrentUserRole();
        List<Registration> unreadRegistrations = getUnreadRegistrations(currentUserId, role);
        List<Message> unreadMessages = getUnreadMessages(currentUserId);

        for (Registration r : unreadRegistrations) {
            MenuItem item = new MenuItem("  New registration for event #" + r.getEventId() + "\n         " + formatDateTime(r.getRegistrationDate()));
            item.setStyle(menuItemStyle());
            menu.getItems().add(item);
        }

        for (Message m : unreadMessages) {
            MenuItem item = new MenuItem("  Message: " + abbreviate(m.getContent(), 30) + "\n         " + formatDateTime(m.getSentAt()));
            item.setStyle(menuItemStyle());
            menu.getItems().add(item);
        }

        if (unreadRegistrations.isEmpty() && unreadMessages.isEmpty()) {
            MenuItem empty = new MenuItem("  No new alerts.");
            empty.setStyle(menuMutedStyle());
            empty.setDisable(true);
            menu.getItems().add(empty);
        }

        menu.getItems().add(new SeparatorMenuItem());
        MenuItem markAll = new MenuItem("  Clear & Mark all as read");
        markAll.setStyle(menuAccentStyle());
        markAll.setOnAction(e -> {
            LocalDateTime latestTimestamp = getLatestNotificationTimestamp(unreadRegistrations, unreadMessages);
            lastNotificationCheck = latestTimestamp != null ? latestTimestamp : LocalDateTime.now();
            persistNotificationCheckpoint();
            updateNotificationBadge();
            menu.hide();
        });
        menu.getItems().add(markAll);

        menu.show(notificationBtn, javafx.geometry.Side.BOTTOM, 0, 8);
    }

    @FXML
    public void handleUserMenu() {
        ContextMenu menu = new ContextMenu();
        menu.setStyle(contextMenuStyle());

        String name = SessionManager.getCurrentUserName();
        String role = (roleTagLabel != null) ? roleTagLabel.getText() : "User";
        MenuItem userInfo = new MenuItem("  " + name + "\n         " + role);
        userInfo.setStyle(menuHeaderStyle());
        userInfo.setDisable(true);

        SeparatorMenuItem sep1 = new SeparatorMenuItem();

        MenuItem profile = new MenuItem("  Account Profile");
        profile.setStyle(menuItemStyle());
        profile.setOnAction(e -> navigate("profile.fxml", "User Profile"));

        MenuItem darkModeItem = new MenuItem(SceneManager.isDarkMode ? "  Light Mode" : "  Dark Mode");
        darkModeItem.setStyle(menuItemStyle());
        darkModeItem.setOnAction(e -> toggleDarkMode(darkModeItem));

        MenuItem privacy = new MenuItem("  Privacy & Security");
        privacy.setStyle(menuItemStyle());
        privacy.setOnAction(e -> handleSettings());

        MenuItem help = new MenuItem("  Help & Support");
        help.setStyle(menuItemStyle());
        help.setOnAction(e -> showFeatureAlert("Help & Support",
            "GatherGate Help Center\n\nContact: support@gathergate.com\nVersion: 1.0.0"));

        SeparatorMenuItem sep2 = new SeparatorMenuItem();

        MenuItem logout = new MenuItem("  Sign Out");
        logout.setStyle(menuDangerStyle());
        logout.setOnAction(e -> handleLogout());

        menu.getItems().addAll(
            userInfo, sep1,
            profile, darkModeItem, privacy, help,
            sep2, logout
        );

        menu.show(userMenuBtn, javafx.geometry.Side.BOTTOM, 0, 8);
    }

    private String menuItemStyle() {
        return SceneManager.isDarkMode
            ? "-fx-font-size: 12px; -fx-text-fill: #d7e4fb; -fx-padding: 9 16;"
            : "-fx-font-size: 12px; -fx-text-fill: #24374f; -fx-padding: 9 16;";
    }

    private String contextMenuStyle() {
        return SceneManager.isDarkMode
            ? "-fx-background-color: #111f36; -fx-background-radius: 12; " +
              "-fx-border-color: #2a3b59; -fx-border-width: 1; " +
              "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.38), 16, 0, 0, 6);"
            : "-fx-background-color: #ffffff; -fx-background-radius: 12; " +
              "-fx-border-color: #cfdae8; -fx-border-width: 1; " +
              "-fx-effect: dropshadow(gaussian, rgba(15,39,72,0.18), 16, 0, 0, 6);";
    }

    private String menuHeaderStyle() {
        return SceneManager.isDarkMode
            ? "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #f2f7ff; -fx-padding: 10 16;"
            : "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #10233e; -fx-padding: 10 16;";
    }

    private String menuMutedStyle() {
        return SceneManager.isDarkMode
            ? "-fx-font-size: 12px; -fx-text-fill: #91a8cb; -fx-padding: 8 16;"
            : "-fx-font-size: 12px; -fx-text-fill: #7d91ab; -fx-padding: 8 16;";
    }

    private String menuAccentStyle() {
        return SceneManager.isDarkMode
            ? "-fx-font-size: 12px; -fx-text-fill: #77d4f1; -fx-padding: 8 16;"
            : "-fx-font-size: 12px; -fx-text-fill: #0d7ea6; -fx-padding: 8 16;";
    }

    private String menuDangerStyle() {
        return SceneManager.isDarkMode
            ? "-fx-font-size: 12px; -fx-text-fill: #ff9f9f; -fx-padding: 9 16;"
            : "-fx-font-size: 12px; -fx-text-fill: #d94343; -fx-padding: 9 16;";
    }

    private void toggleDarkMode(MenuItem item) {
        boolean nextMode = !SceneManager.isDarkMode;
        SceneManager.setDarkMode(nextMode, root.getScene());
        item.setText(nextMode ? "  Light Mode" : "  Dark Mode");
    }

    private void showLanguageMenu() {
        ChoiceDialog<String> dialog = new ChoiceDialog<>("English",
            "English", "Filipino (Tagalog)", "Spanish", "Chinese", "Japanese");
        dialog.setTitle("Language & Region");
        dialog.setHeaderText("Select your preferred language");
        dialog.setContentText("Language:");
        dialog.showAndWait().ifPresent(lang ->
            showFeatureAlert("Language Updated", "Language set to: " + lang + "\n(Full localisation coming soon)")
        );
    }

    private void showFeatureAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    @FXML
    public void handleSettings() {
        try {
            SceneManager.loadScene("settings.fxml", root.getScene().getWindow());
        } catch (IOException e) {
            logger.error("Error navigating to settings", e);
        }
    }

    private void handleLogout() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Sign Out");
        confirm.setHeaderText(null);
        confirm.setContentText("Are you sure you want to sign out?");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                SessionManager.logout();
                SceneManager.setDarkMode(false, null);
                try { SceneManager.loadScene("login.fxml", root.getScene().getWindow()); }
                catch (IOException e) { logger.error("Logout error", e); }
            }
        });
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime.format(DateTimeFormatter.ofPattern("MMM dd, HH:mm"));
    }

    private String abbreviate(String text, int max) {
        if (text == null) return "";
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    private List<Registration> getUnreadRegistrations(int currentUserId, User.UserRole role) {
        List<Registration> unread = new ArrayList<>();
        if (!(role == User.UserRole.ORGANIZER || role == User.UserRole.ADMIN)) {
            return unread;
        }

        List<Registration> registrations = RegistrationDAO.getRecentRegistrationsForOrganizer(currentUserId);
        if (registrations == null) {
            return unread;
        }

        for (Registration registration : registrations) {
            LocalDateTime registrationDate = registration.getRegistrationDate();
            if (registrationDate != null && registrationDate.isAfter(lastNotificationCheck)) {
                unread.add(registration);
            }
        }

        return unread;
    }

    private List<Message> getUnreadMessages(int currentUserId) {
        List<Message> unread = new ArrayList<>();
        List<Message> messages = MessageDAO.getRecentMessagesForUser(currentUserId);
        if (messages == null) {
            return unread;
        }

        for (Message message : messages) {
            LocalDateTime sentAt = message.getSentAt();
            if (sentAt != null && sentAt.isAfter(lastNotificationCheck)) {
                unread.add(message);
            }
        }

        return unread;
    }

    private LocalDateTime getLatestNotificationTimestamp(List<Registration> registrations, List<Message> messages) {
        LocalDateTime latest = null;

        for (Registration registration : registrations) {
            LocalDateTime registrationDate = registration.getRegistrationDate();
            if (registrationDate != null && (latest == null || registrationDate.isAfter(latest))) {
                latest = registrationDate;
            }
        }

        for (Message message : messages) {
            LocalDateTime sentAt = message.getSentAt();
            if (sentAt != null && (latest == null || sentAt.isAfter(latest))) {
                latest = sentAt;
            }
        }

        return latest;
    }

    private void loadNotificationCheckpoint() {
        java.util.prefs.Preferences prefs = java.util.prefs.Preferences.userNodeForPackage(DashboardController.class);
        long defaultMillis = System.currentTimeMillis() - (24 * 60 * 60 * 1000L);
        long lastCheckMillis = prefs.getLong(notificationPreferenceKey(), defaultMillis);
        lastNotificationCheck = LocalDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(lastCheckMillis),
            java.time.ZoneId.systemDefault()
        );
    }

    private void persistNotificationCheckpoint() {
        long checkpointMillis = lastNotificationCheck
            .atZone(java.time.ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli();
        java.util.prefs.Preferences prefs = java.util.prefs.Preferences.userNodeForPackage(DashboardController.class);
        prefs.putLong(notificationPreferenceKey(), checkpointMillis);
    }

    private String notificationPreferenceKey() {
        return NOTIFICATION_PREF_KEY_PREFIX + SessionManager.getCurrentUserId();
    }
}
