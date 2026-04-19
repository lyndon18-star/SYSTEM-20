package com.gathergate.controller;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.gathergate.dao.EventDAO;
import com.gathergate.dao.RegistrationDAO;
import com.gathergate.model.Event;
import com.gathergate.model.Registration;
import com.gathergate.util.SceneManager;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BrowseEventsController {
    private static final Logger logger = LoggerFactory.getLogger(BrowseEventsController.class);

    @FXML private BorderPane root;
    @FXML private Button     backBtn;
    @FXML private Label      eventCountLabel;
    @FXML private TextField  searchField;
    @FXML private ComboBox<String> dateFilterCombo;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextField  joinCodeField;
    
    @FXML private TableView<Event>     eventsTable;
    @FXML private TableColumn<Event, String> colTitle;
    @FXML private TableColumn<Event, String> colDate;
    @FXML private TableColumn<Event, Integer> colCapacity;
    @FXML private TableColumn<Event, String> colStatus;
    @FXML private TableColumn<Event, Void>   colActions;

    private ObservableList<Event> masterData = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        logger.info("Browse Events Controller initialized");
        setupFilters();
        setupTable();
        loadEvents();
    }

    private void setupFilters() {
        dateFilterCombo.getItems().addAll("Any Date", "Today", "This Week", "This Month", "Next 3 Months");
        dateFilterCombo.setValue("Any Date");
        categoryCombo.getItems().addAll("All Categories", "Technology", "Business", "Arts & Culture",
                                         "Sports & Fitness", "Education", "Networking", "Other");
        categoryCombo.setValue("All Categories");

        searchField.textProperty().addListener((obs, oldV, newV) -> applyFilters());
    }

    private void loadEvents() {
        List<Event> events = EventDAO.getPublishedEvents();
        int currentUserId = SessionManager.getCurrentUserId();
        
        // Filter out events created by the current user
        List<Event> filteredEvents = events.stream()
            .filter(e -> e.getOrganizerId() != currentUserId)
            .toList();
            
        masterData.setAll(filteredEvents);
        eventsTable.setItems(masterData);
        if (eventCountLabel != null) eventCountLabel.setText(filteredEvents.size() + " events");
    }

    private void setupTable() {
        eventsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd, yyyy");

        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colDate.setCellValueFactory(c -> new SimpleStringProperty(
            c.getValue().getStartDate() != null ? c.getValue().getStartDate().format(fmt) : "-"
        ));
        
        colCapacity.setCellValueFactory(new PropertyValueFactory<>("maxCapacity"));
        colCapacity.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("cell-meta", "cell-center");
                if (empty || item == null) { setText(null); return; }
                Event ev = getTableView().getItems().get(getIndex());
                int available = ev.getMaxCapacity() - ev.getCurrentRegistrations();
                setText(available + " / " + item);
                getStyleClass().addAll("cell-meta", "cell-center");
            }
        });

        colStatus.setCellValueFactory(c -> new SimpleStringProperty("OPEN"));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("cell-center");
                if (empty || item == null) { setGraphic(null); return; }
                Label badge = new Label("PUBLIC");
                badge.getStyleClass().addAll("badge-pill", "badge-ongoing");
                setGraphic(badge);
                getStyleClass().add("cell-center");
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button regBtn = new Button("Register");
            {
                regBtn.getStyleClass().addAll("btn-primary", "btn-mini");
                regBtn.setOnAction(e -> {
                    Event event = getTableView().getItems().get(getIndex());
                    handleRegister(event);
                });
            }

            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("cell-center");
                if (empty) {
                    setGraphic(null);
                } else {
                    Event ev = getTableView().getItems().get(getIndex());
                    if (RegistrationDAO.isUserRegistered(ev.getEventId(), SessionManager.getCurrentUserId())) {
                        regBtn.setText("Registered");
                        regBtn.setDisable(true);
                        regBtn.setOpacity(0.6);
                    } else {
                        regBtn.setText("Register");
                        regBtn.setDisable(false);
                        regBtn.setOpacity(1.0);
                    }
                    setGraphic(regBtn);
                }
                getStyleClass().add("cell-center");
            }
        });

        for (TableColumn<?, ?> col : eventsTable.getColumns()) {
            col.setReorderable(false);
            col.setSortable(false);
        }
    }

    @FXML
    public void handleJoinPrivate() {
        String code = joinCodeField.getText();
        if (code == null || code.trim().isEmpty()) {
            showAlert("Invalid Input", "Please enter a valid join code.", Alert.AlertType.WARNING);
            return;
        }

        Event event = EventDAO.getEventByJoinCode(code.trim());
        if (event == null) {
            showAlert("Event Not Found", "No event found with the provided join code.", Alert.AlertType.ERROR);
            return;
        }

        // Show details and confirm join
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Event Found");
        confirm.setHeaderText("Private Event: " + event.getTitle());
        confirm.setContentText("Location: " + event.getLocation() + "\n" +
                               "Schedule: " + (event.getStartDate() != null ? event.getStartDate().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")) : "-") + "\n\n" +
                               "Do you want to register for this event?");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            handleRegister(event);
            joinCodeField.clear();
        }
    }

    private void handleRegister(Event event) {
        int userId = SessionManager.getCurrentUserId();
        
        // 1. Confirm Dialog
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Registration");
        confirm.setHeaderText("Register for " + event.getTitle() + "?");
        confirm.setContentText("You will be immediately registered for this event.");
        
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            // 2. Create Registration (Default status is now CONFIRMED)
            Registration reg = new Registration(event.getEventId(), userId, "General Access");
            int regId = RegistrationDAO.createRegistration(reg);
            
            if (regId != -1) {
                // 3. Update event registration count
                EventDAO.updateRegistrationCount(event.getEventId(), event.getCurrentRegistrations() + 1);
                
                Alert success = new Alert(Alert.AlertType.INFORMATION);
                success.setTitle("Success");
                success.setHeaderText("Registration Confirmed!");
                success.setContentText("You are successfully registered for the event.");
                success.showAndWait();
                
                loadEvents(); // Refresh data
            } else {
                Alert error = new Alert(Alert.AlertType.ERROR);
                error.setTitle("Error");
                error.setHeaderText("Registration Failed");
                error.setContentText("A system error occurred. Please try again later.");
                error.showAndWait();
            }
        }
    }

    private void applyFilters() {
        String filter = searchField.getText().toLowerCase();
        if (filter == null || filter.isEmpty()) {
            eventsTable.setItems(masterData);
        } else {
            ObservableList<Event> filtered = FXCollections.observableArrayList();
            for (Event e : masterData) {
                if (e.getTitle().toLowerCase().contains(filter) || (e.getLocation() != null && e.getLocation().toLowerCase().contains(filter))) {
                    filtered.add(e);
                }
            }
            eventsTable.setItems(filtered);
        }
        if (eventCountLabel != null) eventCountLabel.setText(eventsTable.getItems().size() + " events");
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    @FXML
    public void handleBack() {
        try {
            SceneManager.loadScene("dashboard.fxml", root.getScene().getWindow());
        } catch (IOException e) {
            logger.error("Error navigating back to dashboard", e);
        }
    }
}
