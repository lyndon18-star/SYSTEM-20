package com.gathergate.controller;

import com.gathergate.dao.UserDAO;
import com.gathergate.model.User;
import com.gathergate.util.SceneManager;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.ImagePattern;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

public class ProfileController {
    private static final Logger logger = LoggerFactory.getLogger(ProfileController.class);
    private static final Pattern PHONE_ALLOWED_PATTERN = Pattern.compile("[0-9+()\\-\\s]{0,20}");

    @FXML private BorderPane root;
    @FXML private Circle profileCircle;
    @FXML private Region defaultAvatarGlyph;
    @FXML private Label usernameLabel;
    @FXML private Label fullNameLabel;
    @FXML private Label roleLabel;
    @FXML private Spinner<Integer> ageSpinner;
    @FXML private ComboBox<String> genderCombo;
    @FXML private TextArea bioArea;
    @FXML private TextField phoneField;

    private User currentUser;
    private String tempPicturePath;

    @FXML
    public void initialize() {
        currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) {
            handleBack();
            return;
        }

        User latestUser = UserDAO.getUserById(currentUser.getUserId());
        if (latestUser != null) {
            currentUser = latestUser;
            SessionManager.setCurrentUser(latestUser);
        }

        setupForm();
        loadUserData();
    }

    private void setupForm() {
        ageSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 120, 25));
        genderCombo.getItems().addAll("Male", "Female", "Non-binary", "Prefer not to say");
        if (phoneField != null) {
            UnaryOperator<TextFormatter.Change> phoneFilter = change ->
                PHONE_ALLOWED_PATTERN.matcher(change.getControlNewText()).matches() ? change : null;
            phoneField.setTextFormatter(new TextFormatter<>(phoneFilter));
        }
    }

    private void loadUserData() {
        usernameLabel.setText("@" + currentUser.getUsername());
        fullNameLabel.setText(currentUser.getFullName());
        roleLabel.setText(currentUser.getRole().toString());
        
        ageSpinner.getValueFactory().setValue(currentUser.getAge() > 0 ? currentUser.getAge() : 25);
        genderCombo.setValue(currentUser.getGender() != null ? currentUser.getGender() : "Prefer not to say");
        bioArea.setText(currentUser.getBio());
        phoneField.setText(currentUser.getPhone());

        loadProfileImage(currentUser.getProfilePicturePath());
    }

    private void loadProfileImage(String path) {
        boolean loaded = false;
        if (path != null && !path.isEmpty()) {
            File file = resolveProfileImageFile(path);
            if (file != null && file.exists()) {
                try {
                    Image img = new Image(file.toURI().toString(), false);
                    Image cropped = getCroppedImage(img);
                    if (cropped != null) {
                        profileCircle.setFill(new ImagePattern(cropped));
                        loaded = true;
                    }
                } catch (Exception ex) {
                    logger.warn("Could not load profile image at path: {}", path, ex);
                }
            }
        }

        if (!loaded) {
            applyDefaultAvatarFigure();
        }

        if (defaultAvatarGlyph != null) {
            defaultAvatarGlyph.setVisible(!loaded);
            defaultAvatarGlyph.setManaged(!loaded);
        }
    }

    private void applyDefaultAvatarFigure() {
        profileCircle.setFill(new LinearGradient(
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
        return new WritableImage(reader, (int)x, (int)y, (int)size, (int)size);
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

    @FXML
    private void handleUploadImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Profile Picture");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg")
        );
        
        File selectedFile = fileChooser.showOpenDialog(root.getScene().getWindow());
        if (selectedFile != null) {
            try {
                // Ensure upload directory exists
                Path uploadDir = Path.of(System.getProperty("user.dir"), "uploads", "profiles");
                Files.createDirectories(uploadDir);

                // Copy file to local storage with unique name
                String selectedName = selectedFile.getName();
                int dot = selectedName.lastIndexOf('.');
                String extension = dot >= 0 ? selectedName.substring(dot) : ".png";
                String fileName = "user_" + currentUser.getUserId() + "_" + System.currentTimeMillis() + extension;
                Path destination = uploadDir.resolve(fileName);
                Files.copy(selectedFile.toPath(), destination, StandardCopyOption.REPLACE_EXISTING);

                tempPicturePath = destination.toAbsolutePath().normalize().toString();
                loadProfileImage(tempPicturePath);

                currentUser.setProfilePicturePath(tempPicturePath);
                SessionManager.setCurrentUser(currentUser);
                if (!UserDAO.updateUser(currentUser)) {
                    showAlert("Warning", "Image preview updated, but saving to account failed.");
                }
                logger.info("Image uploaded to: {}", tempPicturePath);
            } catch (IOException e) {
                logger.error("Error uploading image", e);
                showAlert("Error", "Failed to upload image.");
            }
        }
    }

    @FXML
    private void handleSave() {
        String phoneInput = phoneField.getText() != null ? phoneField.getText().trim() : "";
        if (!isValidPhoneNumber(phoneInput)) {
            showAlert(
                "Validation Error",
                "Please enter a valid phone number (7 to 15 digits, optional +, spaces, dash, or parentheses).",
                Alert.AlertType.ERROR
            );
            phoneField.requestFocus();
            return;
        }

        currentUser.setAge(ageSpinner.getValue());
        currentUser.setGender(genderCombo.getValue());
        currentUser.setBio(bioArea.getText());
        currentUser.setPhone(phoneInput.isBlank() ? null : phoneInput);
        
        if (tempPicturePath != null) {
            currentUser.setProfilePicturePath(tempPicturePath);
        }

        if (UserDAO.updateUser(currentUser)) {
            showAlert("Success", "Global profile synchronized successfully.");
        } else {
            showAlert("Error", "Failed to save profile changes.");
        }
    }

    @FXML
    public void handleBack() {
        try {
            SceneManager.loadScene("dashboard.fxml", root.getScene().getWindow());
        } catch (IOException e) {
            logger.error("Error navigating back", e);
        }
    }

    private void showAlert(String title, String content) {
        showAlert(title, content, Alert.AlertType.INFORMATION);
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private boolean isValidPhoneNumber(String phone) {
        if (phone == null || phone.isBlank()) {
            return true;
        }

        String normalized = phone.replaceAll("[\\s()\\-]", "");
        if (normalized.startsWith("+")) {
            normalized = normalized.substring(1);
        }
        return normalized.matches("\\d{7,15}");
    }
}
