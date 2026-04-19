package com.gathergate.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.gathergate.dao.UserDAO;
import com.gathergate.model.User;
import com.gathergate.util.SceneManager;

import javafx.animation.Animation;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/**
 * Controller for Login screen
 */
public class LoginController {
    private static final Logger logger = LoggerFactory.getLogger(LoginController.class);

    private final List<Animation> backgroundAnimations = new ArrayList<>();
    private final List<Star> stars = new ArrayList<>();
    private final Random starRandom = new Random();

    private AnimationTimer starTimer;
    private long lastStarFrameNs = 0L;
    
    @FXML private StackPane rootPane;
    @FXML private VBox formContainer;
    @FXML private Label formTitle;
    @FXML private Label formSubtitle;
    @FXML private VBox loginForm;
    @FXML private VBox signupForm;

    @FXML private Pane backgroundPane;
    @FXML private Region nebulaBlob1;
    @FXML private Region nebulaBlob2;
    @FXML private Region nebulaBlob3;

    @FXML private Canvas starCanvas;
    
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordFieldVisible;
    @FXML private Button passwordToggleBtn;
    @FXML private CheckBox rememberMeCheckbox;
    @FXML private Hyperlink forgotPasswordLink;
    @FXML private Button loginBtn;
    @FXML private Button switchToSignupButton;
    
    @FXML private VBox forgotPasswordForm;
    @FXML private TextField resetEmailField;
    @FXML private PasswordField newPasswordField;
    @FXML private TextField newPasswordFieldVisible;
    @FXML private Button newPasswordToggleBtn;
    @FXML private PasswordField confirmNewPasswordField;
    @FXML private TextField confirmNewPasswordFieldVisible;
    @FXML private Button confirmNewPasswordToggleBtn;
    @FXML private Button resetBtn;
    @FXML private Hyperlink backToLoginFromResetBtn;
    
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField usernameField;
    @FXML private TextField signupEmailField;
    @FXML private PasswordField signupPasswordField;
    @FXML private TextField signupPasswordFieldVisible;
    @FXML private Button signupPasswordToggleBtn;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField confirmPasswordFieldVisible;
    @FXML private Button confirmPasswordToggleBtn;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private Button signupBtn;
    @FXML private Button switchToLoginButton;

    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
    private static final Pattern EMAIL_PATTERN = Pattern.compile(EMAIL_REGEX);

    @FXML
    public void initialize() {
        forgotPasswordLink.setOnAction(event -> handleForgotPassword());
        switchToSignupButton.setOnAction(event -> switchToSignup());
        switchToLoginButton.setOnAction(event -> switchToLogin());
        backToLoginFromResetBtn.setOnAction(event -> switchToLogin());
        
        // Setup password toggles
        setupPasswordToggle(passwordField, passwordFieldVisible, passwordToggleBtn);
        setupPasswordToggle(signupPasswordField, signupPasswordFieldVisible, signupPasswordToggleBtn);
        setupPasswordToggle(confirmPasswordField, confirmPasswordFieldVisible, confirmPasswordToggleBtn);
        setupPasswordToggle(newPasswordField, newPasswordFieldVisible, newPasswordToggleBtn);
        setupPasswordToggle(confirmNewPasswordField, confirmNewPasswordFieldVisible, confirmNewPasswordToggleBtn);

        // Populate role dropdown
        roleComboBox.getItems().addAll("Organizer", "Participant");
        roleComboBox.setValue("Organizer");

        setupLiveBackground();
        setupStarfield();

        if (rootPane != null) {
            rootPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene == null) {
                    stopLiveEffects();
                }
            });
        }
    }

    private void setupPasswordToggle(PasswordField pf, TextField tf, Button btn) {
        // Sync text between fields
        pf.textProperty().bindBidirectional(tf.textProperty());
        
        btn.setOnAction(event -> {
            if (pf.isVisible()) {
                pf.setVisible(false);
                pf.setManaged(false);
                tf.setVisible(true);
                tf.setManaged(true);
                btn.setText("Hide");
            } else {
                tf.setVisible(false);
                tf.setManaged(false);
                pf.setVisible(true);
                pf.setManaged(true);
                btn.setText("Show");
            }
        });
    }

    @FXML
    private void switchToSignup() {
        showForm(signupForm, "Create Account", "Create your account to join events faster.");
    }

    @FXML
    private void switchToLogin() {
        showForm(loginForm, "Welcome Back", "Sign in to continue to your dashboard.");
    }

    private void showForm(VBox targetForm, String title, String subtitle) {
        if (targetForm == null) {
            return;
        }

        VBox currentForm = getVisibleForm();
        if (currentForm == targetForm) {
            formTitle.setText(title);
            if (formSubtitle != null) {
                formSubtitle.setText(subtitle);
            }
            return;
        }

        Runnable showTarget = () -> {
            setFormVisible(loginForm, targetForm == loginForm);
            setFormVisible(signupForm, targetForm == signupForm);
            setFormVisible(forgotPasswordForm, targetForm == forgotPasswordForm);
            formTitle.setText(title);
            if (formSubtitle != null) {
                formSubtitle.setText(subtitle);
            }
            animateFormIn(targetForm);
        };

        if (currentForm != null) {
            animateFormOut(currentForm, showTarget);
        } else {
            showTarget.run();
        }
    }

    private VBox getVisibleForm() {
        if (forgotPasswordForm != null && forgotPasswordForm.isVisible()) return forgotPasswordForm;
        if (signupForm != null && signupForm.isVisible()) return signupForm;
        if (loginForm != null && loginForm.isVisible()) return loginForm;
        return null;
    }

    private void setFormVisible(VBox form, boolean visible) {
        if (form == null) return;
        form.setVisible(visible);
        form.setManaged(visible);
        form.setMouseTransparent(!visible);
    }

    private void animateFormOut(Node node, Runnable onFinished) {
        if (node == null) {
            if (onFinished != null) onFinished.run();
            return;
        }

        FadeTransition fade = new FadeTransition(Duration.millis(140), node);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setInterpolator(Interpolator.EASE_BOTH);

        TranslateTransition slide = new TranslateTransition(Duration.millis(140), node);
        slide.setFromY(0.0);
        slide.setToY(10.0);
        slide.setInterpolator(Interpolator.EASE_BOTH);

        fade.setOnFinished(e -> {
            node.setOpacity(1.0);
            node.setTranslateY(0.0);
            if (onFinished != null) onFinished.run();
        });

        slide.play();
        fade.play();
    }

    private void animateFormIn(Node node) {
        if (node == null) {
            return;
        }

        node.setOpacity(0.0);
        node.setTranslateY(10.0);

        FadeTransition fade = new FadeTransition(Duration.millis(220), node);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.setInterpolator(Interpolator.EASE_BOTH);

        TranslateTransition slide = new TranslateTransition(Duration.millis(220), node);
        slide.setFromY(10.0);
        slide.setToY(0.0);
        slide.setInterpolator(Interpolator.EASE_BOTH);

        slide.play();
        fade.play();
    }

    private void setupLiveBackground() {
        backgroundAnimations.clear();
        animateBlob(nebulaBlob1, 28, -18, 28, 0.0);
        animateBlob(nebulaBlob2, -24, 22, 34, 0.6);
        animateBlob(nebulaBlob3, 18, 26, 30, 1.2);
    }

    private void animateBlob(Region blob, double dx, double dy, double seconds, double delaySeconds) {
        if (blob == null) {
            return;
        }

        blob.setOpacity(0.86);

        TranslateTransition drift = new TranslateTransition(Duration.seconds(seconds), blob);
        drift.setFromX(0.0);
        drift.setFromY(0.0);
        drift.setToX(dx);
        drift.setToY(dy);
        drift.setAutoReverse(true);
        drift.setCycleCount(TranslateTransition.INDEFINITE);
        drift.setInterpolator(Interpolator.EASE_BOTH);
        drift.setDelay(Duration.seconds(delaySeconds));
        drift.play();
        backgroundAnimations.add(drift);

        FadeTransition fade = new FadeTransition(Duration.seconds(seconds * 0.85), blob);
        fade.setFromValue(0.70);
        fade.setToValue(0.92);
        fade.setAutoReverse(true);
        fade.setCycleCount(FadeTransition.INDEFINITE);
        fade.setInterpolator(Interpolator.EASE_BOTH);
        fade.setDelay(Duration.seconds(delaySeconds));
        fade.play();
        backgroundAnimations.add(fade);

        ScaleTransition scale = new ScaleTransition(Duration.seconds(seconds * 1.05), blob);
        scale.setFromX(1.0);
        scale.setFromY(1.0);
        scale.setToX(1.06);
        scale.setToY(1.06);
        scale.setAutoReverse(true);
        scale.setCycleCount(ScaleTransition.INDEFINITE);
        scale.setInterpolator(Interpolator.EASE_BOTH);
        scale.setDelay(Duration.seconds(delaySeconds));
        scale.play();
        backgroundAnimations.add(scale);
    }

    private void setupStarfield() {
        if (starCanvas == null || rootPane == null) {
            return;
        }

        starCanvas.widthProperty().bind(rootPane.widthProperty());
        starCanvas.heightProperty().bind(rootPane.heightProperty());

        rootPane.widthProperty().addListener((obs, oldV, newV) -> rebuildStars());
        rootPane.heightProperty().addListener((obs, oldV, newV) -> rebuildStars());
        rebuildStars();

        starTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (starCanvas == null) {
                    return;
                }

                if (lastStarFrameNs == 0L) {
                    lastStarFrameNs = now;
                    return;
                }

                double dt = (now - lastStarFrameNs) / 1_000_000_000.0;
                lastStarFrameNs = now;

                updateStars(dt);
                renderStars();
            }
        };
        starTimer.start();
    }

    private void rebuildStars() {
        if (starCanvas == null) {
            return;
        }

        double w = starCanvas.getWidth();
        double h = starCanvas.getHeight();
        if (w <= 0.0 || h <= 0.0) {
            return;
        }

        int target = (int) Math.round(220.0 * ((w * h) / (1200.0 * 700.0)));
        target = Math.max(160, Math.min(520, target));

        stars.clear();
        for (int i = 0; i < target; i++) {
            stars.add(Star.random(starRandom, w, h));
        }
    }

    private void updateStars(double dt) {
        if (starCanvas == null || stars.isEmpty()) {
            return;
        }

        double w = starCanvas.getWidth();
        double h = starCanvas.getHeight();

        for (Star s : stars) {
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.phase += s.twinkleSpeed * dt;

            double pad = 18.0;
            if (s.x < -pad) s.x = w + pad;
            if (s.x > w + pad) s.x = -pad;
            if (s.y < -pad) s.y = h + pad;
            if (s.y > h + pad) s.y = -pad;
        }
    }

    private void renderStars() {
        if (starCanvas == null) {
            return;
        }

        double w = starCanvas.getWidth();
        double h = starCanvas.getHeight();
        if (w <= 0.0 || h <= 0.0) {
            return;
        }

        GraphicsContext gc = starCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, w, h);

        for (Star s : stars) {
            double twinkle = 0.60 + (0.40 * Math.sin(s.phase));
            double alpha = clamp01(s.baseAlpha * twinkle);

            // Soft glow for larger stars
            if (s.r > 1.8) {
                gc.setGlobalAlpha(alpha * 0.20);
                gc.setFill(s.color);
                double gr = s.r * 6.5;
                gc.fillOval(s.x - gr, s.y - gr, gr * 2.0, gr * 2.0);
            }

            gc.setGlobalAlpha(alpha);
            gc.setFill(s.color);
            gc.fillOval(s.x - s.r, s.y - s.r, s.r * 2.0, s.r * 2.0);
        }

        gc.setGlobalAlpha(1.0);
    }

    private void stopLiveEffects() {
        if (starTimer != null) {
            starTimer.stop();
            starTimer = null;
        }
        lastStarFrameNs = 0L;

        for (Animation a : backgroundAnimations) {
            try {
                a.stop();
            } catch (Exception ignored) {
                // Best-effort cleanup
            }
        }
        backgroundAnimations.clear();
    }

    private static double clamp01(double v) {
        if (v < 0.0) return 0.0;
        if (v > 1.0) return 1.0;
        return v;
    }

    private static final class Star {
        double x;
        double y;
        double r;
        double vx;
        double vy;
        double baseAlpha;
        double twinkleSpeed;
        double phase;
        Color color;

        static Star random(Random random, double w, double h) {
            Star s = new Star();
            s.x = random.nextDouble() * w;
            s.y = random.nextDouble() * h;

            double depth = 0.35 + (random.nextDouble() * 0.95); // parallax factor
            s.r = 0.55 + (random.nextDouble() * 1.55 * depth);

            double speed = (6.0 + (random.nextDouble() * 28.0)) * depth; // px/s
            double angle = Math.toRadians(205.0 + (random.nextDouble() * 30.0)); // gentle down-left
            s.vx = Math.cos(angle) * speed;
            s.vy = Math.sin(angle) * speed;

            s.baseAlpha = 0.10 + (random.nextDouble() * 0.55);
            s.twinkleSpeed = 0.6 + (random.nextDouble() * 2.2);
            s.phase = random.nextDouble() * Math.PI * 2.0;

            double tint = random.nextDouble();
            if (tint < 0.14) {
                s.color = Color.rgb(255, 244, 214);
            } else if (tint < 0.28) {
                s.color = Color.rgb(214, 239, 255);
            } else {
                s.color = Color.rgb(248, 250, 252);
            }

            return s;
        }
    }

    @FXML
    private void handleLogin() {
        try {
            String email = emailField.getText().trim();
            String password = passwordField.getText();

            if (email.isEmpty() || password.isEmpty()) {
                showAlert("Error", "Please enter email and password", Alert.AlertType.ERROR);
                return;
            }

            if (!isValidEmail(email)) {
                showAlert("Error", "Invalid email format", Alert.AlertType.ERROR);
                return;
            }

            User user = UserDAO.getUserByEmailAndPassword(email, password);
            if (user != null) {
                logger.info("Authentication successful for user: " + email);
                SessionManager.setCurrentUser(user);
                
                // Navigate to dashboard
                try {
                    logger.info("Attempting to load dashboard.fxml");
                    SceneManager.loadScene("dashboard.fxml", loginBtn.getScene().getWindow());
                    logger.info("Dashboard loaded successfully for user: " + email);
                } catch (Exception e) {
                    logger.error("Critical error: Failed to load dashboard after successful login", e);
                    showAlert("Authentication Error", 
                              "Login was successful, but the main system could not be loaded.\n" +
                              "Error details: " + e.getMessage(), 
                              Alert.AlertType.ERROR);
                }
            } else {
                logger.warn("Authentication failed for email: " + email);
                showAlert("Login Failed", "Invalid email or password. Please try again.", Alert.AlertType.ERROR);
                passwordField.clear();
            }
        } catch (Exception e) {
            logger.error("Unexpected error during login", e);
            showAlert("Database Connection Error", 
                      "Could not connect to the system database. " +
                      "Please ensure MySQL is running and the 'gathergate' schema is set up. " +
                      "\n\nDetails: " + e.getLocalizedMessage(), 
                      Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleSignup() {
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        String username = usernameField.getText().trim();
        String email = signupEmailField.getText().trim();
        String password = signupPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        try {
            // Validation
            if (firstName.isEmpty() || lastName.isEmpty() || username.isEmpty() || email.isEmpty() || password.isEmpty()) {
                showAlert("Error", "Please fill in all required fields", Alert.AlertType.ERROR);
                return;
            }

            if (!isValidEmail(email)) {
                showAlert("Error", "Invalid email format", Alert.AlertType.ERROR);
                return;
            }

            if (username.length() < 4) {
                showAlert("Error", "Username must be at least 4 characters", Alert.AlertType.ERROR);
                return;
            }

            if (!password.equals(confirmPassword)) {
                showAlert("Error", "Passwords do not match", Alert.AlertType.ERROR);
                return;
            }

            if (password.length() < 6) {
                showAlert("Error", "Password must be at least 6 characters", Alert.AlertType.ERROR);
                return;
            }

            if (UserDAO.emailExists(email)) {
                showAlert("Error", "Email already registered", Alert.AlertType.ERROR);
                return;
            }

            if (UserDAO.usernameExists(username)) {
                showAlert("Error", "Username already taken", Alert.AlertType.ERROR);
                return;
            }

            // Determine role from dropdown
            String selectedRole = roleComboBox.getValue();
            if (selectedRole == null || selectedRole.isEmpty()) {
                showAlert("Error", "Please select a role (Organizer or Participant)", Alert.AlertType.ERROR);
                return;
            }
            User.UserRole userRole = selectedRole.equals("Organizer") 
                ? User.UserRole.ORGANIZER 
                : User.UserRole.ATTENDEE;

            // Create new user
            User newUser = new User(email, firstName, lastName, userRole);
            newUser.setUsername(username);

            if (UserDAO.createUser(newUser, password)) {
                logger.info("Account successfully created for: " + email);
                
                // Auto-login the newly created user
                User createdUser = UserDAO.getUserByEmailAndPassword(email, password);
                if (createdUser != null) {
                    logger.info("Auto-logging in new user: " + email);
                    SessionManager.setCurrentUser(createdUser);
                    
                    // Navigate to dashboard directly
                    try {
                        logger.info("Attempting to load dashboard.fxml after signup");
                        SceneManager.loadScene("dashboard.fxml", signupBtn.getScene().getWindow());
                        logger.info("Dashboard loaded successfully after signup for: " + email);
                    } catch (Exception e) {
                        logger.error("Critical error: Failed to load dashboard after successful signup", e);
                        showAlert("System Error", 
                                  "Your account was created successfully, but we couldn't load the main dashboard.\n" +
                                  "Please try logging in manually.\n\nError: " + e.getMessage(), 
                                  Alert.AlertType.ERROR);
                        switchToLogin();
                    }
                } else {
                    logger.error("Failed to retrieve user after successful creation: " + email);
                    showAlert("Account Created", 
                              "Your account has been created successfully! Please log in with your credentials to continue.", 
                              Alert.AlertType.INFORMATION);
                    clearSignupFields();
                    switchToLogin();
                }
            } else {
                logger.error("UserDAO.createUser returned false for email: " + email);
                showAlert("Registration Failed", 
                          "Could not create your account. This may be due to the email or username being already taken, or a temporary database issue.\n\nPlease try a different username or contact support if the problem persists.", 
                          Alert.AlertType.ERROR);
            }
        } catch (Exception e) {
            logger.error("Unexpected error during signup", e);
            showAlert("System Communication Error", 
                      "An unexpected error occurred while communicating with the database.\n\n" +
                      "Details: " + e.getLocalizedMessage(), 
                      Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleForgotPassword() {
        showForm(forgotPasswordForm, "Reset Password", "Set a new password for your account.");
    }

    @FXML
    private void handleResetPassword() {
        String email = resetEmailField.getText().trim();
        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmNewPasswordField.getText();

        if (email.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            showAlert("Error", "Please fill in all fields", Alert.AlertType.ERROR);
            return;
        }

        if (!isValidEmail(email)) {
            showAlert("Error", "Invalid email format", Alert.AlertType.ERROR);
            return;
        }

        if (newPassword.length() < 6) {
            showAlert("Error", "Password must be at least 6 characters", Alert.AlertType.ERROR);
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            showAlert("Error", "Passwords do not match", Alert.AlertType.ERROR);
            return;
        }

        try {
            if (!UserDAO.emailExists(email)) {
                showAlert("Error", "Email not found in our records", Alert.AlertType.ERROR);
                return;
            }

            if (UserDAO.updatePasswordByEmail(email, newPassword)) {
                showAlert("Success", "Password reset successfully! You can now log in with your new password.", Alert.AlertType.INFORMATION);
                resetEmailField.clear();
                newPasswordField.clear();
                confirmNewPasswordField.clear();
                switchToLogin();
            } else {
                showAlert("Error", "Failed to reset password. Please try again later.", Alert.AlertType.ERROR);
            }
        } catch (Exception e) {
            logger.error("Error during password reset", e);
            showAlert("Error", "An unexpected error occurred: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private boolean isValidEmail(String email) {
        return EMAIL_PATTERN.matcher(email).matches();
    }

    private void clearSignupFields() {
        firstNameField.clear();
        lastNameField.clear();
        usernameField.clear();
        signupEmailField.clear();
        signupPasswordField.clear();
        confirmPasswordField.clear();
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
