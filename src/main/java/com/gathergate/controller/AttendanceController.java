package com.gathergate.controller;

import java.io.IOException;
import com.gathergate.util.SceneManager;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AttendanceController {
    private static final Logger logger = LoggerFactory.getLogger(AttendanceController.class);

    @FXML private BorderPane root;
    @FXML private Button     backBtn;
    @FXML private Label      attendanceCountLabel;
    @FXML private TextField  searchField;
    @FXML private TableView<?> attendeesTable;
    @FXML private TableColumn<Object, ?> colMessage;

    @FXML
    public void initialize() {
        logger.info("Attendance Controller initialized");
        setupTable();
    }

    private void setupTable() {
        attendeesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        for (TableColumn<?, ?> col : attendeesTable.getColumns()) {
            col.setReorderable(false);
            col.setSortable(false);
        }
        
        // Action column for Messaging
        if (colMessage != null) {
            @SuppressWarnings("unchecked")
            TableColumn<Object, Object> messageCol = (TableColumn<Object, Object>) (TableColumn<?, ?>) colMessage;
            messageCol.setCellFactory(col -> new TableCell<>() {
                @Override protected void updateItem(Object item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) { setGraphic(null); return; }
                    Button msgBtn = new Button("Message");
                    msgBtn.getStyleClass().addAll("btn-primary", "btn-mini");
                    msgBtn.setOnAction(e -> {
                        try {
                            SceneManager.loadScene("messenger.fxml", root.getScene().getWindow());
                        } catch (Exception ex) {
                            logger.error("Error navigating to messenger", ex);
                        }
                    });
                    setGraphic(msgBtn);
                }
            });
        }
        
        if (attendanceCountLabel != null) attendanceCountLabel.setText("0 records");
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
