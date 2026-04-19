package com.gathergate.util;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * Utility for managing scene navigation
 */
public class SceneManager {
    private static final Logger logger = LoggerFactory.getLogger(SceneManager.class);
    private static final int DEFAULT_WIDTH = 1200;
    private static final int DEFAULT_HEIGHT = 700;
    private static final javafx.scene.paint.Color LIGHT_SCENE_FILL = javafx.scene.paint.Color.web("#eef4ff");
    private static final javafx.scene.paint.Color DARK_SCENE_FILL = javafx.scene.paint.Color.web("#0a1424");
    private static final java.util.prefs.Preferences THEME_PREFS = java.util.prefs.Preferences.userNodeForPackage(SceneManager.class);
    private static final String DARK_MODE_PREF_KEY = "gathergate_dark_mode";
    
    public static boolean isDarkMode = THEME_PREFS.getBoolean(DARK_MODE_PREF_KEY, false);
    private static final String DARK_CSS = "/css/dark.css";
    private static final String DEFAULT_CSS = "/css/styles.css";

    /**
     * Load a new scene with a smooth fade-in transition
     */
    public static void loadScene(String fxmlFile, Window window) throws IOException {
        String fxmlPath = "/fxml/" + fxmlFile;
        java.net.URL resource = SceneManager.class.getResource(fxmlPath);
        if (resource == null) {
            logger.error("FXML resource not found: " + fxmlPath);
            throw new IOException("FXML resource not found: " + fxmlPath);
        }

        try {
            FXMLLoader loader = new FXMLLoader(resource);
            javafx.scene.Parent root = loader.load();

            maybeInstallLiveBackground(root);
            Scene scene = new Scene(root, DEFAULT_WIDTH, DEFAULT_HEIGHT);
            
            applyTheme(scene);
            
            // PREVENT FLASHBANG: Set scene background fill and initial root opacity
            applySceneFill(scene);
            root.setOpacity(0.0);
            root.setScaleX(0.985);
            root.setScaleY(0.985);

            if (window instanceof Stage stage) {
                stage.setScene(scene);
                applyAppIcon(stage);
                
                // Website-like transition: fade + slight scale-in (350ms)
                FadeTransition fade = new FadeTransition(Duration.millis(350), root);
                fade.setFromValue(0.0);
                fade.setToValue(1.0);
                fade.setInterpolator(Interpolator.EASE_BOTH);

                ScaleTransition scale = new ScaleTransition(Duration.millis(350), root);
                scale.setFromX(0.985);
                scale.setFromY(0.985);
                scale.setToX(1.0);
                scale.setToY(1.0);
                scale.setInterpolator(Interpolator.EASE_OUT);

                ParallelTransition transition = new ParallelTransition(fade, scale);
                transition.play();
                
                logger.info("Successfully loaded scene with transition: " + fxmlFile);
            }
        } catch (Exception e) {
            logger.error("Failed to load FXML: " + fxmlFile, e);
            throw new IOException("Failed to load FXML " + fxmlFile + ": " + e.getMessage(), e);
        }
    }

    /**
     * Load a scene with custom dimensions
     */
    public static void loadScene(String fxmlFile, Window window, double width, double height) throws IOException {
        FXMLLoader loader = new FXMLLoader(SceneManager.class.getResource("/fxml/" + fxmlFile));
        javafx.scene.Parent root = loader.load();
        maybeInstallLiveBackground(root);

        Scene scene = new Scene(root, width, height);
        
        applyTheme(scene);
        
        if (window instanceof Stage) {
            Stage stage = (Stage) window;
            stage.setScene(scene);
            stage.setWidth(width);
            stage.setHeight(height);
            applyAppIcon(stage);
            logger.info("Loaded scene: {} with dimensions: {}x{}", fxmlFile, width, height);
        }
    }

    /**
     * Open a new window
     */
    public static Stage openNewWindow(String fxmlFile, String title) throws IOException {
        FXMLLoader loader = new FXMLLoader(SceneManager.class.getResource("/fxml/" + fxmlFile));
        javafx.scene.Parent root = loader.load();
        maybeInstallLiveBackground(root);

        Scene scene = new Scene(root, DEFAULT_WIDTH, DEFAULT_HEIGHT);
        
        applyTheme(scene);
        
        Stage stage = new Stage();
        stage.setTitle(title);
        stage.setScene(scene);
        applyAppIcon(stage);
        stage.show();
        
        logger.info("Opened new window: {}", fxmlFile);
        return stage;
    }

    private static void applyAppIcon(Stage stage) {
        if (stage == null || !stage.getIcons().isEmpty()) {
            return;
        }

        try {
            Image appIcon = new Image(SceneManager.class.getResourceAsStream("/images/gathergate-icon.png"));
            stage.getIcons().add(appIcon);
        } catch (Exception ignored) {
            // Optional: do not fail navigation/window creation if icon can't be loaded.
        }
    }

    public static void applyTheme(Scene scene) {
        if (scene == null) return;
        scene.getStylesheets().clear();
        
        // Always add default CSS
        java.net.URL defaultUrl = SceneManager.class.getResource(DEFAULT_CSS);
        if (defaultUrl != null) {
            scene.getStylesheets().add(defaultUrl.toExternalForm());
        }
        
        // Add Dark Mode CSS if enabled
        if (isDarkMode) {
            java.net.URL darkUrl = SceneManager.class.getResource(DARK_CSS);
            if (darkUrl != null) {
                String darkForm = darkUrl.toExternalForm();
                if (!scene.getStylesheets().contains(darkForm)) {
                    scene.getStylesheets().add(darkForm);
                }
            }
        }

        applySceneFill(scene);
        if (scene.getRoot() != null) {
            scene.getRoot().applyCss();
            scene.getRoot().requestLayout();
        }
    }

    public static void setDarkMode(boolean enabled, Scene scene) {
        isDarkMode = enabled;
        THEME_PREFS.putBoolean(DARK_MODE_PREF_KEY, enabled);
        applyTheme(scene);
    }

    private static void applySceneFill(Scene scene) {
        if (scene == null) {
            return;
        }
        scene.setFill(isDarkMode ? DARK_SCENE_FILL : LIGHT_SCENE_FILL);
    }

    private static void maybeInstallLiveBackground(javafx.scene.Parent root) {
        if (root == null) {
            return;
        }

        if (root.getStyleClass().contains("login-root")) {
            return;
        }

        if (root instanceof javafx.scene.layout.Pane pane) {
            GalaxyBackground.installIfNeeded(pane);
        }
    }
}
