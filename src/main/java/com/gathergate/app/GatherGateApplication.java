package com.gathergate.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * Main application entry point for GatherGate Event Management System
 */
public class GatherGateApplication extends Application {
    private static final Logger logger = LoggerFactory.getLogger(GatherGateApplication.class);
    private static final String TITLE = "GatherGate - Event Management System";
    private static final int WIDTH = 1200;
    private static final int HEIGHT = 700;

    @Override
    public void start(Stage primaryStage) {
        try {
            try {
                Files.createDirectories(Paths.get("logs"));
            } catch (Exception ignored) {
                // Best-effort: logging should still work in console even if the folder can't be created.
            }

            try {
                Image appIcon = new Image(getClass().getResourceAsStream("/images/gathergate-icon.png"));
                primaryStage.getIcons().add(appIcon);
            } catch (Exception ignored) {
                // Icon is optional; do not block app launch if the asset can't be loaded.
            }

            logger.info("Starting GatherGate Application");
            
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Scene scene = new Scene(loader.load(), WIDTH, HEIGHT);
            
            // Load CSS styling
            com.gathergate.util.SceneManager.applyTheme(scene);
            
            primaryStage.setTitle(TITLE);
            primaryStage.setScene(scene);
            primaryStage.setWidth(WIDTH);
            primaryStage.setHeight(HEIGHT);
            primaryStage.setResizable(true);
            primaryStage.setOnCloseRequest(event -> {
                logger.info("Closing GatherGate Application");
                System.exit(0);
            });
            
            primaryStage.show();
            logger.info("GatherGate Application Started Successfully");
        } catch (IOException e) {
            logger.error("Failed to load FXML file", e);
            System.exit(1);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
