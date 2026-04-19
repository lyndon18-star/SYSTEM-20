package com.gathergate.controller;

import com.gathergate.dao.MessageDAO;
import com.gathergate.dao.UserDAO;
import com.gathergate.model.Message;
import com.gathergate.model.User;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.scene.shape.Circle;
import javafx.scene.paint.ImagePattern;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import java.util.ArrayList;
import com.gathergate.util.SceneManager;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;

public class MessengerController {
    private static final Logger logger = LoggerFactory.getLogger(MessengerController.class);

    @FXML private ListView<User> contactsList;
    @FXML private Label chatHeaderName;
    @FXML private Circle chatHeaderAvatarCircle;
    @FXML private Region chatHeaderAvatarGlyph;
    @FXML private ScrollPane messagesScrollPane;
    @FXML private VBox messagesContainer;
    @FXML private TextField messageInputField;
    @FXML private TextField searchUserInput;
    @FXML private VBox root;
    @FXML private Button backBtn;
    
    private User currentUser;
    private User selectedContact;
    private List<User> allUsers = new ArrayList<>();
    private List<User> chattedUsers = new ArrayList<>();

    private static final String UPLOADS_DIR = System.getProperty("user.dir") + File.separator + "uploads" + File.separator + "messages" + File.separator;

    @FXML
    public void initialize() {
        if (!SessionManager.isLoggedIn()) return;
        currentUser = SessionManager.getCurrentUser();
        applyDefaultChatHeaderAvatar();
        if (chatHeaderAvatarGlyph != null) {
            chatHeaderAvatarGlyph.setVisible(true);
            chatHeaderAvatarGlyph.setManaged(true);
        }

        // Ensure upload directory exists
        File dir = new File(UPLOADS_DIR);
        if (!dir.exists()) dir.mkdirs();

        allUsers = UserDAO.getAllOtherUsers(currentUser.getUserId());
        chattedUsers = UserDAO.getChattedUsers(currentUser.getUserId());
        setupContactsList();
        
        searchUserInput.textProperty().addListener((obs, oldVal, newVal) -> filterContacts(newVal));
        filterContacts(""); // Start clean/empty

        // Auto-scroll to bottom
        messagesContainer.heightProperty().addListener((observable, oldValue, newValue) -> 
            messagesScrollPane.setVvalue(1.0));
            
        // Check for preselected recipient from Registrations/Dashboard links
        handlePreselection();
    }

    private void handlePreselection() {
        int targetId = SessionManager.getPreselectedRecipientId();
        if (targetId <= 0) return;
        
        logger.info("Handling message preselection for userId: {}", targetId);
        
        // Find user among loaded data or fetch if needed
        User target = allUsers.stream()
            .filter(u -> u.getUserId() == targetId)
            .findFirst()
            .orElse(null);
            
        if (target == null) {
            target = UserDAO.getUserById(targetId);
            if (target != null) allUsers.add(target);
        }
        
        if (target != null) {
            final User finalTarget = target;
            // Force it into the chatted list if not there so it shows up in "Recent"
            if (!chattedUsers.contains(target)) {
                chattedUsers.add(0, target);
                filterContacts("");
            }
            
            // Auto-select in the list
            Platform.runLater(() -> {
                contactsList.getSelectionModel().select(finalTarget);
                contactsList.scrollTo(finalTarget);
            });
        }
        
        SessionManager.clearPreselection();
    }

    private void filterContacts(String query) {
        contactsList.getItems().clear();
        if (query == null || query.trim().isEmpty()) {
            contactsList.getItems().addAll(chattedUsers);
            return;
        }
        String lowerQuery = query.toLowerCase().trim();
        for (User u : allUsers) {
            String fullName = (u.getFirstName() + " " + u.getLastName()).toLowerCase();
            String username = u.getUsername() != null ? u.getUsername().toLowerCase() : "";
            if (fullName.contains(lowerQuery) || username.contains(lowerQuery)) {
                contactsList.getItems().add(u);
            }
        }
    }

    private void setupContactsList() {
        contactsList.setCellFactory(cell -> new ListCell<User>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle(null);
                } else {
                    setStyle(null);
                    HBox mainBox = new HBox(12);
                    mainBox.setAlignment(Pos.CENTER_LEFT);
                    mainBox.getStyleClass().add("contact-card");

                    StackPane avatarShell = new StackPane();
                    avatarShell.getStyleClass().add("contact-avatar-shell");
                    Circle avatar = new Circle(18);
                    avatar.getStyleClass().add("contact-avatar");
                    applyDefaultContactAvatarFill(avatar);
                    Region avatarGlyph = new Region();
                    avatarGlyph.getStyleClass().add("contact-avatar-figure");

                    boolean hasProfileImage = applyAvatarImage(avatar, user.getProfilePicturePath());
                    avatarGlyph.setVisible(!hasProfileImage);
                    avatarGlyph.setManaged(!hasProfileImage);
                    avatarShell.getChildren().addAll(avatar, avatarGlyph);
                    
                    VBox nameBox = new VBox(2);
                    Label name = new Label(user.getFirstName() + " " + user.getLastName());
                    name.getStyleClass().add("contact-name");
                    Label emailRole = new Label(user.getRole().toString() + " | @" + user.getUsername());
                    emailRole.getStyleClass().add("contact-meta");
                    nameBox.getChildren().addAll(name, emailRole);
                    
                    javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
                    HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
                    
                    Button msgBtn = new Button("Message");
                    msgBtn.getStyleClass().add("contact-action");
                    msgBtn.setOnAction(e -> {
                        contactsList.getSelectionModel().select(user);
                    });
                    
                    mainBox.getChildren().addAll(avatarShell, nameBox, spacer, msgBtn);
                    setGraphic(mainBox);
                }
            }
        });

        contactsList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                selectedContact = newVal;
                chatHeaderName.setText("Messaging: " + selectedContact.getFirstName() + " " + selectedContact.getLastName());
                updateChatHeaderAvatar(selectedContact);
                loadMessages();
            }
        });
    }

    @FXML
    private void handleRefresh() {
        if (selectedContact != null) {
            loadMessages();
        }
    }

    private void loadMessages() {
        if (selectedContact == null) return;
        messagesContainer.getChildren().clear();
        
        List<Message> history = MessageDAO.getMessagesBetween(currentUser.getUserId(), selectedContact.getUserId());
        for (Message msg : history) {
            addMessageBubble(msg);
        }
    }

    @FXML
    private void handleSend() {
        if (selectedContact == null) {
            showError("Please select a contact to message.");
            return;
        }

        String text = messageInputField.getText().trim();
        if (text.isEmpty()) return;

        Message msg = new Message(currentUser.getUserId(), selectedContact.getUserId(), text, null, null);
        if (MessageDAO.sendMessage(msg)) {
            // Need to set sentAt for display, simulate it roughly
            msg.setSentAt(java.time.LocalDateTime.now());
            addMessageBubble(msg);
            messageInputField.clear();
            messageInputField.requestFocus();
            
            // Add to chattedUsers if not present so it shows up in "Recent Chats"
            boolean exists = chattedUsers.stream().anyMatch(u -> u.getUserId() == selectedContact.getUserId());
            if (!exists) {
                chattedUsers.add(0, selectedContact);
                if (searchUserInput.getText().trim().isEmpty()) {
                    filterContacts(""); // refresh the UI with new recent
                }
            }
        } else {
            showError("Failed to send message.");
        }
    }

    @FXML
    private void handleAttachFile() {
        if (selectedContact == null) {
            showError("Please select a contact to message.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select File to Attach");
        File file = fileChooser.showOpenDialog(messagesScrollPane.getScene().getWindow());
        
        if (file != null) {
            try {
                String fileName = file.getName();
                String extension = "";
                int i = fileName.lastIndexOf('.');
                if (i > 0) extension = fileName.substring(i);
                
                String newFileName = System.currentTimeMillis() + extension;
                Path destination = Paths.get(UPLOADS_DIR, newFileName);
                Files.copy(file.toPath(), destination, StandardCopyOption.REPLACE_EXISTING);
                
                Message msg = new Message(currentUser.getUserId(), selectedContact.getUserId(), "(File Attachment)", destination.toString(), fileName);
                if (MessageDAO.sendMessage(msg)) {
                    msg.setSentAt(java.time.LocalDateTime.now());
                    addMessageBubble(msg);
                } else {
                    showError("Failed to save attachment message.");
                }
            } catch (IOException e) {
                logger.error("File upload failed", e);
                showError("Could not upload file: " + e.getMessage());
            }
        }
    }

    private void addMessageBubble(Message msg) {
        int activeUserId = currentUser != null ? currentUser.getUserId() : SessionManager.getCurrentUserId();
        boolean isMine = (msg.getSenderId() == activeUserId);
        
        VBox bubbleBox = new VBox(4);
        bubbleBox.getStyleClass().add("msg-bubble");
        bubbleBox.getStyleClass().add(isMine ? "msg-mine" : "msg-theirs");
        
        if (msg.getFileAttachmentPath() != null && !msg.getFileAttachmentPath().isEmpty()) {
            HBox fileBox = new HBox(12);
            fileBox.getStyleClass().add("msg-file-box");
            fileBox.setAlignment(Pos.CENTER_LEFT);
            
            Label fileIcon = new Label("[FILE]");
            fileIcon.getStyleClass().add("msg-file-icon");
            
            VBox fileDet = new VBox(2);
            Label nameLbl = new Label(msg.getFileName());
            nameLbl.getStyleClass().add("msg-file-name");
            
            Hyperlink openLink = new Hyperlink("Download");
            openLink.getStyleClass().add("msg-file-link");
            openLink.setOnAction(e -> openFile(msg.getFileAttachmentPath()));
            
            fileDet.getChildren().addAll(nameLbl, openLink);
            fileBox.getChildren().addAll(fileIcon, fileDet);
            bubbleBox.getChildren().add(fileBox);
        } else {
            Label textLbl = new Label(msg.getContent());
            textLbl.setWrapText(true);
            textLbl.getStyleClass().add("msg-text");
            bubbleBox.getChildren().add(textLbl);
        }
        
        // Timestamp
        String timeStr = msg.getSentAt() != null ? msg.getSentAt().format(DateTimeFormatter.ofPattern("MMM dd, HH:mm")) : "Just now";
        Label timeLbl = new Label(timeStr);
        timeLbl.getStyleClass().add("msg-time");
        bubbleBox.getChildren().add(timeLbl);
        
        HBox row = new HBox();
        row.getStyleClass().add("msg-row");
        row.getStyleClass().add(isMine ? "msg-row-mine" : "msg-row-theirs");
        row.setAlignment(isMine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        if (isMine) {
            row.getChildren().add(bubbleBox);
        } else {
            row.setSpacing(8);
            row.getChildren().addAll(createMessageAvatarNode(selectedContact), bubbleBox);
        }
        
        messagesContainer.getChildren().add(row);
    }

    private void updateChatHeaderAvatar(User contact) {
        if (chatHeaderAvatarCircle == null) {
            return;
        }
        boolean loaded = contact != null && applyAvatarImage(chatHeaderAvatarCircle, contact.getProfilePicturePath());
        if (!loaded) {
            applyDefaultChatHeaderAvatar();
        }
        if (chatHeaderAvatarGlyph != null) {
            chatHeaderAvatarGlyph.setVisible(!loaded);
            chatHeaderAvatarGlyph.setManaged(!loaded);
        }
    }

    private StackPane createMessageAvatarNode(User user) {
        StackPane avatarShell = new StackPane();
        avatarShell.getStyleClass().add("msg-avatar-shell");
        Circle avatarCircle = new Circle(12);
        avatarCircle.getStyleClass().add("msg-avatar");
        applyDefaultMessageAvatarFill(avatarCircle);
        Region avatarGlyph = new Region();
        avatarGlyph.getStyleClass().add("msg-avatar-figure");

        boolean hasAvatar = user != null && applyAvatarImage(avatarCircle, user.getProfilePicturePath());
        avatarGlyph.setVisible(!hasAvatar);
        avatarGlyph.setManaged(!hasAvatar);
        avatarShell.getChildren().addAll(avatarCircle, avatarGlyph);
        return avatarShell;
    }

    private boolean applyAvatarImage(Circle avatarCircle, String picturePath) {
        if (avatarCircle == null || picturePath == null || picturePath.isBlank()) {
            return false;
        }
        try {
            File imageFile = resolveProfileImageFile(picturePath);
            if (imageFile == null || !imageFile.exists()) {
                return false;
            }
            Image image = new Image(imageFile.toURI().toString(), false);
            Image cropped = getCroppedImage(image);
            if (cropped == null) {
                return false;
            }
            avatarCircle.setFill(new ImagePattern(cropped));
            return true;
        } catch (Exception ex) {
            logger.debug("Unable to load avatar image for path: {}", picturePath, ex);
            return false;
        }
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

    private void applyDefaultChatHeaderAvatar() {
        if (chatHeaderAvatarCircle == null) {
            return;
        }
        chatHeaderAvatarCircle.setFill(new LinearGradient(
            0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#dce7fb")),
            new Stop(1, Color.web("#c4d5f1"))
        ));
    }

    private void applyDefaultContactAvatarFill(Circle avatarCircle) {
        if (avatarCircle == null) {
            return;
        }
        avatarCircle.setFill(new LinearGradient(
            0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#dce7fb")),
            new Stop(1, Color.web("#c4d5f1"))
        ));
    }

    private void applyDefaultMessageAvatarFill(Circle avatarCircle) {
        if (avatarCircle == null) {
            return;
        }
        avatarCircle.setFill(new LinearGradient(
            0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#d7e4fa")),
            new Stop(1, Color.web("#c3d5f0"))
        ));
    }

    private void openFile(String path) {
        try {
            File file = new File(path);
            if (file.exists()) {
                java.awt.Desktop.getDesktop().open(file);
            } else {
                showError("File no longer exists: " + path);
            }
        } catch (Exception e) {
            logger.error("Failed to open file", e);
            showError("Could not open file.");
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

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        alert.show();
    }
}
