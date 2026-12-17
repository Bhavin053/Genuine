package com.sentinel;

import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.image.PixelFormat;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class SidePanel {

    private final Stage mainStage;
    private Stage panelStage;

    private final List<BufferedImage> capturedScreenshots =
            new ArrayList<>();

    public SidePanel(Stage mainStage) {
        this.mainStage = mainStage;
    }

    public void show() {

        // SCREEN DIMENSIONS

        Rectangle2D screen = Screen.getPrimary().getVisualBounds();

        double panelWidth = screen.getWidth() * 0.25;
        double panelHeight = screen.getHeight() * 0.85;

        // CREATE PANEL

        panelStage = new Stage();

        panelStage.initStyle(StageStyle.TRANSPARENT);
        panelStage.setAlwaysOnTop(true);

        // HEADER

        ImageView logo = new ImageView(new javafx.scene.image.Image(App.class.getResourceAsStream("/genuine-logo.jpg")));
        logo.setFitWidth(38); logo.setFitHeight(38); logo.setPreserveRatio(true);



        Label title = new Label("Genuine");

        title.setFont(Font.font("Footlight MT Light", 24));
        title.setTextFill(Color.web("#78cce2"));

        Button closeButton = new Button("×");

        closeButton.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 24px;" +
                        "-fx-cursor: hand;"
        );

        closeButton.setOnAction(event -> panelStage.hide());

        Region headerSpacer = new Region();

        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        HBox header = new HBox(
                12, logo, title, headerSpacer, closeButton
        );

        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(15, 0, 15, 0));

        // WELCOME SECTION

        Label heading = new Label(
                "Your Digital Security Assistant"
        );

        heading.setFont(Font.font("Footlight MT Light", 21));
        heading.setTextFill(Color.WHITE);
        heading.setWrapText(true);

        Label subtitle = new Label(
                "Verify messages before you trust them."
        );

        subtitle.setTextFill(Color.web("#78cce2"));
        subtitle.setWrapText(true);

        VBox welcome = new VBox(8, heading, subtitle);

        welcome.setPadding(new Insets(15, 0, 20, 0));

        // SCREENSHOT ANALYSIS

        Label screenshotTitle = new Label("SCREENSHOT ANALYSIS");

        screenshotTitle.setStyle(
                "-fx-text-fill: #e4eff0;" +
                        "-fx-font-size: 15px;"
        );

        Label screenshotDescription = new Label(
                "Capture or upload a message for analysis."
        );

        screenshotDescription.setTextFill(Color.web("#e4eff0"));
        screenshotDescription.setWrapText(true);

        // SCREENSHOT BUTTONS

        Button captureButton = new Button();
        ImageView cameraIcon = new ImageView(new javafx.scene.image.Image(App.class.getResourceAsStream("/genuine-camera.png")));
        cameraIcon.setFitWidth(56); cameraIcon.setFitHeight(56); cameraIcon.setPreserveRatio(true);
        captureButton.setGraphic(cameraIcon);
        captureButton.setTooltip(new Tooltip("Take a screenshot"));
        Button addMoreButton = new Button("+");
        addMoreButton.setTooltip(new Tooltip("Add another screenshot"));

        styleButton(captureButton);
        styleButton(addMoreButton);

        // SCREENSHOT COLLECTION

        VBox screenshotPreviews = new VBox(12);

        VBox previewBox = new VBox(
                10,
                screenshotPreviews
        );

        previewBox.setVisible(false);
        previewBox.setManaged(false);

        // ADD MORE BUTTON VISIBILITY

        addMoreButton.setVisible(false);
        addMoreButton.setManaged(false);

        // SCREENSHOT CAPTURE FUNCTION

        Runnable captureScreenshot = () -> {

            panelStage.hide();

            ScreenshotCapture screenshotCapture =
                    new ScreenshotCapture(

                            // Screenshot successfully captured
                            image -> {

                                capturedScreenshots.add(image);

                                StackPane screenshotPreview =
                                        createScreenshotPreview(
                                                image,
                                                screenshotPreviews,
                                                previewBox
                                        );

                                screenshotPreviews.getChildren().add(
                                        screenshotPreview
                                );

                                previewBox.setVisible(true);
                                previewBox.setManaged(true);

                                addMoreButton.setVisible(true);
                                addMoreButton.setManaged(true);

                                panelStage.show();
                                panelStage.toFront();
                            },

                            // Screenshot selection cancelled
                            () -> {

                                panelStage.show();
                                panelStage.toFront();
                            }
                    );

            screenshotCapture.start();
        };

        // SCREENSHOT BUTTON ACTIONS

        captureButton.setOnAction(event ->
                captureScreenshot.run()
        );

        addMoreButton.setOnAction(event ->
                captureScreenshot.run()
        );

        // SCREENSHOT BUTTON LAYOUT

        HBox screenshotButtons = new HBox(
                10,
                captureButton
        );

        screenshotButtons.setAlignment(Pos.CENTER_LEFT);

        // SCREENSHOT CARD

        VBox screenshotCard = new VBox(
                15,
                screenshotTitle,
                screenshotDescription,
                screenshotButtons,
                addMoreButton,
                previewBox
        );

        styleCard(screenshotCard);

        // TEXT ANALYSIS

        Label textTitle = new Label("TEXT ANALYSIS");

        textTitle.setStyle(
                "-fx-text-fill: white;" +
                        "-fx-font-size: 15px;"
        );

        Label textDescription = new Label(
                "Enter the sender's details and paste the message you received."
        );

        textDescription.setTextFill(Color.LIGHTGRAY);
        textDescription.setWrapText(true);

        // USERNAME / EMAIL INPUT

        TextField senderInput = new TextField();

        senderInput.setPromptText("Enter Username or Email");
        senderInput.setMaxWidth(Double.MAX_VALUE);

        // MESSAGE BODY INPUT

        TextArea messageInput = new TextArea();

        messageInput.setPromptText("Paste the message here");
        messageInput.setPrefRowCount(6);
        messageInput.setWrapText(true);
        messageInput.setMaxWidth(Double.MAX_VALUE);

        // ANALYSE BUTTON

        Button analyseButton = new Button("Analyse Message");

        styleButton(analyseButton);

        // SINGLE ANALYSIS ACTION

        analyseButton.setOnAction(event -> {

            String message = messageInput.getText().trim();
            String sender = senderInput.getText().trim();

            // CHECK INPUT

            if (message.isEmpty() && capturedScreenshots.isEmpty()) {

                Alert alert = new Alert(Alert.AlertType.WARNING);

                alert.setTitle("No Input");
                alert.setHeaderText("Nothing to analyse");

                alert.setContentText(
                        "Please provide a message or capture a screenshot."
                );

                alert.showAndWait();

                return;
            }

            // SELECT ANALYSIS METHOD

            analyseButton.setDisable(true);
            analyseButton.setText("Sending...");

            CompletableFuture<String> analysisTask;

            if (!message.isEmpty()) {

                // MESSAGE TAKES PRIORITY

                analysisTask = PythonConnector.analyseMessageAsync(
                        sender, message
                );

            } else {

                // SCREENSHOT-ONLY ANALYSIS

                analysisTask = PythonConnector.analyseScreenshotsAsync(
                        capturedScreenshots
                );
            }

            // HANDLE RESPONSE

            analysisTask.thenAccept(response -> {

                if (message.isEmpty()) {
                    try {
                        ScreenshotHistory.save(new ArrayList<>(capturedScreenshots));
                    } catch (Exception storageError) {
                        javafx.application.Platform.runLater(() -> new Alert(Alert.AlertType.ERROR,
                                "Analysis succeeded, but screenshot history could not be saved: " + storageError.getMessage()).show());
                    }
                }

                javafx.application.Platform.runLater(() -> {

                    analyseButton.setDisable(false);
                    analyseButton.setText("Analyse Message");

                    Alert alert = new Alert(Alert.AlertType.INFORMATION);

                    alert.setTitle("Analysis Transmission");
                    alert.setHeaderText("Input sent successfully!");

                    alert.setContentText(response);

                    alert.showAndWait();

                });

            }).exceptionally(error -> {

                javafx.application.Platform.runLater(() -> {

                    analyseButton.setDisable(false);
                    analyseButton.setText("Analyse Message");

                    showTransmissionError(error);

                });

                return null;
            });

        });
        // TEXT CARD

        VBox textCard = new VBox(
                15,
                textTitle,
                textDescription,
                senderInput,
                messageInput,
                analyseButton
        );

        styleCard(textCard);

        // IDENTITY COMPARISON INPUTS
        TextField firstUsername = new TextField();
        firstUsername.setPromptText("User info");
        TextField firstPlatform = new TextField();
        firstPlatform.setPromptText("Platform name");
        TextField firstHandle = new TextField();
        firstHandle.setPromptText("@handle");

        Label compareLabel = new Label("Compare them with");
        compareLabel.setTextFill(Color.LIGHTGRAY);
        compareLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        TextField secondUsername = new TextField();
        secondUsername.setPromptText("Other user's info");
        TextField secondPlatform = new TextField();
        secondPlatform.setPromptText("Other platform name");
        TextField secondHandle = new TextField();
        secondHandle.setPromptText("Other @handle");

        Label identityTitle = new Label("UNIQUE IDENTITY CHECK");
        identityTitle.setStyle("-fx-text-fill: white; -fx-font-size: 15px;");
        Label identityDescription = new Label(
                "Check an account or compare profiles across social platforms.");
        identityDescription.setTextFill(Color.LIGHTGRAY);
        identityDescription.setWrapText(true);

        Button identityAnalyseButton = new Button("Analyse Identity");
        styleButton(identityAnalyseButton);
        identityAnalyseButton.setOnAction(event -> {
            identityAnalyseButton.setDisable(true);
            identityAnalyseButton.setText("Comparing...");
            PythonConnector.compareIdentityAsync(firstUsername.getText(), firstPlatform.getText(), firstHandle.getText(),
                    secondUsername.getText(), secondPlatform.getText(), secondHandle.getText())
                    .whenComplete((result, error) -> javafx.application.Platform.runLater(() -> {
                        identityAnalyseButton.setDisable(false);
                        identityAnalyseButton.setText("Analyse Identity");
                        Alert alert = new Alert(error == null ? Alert.AlertType.INFORMATION : Alert.AlertType.ERROR);
                        alert.setTitle("Identity Check");
                        alert.setHeaderText(error == null ? "Profile comparison" : "Comparison failed");
                        alert.setContentText(error == null ? result : error.getMessage());
                        alert.getDialogPane().setPrefWidth(520);
                        alert.showAndWait();
                    }));
        });

        VBox identityCard = new VBox(15, identityTitle, identityDescription,
                firstUsername, firstPlatform, firstHandle, compareLabel,
                secondUsername, secondPlatform, secondHandle, identityAnalyseButton);
        styleCard(identityCard);
        identityCard.setVisible(false);
        identityCard.setManaged(false);

        // MODE SWITCH AT THE BOTTOM OF THE PANEL
        ToggleGroup modeGroup = new ToggleGroup();
        ToggleButton cybersecurityMode = new ToggleButton("Cybersecurity Check");
        ToggleButton identityMode = new ToggleButton("Unique Identity Check");
        cybersecurityMode.setToggleGroup(modeGroup);
        identityMode.setToggleGroup(modeGroup);
        cybersecurityMode.setSelected(true);
        styleButton(cybersecurityMode);
        styleButton(identityMode);
        cybersecurityMode.setMaxWidth(Double.MAX_VALUE);
        identityMode.setMaxWidth(Double.MAX_VALUE);
        HBox modeSwitch = new HBox(8, cybersecurityMode, identityMode);
        HBox.setHgrow(cybersecurityMode, Priority.ALWAYS);
        HBox.setHgrow(identityMode, Priority.ALWAYS);
        modeSwitch.setAlignment(Pos.CENTER);

        modeGroup.selectedToggleProperty().addListener((observable, oldValue, selected) -> {
            boolean showIdentity = selected == identityMode;
            screenshotCard.setVisible(!showIdentity);
            screenshotCard.setManaged(!showIdentity);
            textCard.setVisible(!showIdentity);
            textCard.setManaged(!showIdentity);
            identityCard.setVisible(showIdentity);
            identityCard.setManaged(showIdentity);
            welcome.setVisible(!showIdentity);
            welcome.setManaged(!showIdentity);
        });

        applyInterfacePreference(screenshotCard, textCard);

        // FOOTER

        Button historyButton = new Button("Recent Activity");
        Button settingsButton = new Button("Settings");

        styleButton(historyButton);
        styleButton(settingsButton);

        settingsButton.setOnAction(event -> showSettings(screenshotCard, textCard));
        historyButton.setOnAction(event -> showScreenshotHistory());

        HBox footer = new HBox(
                12, historyButton, settingsButton
        );

        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(20, 0, 10, 0));

        // MAIN CONTENT

        VBox content = new VBox(15, welcome, screenshotCard, textCard, identityCard);

        content.setFillWidth(true);

        // SCROLLABLE CONTENT

        ScrollPane scrollPane = new ScrollPane(content);

        scrollPane.setFitToWidth(true);

        scrollPane.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        scrollPane.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );

        scrollPane.setPannable(true);

        scrollPane.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-background: transparent;"
        );

        // MAIN LAYOUT

        VBox root = new VBox(
                15,
                header,
                scrollPane,
                modeSwitch,
                footer
        );

        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        root.setPadding(new Insets(20));

        root.setStyle(
                "-fx-background-color: #002439;" +
                        "-fx-background-radius: 18 0 0 18;"
        );

        // WINDOW

        Scene scene = new Scene(root, panelWidth, panelHeight);

        scene.setFill(Color.TRANSPARENT);

        panelStage.setScene(scene);

        panelStage.setWidth(panelWidth);
        panelStage.setHeight(panelHeight);

        panelStage.setX(screen.getMaxX() - panelWidth);

        panelStage.setY(
                screen.getMinY() +
                        (screen.getHeight() - panelHeight) / 2
        );

        panelStage.show();
    }

    private void showTransmissionError(Throwable error) {
        StringBuilder details = new StringBuilder();
        Throwable cause = error;
        while (cause != null) {
            if (details.length() > 0) details.append("\nCaused by: ");
            details.append(cause.getClass().getName());
            if (cause.getMessage() != null && !cause.getMessage().isBlank()) {
                details.append(": ").append(cause.getMessage());
            }
            cause = cause.getCause();
        }
        TextArea detailText = new TextArea(details.toString());
        detailText.setEditable(false);
        detailText.setWrapText(true);
        detailText.setPrefRowCount(8);
        detailText.setPrefColumnCount(48);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Transmission Failed");
        alert.setHeaderText("Could not send the screenshot or message.");
        alert.getDialogPane().setContent(detailText);
        alert.getDialogPane().setPrefWidth(620);
        alert.showAndWait();
    }

    private void showScreenshotHistory() {
        Stage history = new Stage();
        history.initOwner(panelStage);
        history.setTitle("Genuine Recent Activities");
        VBox entries = new VBox(12);
        entries.setPadding(new Insets(18));
        entries.setStyle("-fx-background-color: #002439; -fx-font-family: 'Footlight MT Light';");
        ScrollPane scroll = new ScrollPane(entries);
        scroll.setFitToWidth(true);
        Runnable refresh = () -> {
            entries.getChildren().clear();
            try {
                List<ScreenshotHistory.Entry> saved = ScreenshotHistory.list();
                if (saved.isEmpty()) entries.getChildren().add(new Label("No analyzed screenshots saved yet."));
                for (ScreenshotHistory.Entry entry : saved) {
                    ImageView image = new ImageView(convertToFxImage(entry.image()));
                    image.setFitWidth(340); image.setFitHeight(230); image.setPreserveRatio(true);
                    Label timestamp = new Label(entry.savedAt());
                    Button delete = new Button("Delete"); styleButton(delete);
                    delete.setOnAction(e -> { try { ScreenshotHistory.delete(entry.id()); refreshHistoryLater(history); } catch (Exception ex) { new Alert(Alert.AlertType.ERROR, ex.getMessage()).show(); } });
                    VBox row = new VBox(8, timestamp, image, delete);
                    row.setPadding(new Insets(12)); row.setStyle("-fx-background-color: #005066; -fx-background-radius: 10;");
                    entries.getChildren().add(row);
                }
            } catch (Exception ex) { entries.getChildren().add(new Label("Could not load screenshot history: " + ex.getMessage())); }
        };
        entries.getProperties().put("refreshHistory", refresh);
        refresh.run();
        history.setScene(new Scene(scroll, 410, 600));
        history.show();
    }

    private void refreshHistoryLater(Stage history) {
        Object callback = history.getScene().getRoot() instanceof ScrollPane pane
                ? ((VBox) pane.getContent()).getProperties().get("refreshHistory") : null;
        if (callback instanceof Runnable refresh) refresh.run();
    }

    private void showSettings(VBox screenshotCard, VBox textCard) {
        Stage settings = new Stage();
        settings.initOwner(panelStage);
        settings.setTitle("Genuine Settings");
        Label title = new Label("Settings");
        title.setFont(Font.font("Footlight MT Light", 24));
        Button beta = new Button("Beta Test");
        Button customize = new Button("Customize");
        styleButton(beta); styleButton(customize);
        VBox page = new VBox(16, title, beta, customize);
        page.setPadding(new Insets(24));
        page.setStyle("-fx-background-color: #002439; -fx-font-family: 'Footlight MT Light';");
        beta.setOnAction(e -> {
            Label betaTitle = new Label("Beta Test");
            betaTitle.setFont(Font.font("Footlight MT Light", 24));
            Label instructions = new Label("Enter the beta access code shared with you.");
            instructions.setWrapText(true);
            TextField codeInput = new TextField(BetaAccessCodeStore.getAccessCode());
            codeInput.setPromptText("Beta access code");
            Label saveStatus = new Label();
            saveStatus.setTextFill(Color.web("#78cce2"));
            Button saveCode = new Button("Save Code");
            Button clearCode = new Button("Clear Code");
            Button back = new Button("Back");
            styleButton(saveCode); styleButton(clearCode); styleButton(back);
            saveCode.setOnAction(saveEvent -> {
                BetaAccessCodeStore.saveAccessCode(codeInput.getText());
                saveStatus.setText("Beta access code saved.");
            });
            clearCode.setOnAction(clearEvent -> {
                BetaAccessCodeStore.saveAccessCode("");
                codeInput.clear();
                saveStatus.setText("Beta access code cleared.");
            });
            back.setOnAction(backEvent -> settings.getScene().setRoot(page));
            VBox betaPage = new VBox(14, betaTitle, instructions, codeInput,
                    new HBox(8, saveCode, clearCode), saveStatus, back);
            betaPage.setPadding(new Insets(24));
            betaPage.setStyle("-fx-background-color: #002439; -fx-font-family: 'Footlight MT Light';");
            settings.getScene().setRoot(betaPage);
        });
        customize.setOnAction(e -> {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.initOwner(settings);
            dialog.setTitle("Customize Interface");
            ToggleGroup choices = new ToggleGroup();
            RadioButton removeText = new RadioButton("Remove Text Portion");
            RadioButton removeScreenshot = new RadioButton("Remove Screenshot Portion");
            RadioButton defaultView = new RadioButton("Default Interface");
            removeText.setToggleGroup(choices); removeScreenshot.setToggleGroup(choices); defaultView.setToggleGroup(choices);
            String choice = java.util.prefs.Preferences.userNodeForPackage(SidePanel.class).get("interface_mode", "default");
            (choice.equals("no-text") ? removeText : choice.equals("no-screenshot") ? removeScreenshot : defaultView).setSelected(true);
            VBox options = new VBox(14, removeText, removeScreenshot, defaultView);
            options.setPadding(new Insets(16));
            dialog.getDialogPane().setContent(options);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.APPLY, ButtonType.CANCEL);
            dialog.showAndWait().filter(ButtonType.APPLY::equals).ifPresent(result -> {
                String selected = removeText.isSelected() ? "no-text" : removeScreenshot.isSelected() ? "no-screenshot" : "default";
                java.util.prefs.Preferences.userNodeForPackage(SidePanel.class).put("interface_mode", selected);
                applyInterfacePreference(screenshotCard, textCard);
            });
        });
        settings.setScene(new Scene(page, 360, 240));
        settings.show();
    }

    private void applyInterfacePreference(VBox screenshotCard, VBox textCard) {
        String mode = java.util.prefs.Preferences.userNodeForPackage(SidePanel.class).get("interface_mode", "default");
        screenshotCard.setVisible(!mode.equals("no-screenshot"));
        screenshotCard.setManaged(!mode.equals("no-screenshot"));
        textCard.setVisible(!mode.equals("no-text"));
        textCard.setManaged(!mode.equals("no-text"));
    }

    // CREATE INDIVIDUAL SCREENSHOT PREVIEW

    private StackPane createScreenshotPreview(
            BufferedImage image,
            VBox screenshotPreviews,
            VBox previewBox) {

        // IMAGE

        ImageView screenshotPreview = new ImageView(
                convertToFxImage(image)
        );

        screenshotPreview.setFitWidth(250);
        screenshotPreview.setFitHeight(180);
        screenshotPreview.setPreserveRatio(true);
        screenshotPreview.setSmooth(true);

        // DARK OVERLAY

        Region darkOverlay = new Region();

        darkOverlay.setStyle(
                "-fx-background-color: rgba(50, 50, 50, 0.65);" +
                        "-fx-background-radius: 5;"
        );

        darkOverlay.setVisible(false);
        darkOverlay.setMouseTransparent(true);

        // DELETE BUTTON

        Button deleteButton = new Button("✕");

        deleteButton.setStyle(
                "-fx-background-color: #002439;" +
                        "-fx-background-radius: 50%;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 18px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 0;" +
                        "-fx-alignment: center;" +
                        "-fx-min-width: 30px;" +
                        "-fx-min-height: 30px;" +
                        "-fx-max-width: 30px;" +
                        "-fx-max-height: 30px;" +
                        "-fx-cursor: hand;"
        );

        deleteButton.setVisible(false);

        // IMAGE CONTAINER

        StackPane imageContainer = new StackPane(
                screenshotPreview,
                darkOverlay,
                deleteButton
        );

        StackPane.setAlignment(deleteButton, Pos.TOP_RIGHT);
        StackPane.setMargin(deleteButton, new Insets(5));

        // HOVER EFFECT

        imageContainer.setOnMouseEntered(event -> {

            darkOverlay.setVisible(true);
            deleteButton.setVisible(true);

        });

        imageContainer.setOnMouseExited(event -> {

            darkOverlay.setVisible(false);
            deleteButton.setVisible(false);

        });

        // INDIVIDUAL DELETE FUNCTIONALITY

        deleteButton.setOnAction(event -> {

            capturedScreenshots.remove(image);

            screenshotPreviews.getChildren().remove(imageContainer);

            if (capturedScreenshots.isEmpty()) {

                previewBox.setVisible(false);
                previewBox.setManaged(false);

            }

        });

        return imageContainer;
    }

    // CARD STYLING

    private void styleCard(VBox card) {

        card.setPadding(new Insets(20));

        card.setStyle(
                "-fx-background-color: #005066; -fx-font-family: 'Footlight MT Light';" +
                        "-fx-background-radius: 12;"
        );
    }

    // BUTTON STYLING

    private void styleButton(Labeled button) {

        button.setStyle(
                "-fx-background-color: #78cce2;" +
                        "-fx-background-radius: 5;" +
                        "-fx-text-fill: #002439;" +
                        "-fx-font-size: 12px;" +
                        "-fx-cursor: hand;"
        );

        button.setPadding(new Insets(8, 10, 8, 10));
    }

    // CONVERT BUFFERED IMAGE TO JAVAFX IMAGE

    private WritableImage convertToFxImage(BufferedImage image) {

        int width = image.getWidth();
        int height = image.getHeight();

        WritableImage writableImage =
                new WritableImage(width, height);

        writableImage.getPixelWriter().setPixels(
                0,
                0,
                width,
                height,
                PixelFormat.getIntArgbInstance(),
                image.getRGB(0, 0, width, height, null, 0, width),
                0,
                width
        );

        return writableImage;
    }
}
