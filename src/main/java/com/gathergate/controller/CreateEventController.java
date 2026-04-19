package com.gathergate.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

import com.gathergate.dao.EventDAO;
import com.gathergate.model.Event;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Controller for Create Event screen
 */
public class CreateEventController {
    private static final Logger logger = LoggerFactory.getLogger(CreateEventController.class);
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter LEGACY_TIME_FORMATTER = DateTimeFormatter.ofPattern("H:mm", Locale.ENGLISH);

    @FXML private BorderPane root;
    @FXML private Button backBtn;
    @FXML private Button previewBtn;
    @FXML private Button publishBtn;

    @FXML private TextField eventTitleField;
    @FXML private DatePicker startDatePicker;
    @FXML private TextField startTimeField;
    @FXML private DatePicker endDatePicker;
    @FXML private TextField endTimeField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private CheckBox inPersonCheckbox;
    @FXML private CheckBox virtualCheckbox;
    @FXML private TextField locationField;
    @FXML private ComboBox<String> visibilityCombo;
    @FXML private VBox joinCodeContainer;
    @FXML private TextField joinCodeField;
    @FXML private TextArea descriptionArea;
    @FXML private Spinner<Integer> capacitySpinner;
    @FXML private TextField coverImageField;
    @FXML private CheckBox manualApprovalCheckbox;
    @FXML private CheckBox waitlistCheckbox;
    @FXML private TableView<String> ticketsTable;

    @FXML
    public void initialize() {
        setupCapacitySpinner();
        setupCategories();
        setupVisibilityCombo();
        setupTimeFields();
        publishBtn.setOnAction(e -> handlePublish());

        // Mutually exclusive checkboxes for In-Person / Virtual
        inPersonCheckbox.selectedProperty().addListener((obs, o, n) -> { if (n) virtualCheckbox.setSelected(false); });
        virtualCheckbox.selectedProperty().addListener((obs, o, n) -> { if (n) inPersonCheckbox.setSelected(false); });
    }

    private void setupTimeFields() {
        configureTimeField(startTimeField, LocalTime.of(9, 0));
        configureTimeField(endTimeField, LocalTime.of(17, 0));
    }

    private void configureTimeField(TextField field, LocalTime defaultTime) {
        if (field == null) {
            return;
        }
        field.setEditable(false);
        field.setText(formatDisplayTime(defaultTime));
        field.setOnMouseClicked(e -> openTimePicker(field, defaultTime, "Select Time"));
    }

    private void setupVisibilityCombo() {
        visibilityCombo.getItems().addAll("Public Event", "Private (Join Code Required)");
        visibilityCombo.setValue("Public Event");

        visibilityCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean isPrivate = newVal != null && newVal.contains("Private");
            joinCodeContainer.setVisible(isPrivate);
            joinCodeContainer.setManaged(isPrivate);
            if (isPrivate && (joinCodeField.getText() == null || joinCodeField.getText().isEmpty())) {
                joinCodeField.setText(generateJoinCode());
            } else if (!isPrivate) {
                joinCodeField.setText("");
            }
        });
    }

    private String generateJoinCode() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder();
        java.util.Random rnd = new java.util.Random();
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private void setupCapacitySpinner() {
        capacitySpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 50000, 100, 10));
    }

    private void setupCategories() {
        categoryCombo.getItems().addAll(
            "Technology", "Business & Finance", "Arts & Culture",
            "Sports & Fitness", "Education", "Health & Wellness",
            "Music & Entertainment", "Networking", "Other"
        );
        categoryCombo.setValue("Technology");
    }

    @FXML
    public void handleBack() {
        try {
            com.gathergate.util.SceneManager.loadScene("dashboard.fxml", root.getScene().getWindow());
        } catch (java.io.IOException e) {
            logger.error("Error navigating back", e);
        }
    }

    @FXML
    public void handleSaveDraft() {
        if (eventTitleField.getText().isEmpty()) {
            showAlert("Error", "Please enter an event title before saving.", Alert.AlertType.ERROR);
            return;
        }

        if (startDatePicker.getValue() == null || endDatePicker.getValue() == null) {
            showAlert("Validation Error", "Please select start and end dates before saving draft.", Alert.AlertType.ERROR);
            return;
        }

        // Date Validation for Drafts
        if (startDatePicker.getValue().isBefore(LocalDate.now())) {
            showAlert("Validation Error", "The event start date cannot be in the past.", Alert.AlertType.ERROR);
            return;
        }
        Optional<LocalTime> startTimeOpt = parseSelectedTime(startTimeField.getText());
        Optional<LocalTime> endTimeOpt = parseSelectedTime(endTimeField.getText());
        if (startTimeOpt.isEmpty() || endTimeOpt.isEmpty()) {
            showAlert("Validation Error", "Please select start and end times before saving draft.", Alert.AlertType.ERROR);
            return;
        }

        LocalDateTime startDateTime = LocalDateTime.of(startDatePicker.getValue(), startTimeOpt.get());
        LocalDateTime endDateTime = LocalDateTime.of(endDatePicker.getValue(), endTimeOpt.get());
        if (!endDateTime.isAfter(startDateTime)) {
            showAlert("Validation Error", "End date/time must be after the start date/time.", Alert.AlertType.ERROR);
            return;
        }

        Event event = buildEventFromForm(Event.EventStatus.DRAFT);
        int id = EventDAO.createEvent(event);
        if (id > 0) {
            showAlert("Saved", "Event saved as draft!", Alert.AlertType.INFORMATION);
        } else {
            showAlert("Error", "Failed to save draft.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handlePublish() {
        if (!validateForm()) return;
        Event event = buildEventFromForm(Event.EventStatus.PUBLISHED);
        int eventId = EventDAO.createEvent(event);
        if (eventId > 0) {
            logger.info("Event created: {}", eventId);
            showAlert("Success", "Event published successfully.", Alert.AlertType.INFORMATION);
            try {
                // Navigate directly to the 'Events' portfolio after creation
                com.gathergate.util.SceneManager.loadScene("events.fxml", root.getScene().getWindow());
            } catch (java.io.IOException e) {
                logger.error("Error navigating to events list", e);
                handleBack(); // Fallback to safe back navigation
            }
        } else {
            showAlert("Error", "Failed to create event. Please try again.", Alert.AlertType.ERROR);
        }
    }

    @FXML
    public void handleAddTicket() {
        logger.info("Add ticket tier clicked");
        showAlert("Coming Soon", "Ticket tier management will be available soon.", Alert.AlertType.INFORMATION);
    }

    @FXML
    private void handleStartTimePicker() {
        openTimePicker(startTimeField, LocalTime.of(9, 0), "Set Start Time");
    }

    @FXML
    private void handleEndTimePicker() {
        openTimePicker(endTimeField, LocalTime.of(17, 0), "Set End Time");
    }

    private boolean validateForm() {
        if (eventTitleField.getText().trim().isEmpty()) {
            showAlert("Validation Error", "Please enter an event title.", Alert.AlertType.ERROR); return false;
        }
        if (startDatePicker.getValue() == null || endDatePicker.getValue() == null) {
            showAlert("Validation Error", "Please select start and end dates.", Alert.AlertType.ERROR); return false;
        }

        // Date Validation
        LocalDate today = LocalDate.now();
        if (startDatePicker.getValue().isBefore(today)) {
            showAlert("Validation Error", "The event start date cannot be in the past.", Alert.AlertType.ERROR);
            return false;
        }

        if (endDatePicker.getValue().isBefore(startDatePicker.getValue())) {
            showAlert("Validation Error", "The end date cannot be earlier than the start date.", Alert.AlertType.ERROR);
            return false;
        }

        Optional<LocalTime> startTimeOpt = parseSelectedTime(startTimeField.getText());
        Optional<LocalTime> endTimeOpt = parseSelectedTime(endTimeField.getText());
        if (startTimeOpt.isEmpty() || endTimeOpt.isEmpty()) {
            showAlert("Validation Error", "Please select both start and end times.", Alert.AlertType.ERROR);
            return false;
        }

        LocalDateTime startDateTime = LocalDateTime.of(startDatePicker.getValue(), startTimeOpt.get());
        LocalDateTime endDateTime = LocalDateTime.of(endDatePicker.getValue(), endTimeOpt.get());
        if (!endDateTime.isAfter(startDateTime)) {
            showAlert("Validation Error", "End date/time must be after the start date/time.", Alert.AlertType.ERROR);
            return false;
        }

        if (!inPersonCheckbox.isSelected() && !virtualCheckbox.isSelected()) {
            showAlert("Validation Error", "Please select an event type (In-Person or Virtual).", Alert.AlertType.ERROR); return false;
        }
        if (inPersonCheckbox.isSelected() && locationField.getText().trim().isEmpty()) {
            showAlert("Validation Error", "Please enter a venue location for in-person events.", Alert.AlertType.ERROR); return false;
        }
        return true;
    }

    private Event buildEventFromForm(Event.EventStatus status) {
        Event event = new Event();
        event.setOrganizerId(SessionManager.getCurrentUserId());
        event.setTitle(eventTitleField.getText().trim());
        event.setDescription(descriptionArea.getText().trim());

        LocalDate sd = startDatePicker.getValue();
        LocalTime startTime = parseSelectedTime(startTimeField.getText()).orElse(LocalTime.of(9, 0));
        event.setStartDate(LocalDateTime.of(sd, startTime));

        LocalDate ed = endDatePicker.getValue();
        LocalTime endTime = parseSelectedTime(endTimeField.getText()).orElse(LocalTime.of(17, 0));
        if (ed != null) {
            event.setEndDate(LocalDateTime.of(ed, endTime));
        }

        event.setVirtual(virtualCheckbox.isSelected());
        event.setLocation(locationField.getText().trim());
        event.setMaxCapacity(capacitySpinner.getValue() != null ? capacitySpinner.getValue() : 100);
        
        boolean isPriv = visibilityCombo.getValue() != null && visibilityCombo.getValue().contains("Private");
        event.setPrivate(isPriv);
        event.setJoinCode(isPriv ? joinCodeField.getText() : null);
        
        event.setStatus(status);
        return event;
    }

    private Optional<LocalTime> parseSelectedTime(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }

        String normalized = text.trim().toUpperCase(Locale.ENGLISH);
        try {
            return Optional.of(LocalTime.parse(normalized, DISPLAY_TIME_FORMATTER));
        } catch (Exception ignore) {
        }

        try {
            return Optional.of(LocalTime.parse(normalized, LEGACY_TIME_FORMATTER));
        } catch (Exception ignore) {
        }
        return Optional.empty();
    }

    private String formatDisplayTime(LocalTime time) {
        return time.format(DISPLAY_TIME_FORMATTER);
    }

    private void openTimePicker(TextField targetField, LocalTime fallback, String dialogTitle) {
        if (targetField == null || root == null || root.getScene() == null) {
            return;
        }

        LocalTime initialTime = parseSelectedTime(targetField.getText()).orElse(fallback);

        Spinner<Integer> hourSpinner = new Spinner<>(1, 12, toTwelveHour(initialTime.getHour()));
        hourSpinner.setEditable(true);
        hourSpinner.getStyleClass().addAll("spinner", "ios-time-wheel");

        Spinner<Integer> minuteSpinner = new Spinner<>(0, 59, initialTime.getMinute());
        minuteSpinner.setEditable(true);
        minuteSpinner.getStyleClass().addAll("spinner", "ios-time-wheel");
        minuteSpinner.setPromptText("MM");

        ComboBox<String> amPmCombo = new ComboBox<>();
        amPmCombo.getItems().addAll("AM", "PM");
        amPmCombo.setValue(initialTime.getHour() >= 12 ? "PM" : "AM");
        amPmCombo.getStyleClass().addAll("combo-box", "ios-time-meridiem");

        Label colon = new Label(":");
        colon.getStyleClass().add("ios-time-divider");
        Label previewLabel = new Label();
        previewLabel.getStyleClass().add("ios-time-preview");

        Runnable updatePreview = () -> {
            LocalTime selected = toLocalTime(hourSpinner.getValue(), minuteSpinner.getValue(), amPmCombo.getValue());
            previewLabel.setText("Selected: " + formatDisplayTime(selected));
        };

        hourSpinner.valueProperty().addListener((obs, o, n) -> updatePreview.run());
        minuteSpinner.valueProperty().addListener((obs, o, n) -> updatePreview.run());
        amPmCombo.valueProperty().addListener((obs, o, n) -> updatePreview.run());
        updatePreview.run();

        HBox timeRow = new HBox(10, hourSpinner, colon, minuteSpinner, amPmCombo);
        timeRow.setAlignment(Pos.CENTER);
        timeRow.getStyleClass().add("ios-time-row");

        VBox content = new VBox(12, timeRow, previewLabel);
        content.setAlignment(Pos.CENTER);
        content.getStyleClass().add("ios-time-box");

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(root.getScene().getWindow());
        dialog.setTitle(dialogTitle);
        dialog.setHeaderText("Choose a time");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getStyleClass().add("ios-time-dialog");

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            LocalTime selected = toLocalTime(hourSpinner.getValue(), minuteSpinner.getValue(), amPmCombo.getValue());
            targetField.setText(formatDisplayTime(selected));
        }
    }

    private int toTwelveHour(int hour24) {
        int h = hour24 % 12;
        return h == 0 ? 12 : h;
    }

    private LocalTime toLocalTime(Integer hour12, Integer minute, String amPm) {
        int safeHour12 = hour12 == null ? 12 : Math.max(1, Math.min(12, hour12));
        int safeMinute = minute == null ? 0 : Math.max(0, Math.min(59, minute));
        String safeMeridiem = amPm == null ? "AM" : amPm.toUpperCase(Locale.ENGLISH);

        int hour24 = safeHour12 % 12;
        if ("PM".equals(safeMeridiem)) {
            hour24 += 12;
        }
        return LocalTime.of(hour24, safeMinute);
    }

    private void showAlert(String title, String msg, Alert.AlertType type) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}
