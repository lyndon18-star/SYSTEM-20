package com.gathergate.controller;

import java.io.IOException;
import com.gathergate.util.SceneManager;
import javafx.fxml.FXML;
import javafx.scene.layout.BorderPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VendorsController {
    private static final Logger logger = LoggerFactory.getLogger(VendorsController.class);
    @FXML private BorderPane root;

    @FXML
    public void initialize() {
        logger.info("Vendors Controller initialized");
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
