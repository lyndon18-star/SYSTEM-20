package com.gathergate.controller;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.gathergate.dao.EventDAO;
import com.gathergate.model.Event;
import com.gathergate.util.SceneManager;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EventsController {
    private static final Logger logger = LoggerFactory.getLogger(EventsController.class);

    @FXML private BorderPane root;
    @FXML private Button     createEventBtn;
    @FXML private Button     backBtn;
    @FXML private TextField  searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Label      eventCountLabel;
    
    private List<Event> allEvents;

    @FXML private TableView<Event>           eventsTable;
    @FXML private TableColumn<Event, String>  colEvent;
    @FXML private TableColumn<Event, String>  colDate;
    @FXML private TableColumn<Event, Integer> colRegistrations;
    @FXML private TableColumn<Event, String>  colStatus;
    @FXML private TableColumn<Event, String>  colActions;

    // Attendee Detail Section
    @FXML private VBox           attendeeSection;
    @FXML private Label          attendeeHeaderLabel;
    @FXML private TableView<com.gathergate.model.AttendeeDetail> attendeeTable;
    @FXML private TableColumn<com.gathergate.model.AttendeeDetail, String> colAttendeeName;
    @FXML private TableColumn<com.gathergate.model.AttendeeDetail, String> colAttendeeEmail;
    @FXML private TableColumn<com.gathergate.model.AttendeeDetail, String> colAttendeeDate;
    @FXML private TableColumn<com.gathergate.model.AttendeeDetail, String> colAttendeeStatus;

    @FXML
    public void initialize() {
        // Status filter options
        statusFilter.getItems().addAll("All Status", "DRAFT", "PUBLISHED", "ONGOING", "COMPLETED", "CANCELLED");
        statusFilter.setValue("All Status");
        statusFilter.setOnAction(e -> handleSearch());

        setupTable();
        setupAttendeeTable();
        loadEvents();
        
        // Add selection listener for drill-down
        eventsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                showAttendeesForEvent(newVal);
            }
        });
    }

    private void setupTable() {
        eventsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        for (TableColumn<?, ?> col : eventsTable.getColumns()) {
            col.setReorderable(false);
            col.setSortable(false);
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd, yyyy");

        // Event title column
        colEvent.setCellValueFactory(new PropertyValueFactory<>("title"));
        colEvent.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { 
                    setText(null); 
                    setGraphic(null);
                    getStyleClass().remove("cell-title"); 
                    return; 
                }
                setText(item);
                getStyleClass().add("cell-title");
            }
        });

        // Date column
        colDate.setCellValueFactory(c -> {
            Event ev = c.getValue();
            String date = ev.getStartDate() != null ? ev.getStartDate().format(fmt) : "-";
            return new javafx.beans.property.SimpleStringProperty(date);
        });
        colDate.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { 
                    setText(null); 
                    setGraphic(null);
                    getStyleClass().remove("cell-meta"); 
                    return; 
                }
                setText(item);
                getStyleClass().add("cell-meta");
            }
        });

        // Registrations column
        colRegistrations.setCellValueFactory(new PropertyValueFactory<>("currentRegistrations"));
        colRegistrations.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { 
                    setText(null); 
                    setGraphic(null);
                    getStyleClass().remove("cell-primary"); 
                    return; 
                }
                setText(String.valueOf(item));
                getStyleClass().add("cell-primary");
            }
        });

        // Status badge column
        colStatus.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
            c.getValue().getStatus() != null ? c.getValue().getStatus().name() : "-"
        ));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                
                Label badge = new Label(item);
                badge.getStyleClass().add("badge-pill");
                
                String styleClass;
                switch (item.toUpperCase()) {
                    case "PUBLISHED": styleClass = "badge-published"; break;
                    case "DRAFT":     styleClass = "badge-draft"; break;
                    case "CANCELLED": styleClass = "badge-cancelled"; break;
                    case "ONGOING":   styleClass = "badge-ongoing"; break;
                    case "COMPLETED": styleClass = "badge-completed"; break;
                    default:          styleClass = "badge-default"; break;
                }
                badge.getStyleClass().add(styleClass);
                setGraphic(badge);
                setPadding(new Insets(6, 14, 6, 14));
            }
        });

        // Actions column (Edit and View Guests)
        colActions.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(""));
        colActions.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); return; }
                
                HBox actions = new HBox(8);
                actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                Button guestsBtn = new Button("Guests");
                guestsBtn.getStyleClass().add("btn-table-action");
                guestsBtn.setOnAction(e -> {
                    Event event = getTableView().getItems().get(getIndex());
                    showAttendeesForEvent(event);
                });

                Button editBtn = new Button("Edit");
                editBtn.getStyleClass().add("btn-table-action");
                editBtn.setOnAction(e -> {
                    Event event = getTableView().getItems().get(getIndex());
                    showStatusEditDialog(event);
                });
                
                actions.getChildren().addAll(guestsBtn, editBtn);
                setGraphic(actions);
                setPadding(new javafx.geometry.Insets(4, 8, 4, 8));
            }
        });
    }

    private void loadEvents() {
        try {
            allEvents = EventDAO.getEventsByOrganizer(SessionManager.getCurrentUserId());
            eventsTable.getItems().clear();
            if (allEvents != null && !allEvents.isEmpty()) {
                eventsTable.getItems().addAll(allEvents);
                eventCountLabel.setText(allEvents.size() + " events");
            } else {
                eventCountLabel.setText("0 events");
            }
            logger.info("Events loaded: {}", allEvents != null ? allEvents.size() : 0);
        } catch (Exception e) {
            logger.error("Error loading events", e);
        }
    }

    @FXML
    public void handleSearch() {
        if (allEvents == null) return;
        
        String query = searchField.getText() == null ? "" : searchField.getText().toLowerCase();
        String selectedStatus = statusFilter.getValue() == null ? "All Status" : statusFilter.getValue();
        
        eventsTable.getItems().clear();
        int count = 0;
        for (Event e : allEvents) {
            boolean matchQuery = e.getTitle() != null && e.getTitle().toLowerCase().contains(query);
            boolean matchStatus = selectedStatus.equals("All Status") || 
                (e.getStatus() != null && e.getStatus().name().equalsIgnoreCase(selectedStatus));
                
            if (matchQuery && matchStatus) {
                eventsTable.getItems().add(e);
                count++;
            }
        }
        eventCountLabel.setText(count + " events built");
    }

    private void showStatusEditDialog(Event event) {
        javafx.scene.control.ChoiceDialog<String> dialog = new javafx.scene.control.ChoiceDialog<>(
            event.getStatus() != null ? event.getStatus().name() : "DRAFT",
            "DRAFT", "PUBLISHED", "ONGOING", "COMPLETED", "CANCELLED"
        );
        dialog.setTitle("Edit Event Status");
        dialog.setHeaderText("Set status for: " + event.getTitle());
        dialog.setContentText("Select new status:");
        
        dialog.showAndWait().ifPresent(newStatusStr -> {
            try {
                Event.EventStatus newStatus = Event.EventStatus.valueOf(newStatusStr);
                event.setStatus(newStatus);
                if (EventDAO.updateEvent(event)) {
                    eventsTable.refresh();
                } else {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Error");
                    alert.setHeaderText(null);
                    alert.setContentText("Failed to update status in database.");
                    alert.showAndWait();
                }
            } catch (Exception ex) {
                logger.error("Error formatting/updating status", ex);
            }
        });
    }

    private void setupAttendeeTable() {
        attendeeTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
        
        colAttendeeName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colAttendeeEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        
        colAttendeeDate.setCellValueFactory(c -> {
            LocalDateTime dt = c.getValue().getRegistrationDate();
            return new javafx.beans.property.SimpleStringProperty(dt != null ? dt.format(fmt) : "-");
        });
        
        colAttendeeStatus.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
            c.getValue().getStatus() != null ? c.getValue().getStatus().name() : "-"
        ));
        
    }

    private void showAttendeesForEvent(Event event) {
        if (event == null) return;
        
        attendeeHeaderLabel.setText("Guest List: " + event.getTitle());
        
        // Asynchronously or normally load (here normal)
        List<com.gathergate.model.AttendeeDetail> attendees = com.gathergate.dao.RegistrationDAO.getAttendeesByEvent(event.getEventId());
        
        attendeeTable.getItems().setAll(attendees);
        
        // Animation simulation (show and scroll)
        if (!attendeeSection.isVisible()) {
            attendeeSection.setOpacity(0);
            attendeeSection.setVisible(true);
            attendeeSection.setManaged(true);
            
            // Subtle fade in effect simulated by setting opacity
            javafx.animation.FadeTransition ft = new javafx.animation.FadeTransition(javafx.util.Duration.millis(300), attendeeSection);
            ft.setFromValue(0.0);
            ft.setToValue(1.0);
            ft.play();
        }
        
        // Focus the table for immediate scrolling context
        attendeeTable.requestFocus();
    }

    @FXML
    public void handleCloseAttendees() {
        attendeeSection.setVisible(false);
        attendeeSection.setManaged(false);
        eventsTable.getSelectionModel().clearSelection();
    }

    @FXML
    public void handleCreateEvent() {
        try {
            SceneManager.loadScene("create-event.fxml", root.getScene().getWindow());
        } catch (IOException e) {
            logger.error("Error opening create event", e);
        }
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
