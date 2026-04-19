package com.gathergate.controller;

import java.io.IOException;
import java.io.File;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.gathergate.dao.UserDAO;
import com.gathergate.model.User;
import com.gathergate.util.SceneManager;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.ImagePattern;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;

public class SettingsController {
    private static final Logger logger = LoggerFactory.getLogger(SettingsController.class);
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$",
        Pattern.CASE_INSENSITIVE
    );

    @FXML private BorderPane root;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField emailField;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private Circle settingsAvatarCircle;
    @FXML private Region settingsAvatarGlyph;
    @FXML private Label accountNameLabel;
    @FXML private Label accountRoleLabel;

    private User currentUser;

    @FXML
    public void initialize() {
        if (!SessionManager.isLoggedIn()) return;
        currentUser = SessionManager.getCurrentUser();

        User refreshed = UserDAO.getUserById(currentUser.getUserId());
        if (refreshed != null) {
            currentUser = refreshed;
            SessionManager.setCurrentUser(refreshed);
        }
        
        loadUserData();
        
        
        

        logger.info("Settings Controller initialized for user: {}", currentUser.getEmail());
    }

    private void loadUserData() {
        firstNameField.setText(currentUser.getFirstName());
        lastNameField.setText(currentUser.getLastName());
        emailField.setText(currentUser.getEmail());
        if (accountNameLabel != null) {
            accountNameLabel.setText(currentUser.getFullName());
        }
        if (accountRoleLabel != null) {
            String username = currentUser.getUsername() != null ? currentUser.getUsername() : "user";
            accountRoleLabel.setText("@" + username + " | " + formatRoleLabel(currentUser.getRole()));
        }
        loadProfileAvatar(currentUser.getProfilePicturePath());
    }

    @FXML
    public void handleUpdateProfile() {
        String firstName = firstNameField.getText() != null ? firstNameField.getText().trim() : "";
        String lastName = lastNameField.getText() != null ? lastNameField.getText().trim() : "";
        String email = emailField.getText() != null ? emailField.getText().trim() : "";

        if (!validateProfileInputs(firstName, lastName, email)) {
            return;
        }

        currentUser.setFirstName(firstName);
        currentUser.setLastName(lastName);
        currentUser.setEmail(email);

        if (UserDAO.updateUser(currentUser)) {
            SessionManager.setCurrentUser(currentUser);
            loadUserData();
            showInfo("Profile Updated", "Your executive profile has been successfully synchronized.");
        } else {
            showError("Update Failed", "Could not update profile information. Please try again.");
        }
    }


    private void applyTheme() {
        com.gathergate.util.SceneManager.applyTheme(root.getScene());
    }


    @FXML
    public void handleUpdateSecurity() {
        String currentPass = currentPasswordField.getText();
        String newPass = newPasswordField.getText();

        if (currentPass.isEmpty() || newPass.isEmpty()) {
            showError("Security Incomplete", "Please provide both current and new credentials.");
            return;
        }

        // Verify current password via DAO
        if (!UserDAO.verifyPassword(currentUser.getUserId(), currentPass)) {
            showError("Verification Failed", "The current password provided is incorrect.");
            return;
        }
        
        // Proceed with update
        if (UserDAO.updatePassword(currentUser.getUserId(), newPass)) {
            showInfo("Security Updated", "Your system access keys have been successfully rotated.");
            currentPasswordField.clear();
            newPasswordField.clear();
        } else {
            showError("Update Failure", "Security synchronization failed. Please try again later.");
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

    private void showInfo(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void loadProfileAvatar(String path) {
        boolean loaded = false;
        if (path != null && !path.isBlank()) {
            File file = resolveProfileImageFile(path);
            if (file != null && file.exists()) {
                try {
                    Image image = new Image(file.toURI().toString(), false);
                    Image cropped = getCroppedImage(image);
                    if (cropped != null) {
                        settingsAvatarCircle.setFill(new ImagePattern(cropped));
                        loaded = true;
                    }
                } catch (Exception e) {
                    logger.warn("Unable to load account settings avatar: {}", path, e);
                }
            }
        }

        if (!loaded) {
            applyDefaultAvatar();
        }
        if (settingsAvatarGlyph != null) {
            settingsAvatarGlyph.setVisible(!loaded);
            settingsAvatarGlyph.setManaged(!loaded);
        }
    }

    private void applyDefaultAvatar() {
        if (settingsAvatarCircle == null) {
            return;
        }
        settingsAvatarCircle.setFill(new LinearGradient(
            0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#dce7fb")),
            new Stop(1, Color.web("#c4d5f1"))
        ));
    }

    private Image getCroppedImage(Image image) {
        if (image == null || image.isError() || image.getPixelReader() == null) {
            return null;
        }
        double width = image.getWidth();
        double height = image.getHeight();
        if (width <= 1 || height <= 1) {
            return null;
        }
        double size = Math.min(width, height);
        double x = (width - size) / 2;
        double y = (height - size) / 2;
        PixelReader reader = image.getPixelReader();
        return new WritableImage(reader, (int) x, (int) y, (int) size, (int) size);
    }

    private File resolveProfileImageFile(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        File direct = new File(path);
        if (direct.exists()) {
            return direct;
        }

        String normalized = path.replace("\\", File.separator).replace("/", File.separator);
        File normalizedFile = new File(normalized);
        if (normalizedFile.exists()) {
            return normalizedFile;
        }

        File fromWorkDir = new File(System.getProperty("user.dir"), normalized);
        if (fromWorkDir.exists()) {
            return fromWorkDir;
        }
        return direct;
    }

    private String formatRoleLabel(User.UserRole role) {
        if (role == null) {
            return "Member";
        }
        String raw = role.name().toLowerCase();
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    private boolean validateProfileInputs(String firstName, String lastName, String email) {
        if (firstName.isBlank()) {
            showError("Validation Error", "First name is required.");
            firstNameField.requestFocus();
            return false;
        }
        if (lastName.isBlank()) {
            showError("Validation Error", "Last name is required.");
            lastNameField.requestFocus();
            return false;
        }
        if (email.isBlank()) {
            showError("Validation Error", "Email is required.");
            emailField.requestFocus();
            return false;
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            showError("Validation Error", "Please enter a valid email address format.");
            emailField.requestFocus();
            return false;
        }

        boolean changedEmail = currentUser.getEmail() == null || !email.equalsIgnoreCase(currentUser.getEmail().trim());
        if (changedEmail && UserDAO.emailExists(email)) {
            showError("Validation Error", "That email is already registered. Please use another one.");
            emailField.requestFocus();
            return false;
        }
        return true;
    }
}
