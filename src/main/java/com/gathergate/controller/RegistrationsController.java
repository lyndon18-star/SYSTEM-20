package com.gathergate.controller;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.gathergate.dao.EventDAO;
import com.gathergate.dao.RegistrationDAO;
import com.gathergate.model.Event;
import com.gathergate.model.Registration;
import com.gathergate.model.User;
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

public class RegistrationsController {
    private static final Logger logger = LoggerFactory.getLogger(RegistrationsController.class);

    @FXML private BorderPane root;
    @FXML private Button backBtn;
    @FXML private Label  regCountLabel;
    @FXML private Label  pageTitle;

    @FXML private TableView<Registration> registrationsTable;
    @FXML private TableColumn<Registration, String> colEvent;
    @FXML private TableColumn<Registration, String> colUser;
    @FXML private TableColumn<Registration, String> colDate;
    @FXML private TableColumn<Registration, String> colStatus;
    @FXML private TableColumn<Registration, String> colTicket;
    @FXML private TableColumn<Registration, Void>   colAction;

    private ObservableList<Registration> registrationsList = FXCollections.observableArrayList();

    @FXML private Button toggleViewBtn;

    @FXML
    public void initialize() {
        logger.info("Registrations Controller initialized");
        setupTable();
        
        // Default: Organizers see Guests first, Participants see Bookings first
        User.UserRole role = SessionManager.getCurrentUserRole();
        boolean isOrganizer = role == User.UserRole.ORGANIZER || role == User.UserRole.ADMIN;
        
        showingPersonalBookings = !isOrganizer; // Organizer always Guests, Participant always Bookings
        if (toggleViewBtn != null) {
            toggleViewBtn.setVisible(false);
            toggleViewBtn.setManaged(false);
        }

        loadRegistrations();
        styleBackButton();
    }

    private boolean showingPersonalBookings = true;

    private void loadRegistrations() {
        int userId = SessionManager.getCurrentUserId();
        User.UserRole role = SessionManager.getCurrentUserRole();
        
        boolean isOrganizer = role == User.UserRole.ORGANIZER || role == User.UserRole.ADMIN;
        
        List<Registration> regs;
        if (isOrganizer && !showingPersonalBookings) {
            if (pageTitle != null) pageTitle.setText("Guest Registry");
            regs = RegistrationDAO.getRecentRegistrationsForOrganizer(userId);
        } else {
            if (pageTitle != null) pageTitle.setText("My Bookings");
            regs = RegistrationDAO.getRegistrationsByUser(userId);
        }
        
        registrationsList.setAll(regs);
        registrationsTable.setItems(registrationsList);
        if (regCountLabel != null) regCountLabel.setText(regs.size() + " registrations");
    }

    @FXML
    public void handleToggleView() {
        showingPersonalBookings = !showingPersonalBookings;
        loadRegistrations();
    }

    private void setupTable() {
        registrationsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM dd, yyyy");

        colEvent.setCellValueFactory(c -> {
            Event ev = EventDAO.getEventById(c.getValue().getEventId());
            return new SimpleStringProperty(ev != null ? ev.getTitle() : "Unknown Event");
        });

        colDate.setCellValueFactory(c -> {
            Event ev = EventDAO.getEventById(c.getValue().getEventId());
            if (ev != null && ev.getStartDate() != null) {
                return new SimpleStringProperty(ev.getStartDate().format(fmt));
            }
            return new SimpleStringProperty("-");
        });

        colUser.setCellValueFactory(c -> {
            User user = com.gathergate.dao.UserDAO.getUserById(c.getValue().getUserId());
            return new SimpleStringProperty(user != null ? user.getFullName() : "Unknown User");
        });

        colTicket.setCellValueFactory(new PropertyValueFactory<>("ticketType"));
        // Status badge styling
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().name()));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                Label badge = new Label(item);
                badge.getStyleClass().add("badge-pill");
                
                String styleClass;
                switch (item.toUpperCase()) {
                    case "CONFIRMED": styleClass = "badge-published"; break; 
                    case "PENDING":   styleClass = "badge-draft"; break;
                    case "CANCELLED": styleClass = "badge-cancelled"; break;
                    default:          styleClass = "badge-default"; break;
                }
                badge.getStyleClass().add(styleClass);
                setGraphic(badge);
                getStyleClass().add("cell-center");
            }
        });

        // Action column for Messaging
        colAction.setCellFactory(col -> new TableCell<>() {
            private final Button msgBtn = new Button();
            {
                msgBtn.getStyleClass().add("btn-primary");
                msgBtn.getStyleClass().add("btn-mini");
                msgBtn.setOnAction(e -> {
                    try {
                        Registration reg = getTableView().getItems().get(getIndex());
                        if (showingPersonalBookings) {
                            // Participant view: Message the Organizer
                            Event ev = EventDAO.getEventById(reg.getEventId());
                            if (ev != null) SessionManager.setPreselectedRecipientId(ev.getOrganizerId());
                        } else {
                            // Organizer view: Message the Participant
                            SessionManager.setPreselectedRecipientId(reg.getUserId());
                        }
                        
                        SceneManager.loadScene("messenger.fxml", root.getScene().getWindow());
                    } catch (Exception ex) {
                        logger.error("Error navigating to messenger", ex);
                    }
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    msgBtn.setText(showingPersonalBookings ? "Message Organizer" : "Message Participant");
                    setGraphic(msgBtn);
                }
                getStyleClass().add("cell-center");
            }
        });

        for (TableColumn<?, ?> col : registrationsTable.getColumns()) {
            col.setReorderable(false);
            col.setSortable(false);
        }
    }

    private void styleBackButton() {
        if (backBtn != null) {
            backBtn.setText(" Back");
            // Styles are usually handled by CSS or btn-secondary class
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
