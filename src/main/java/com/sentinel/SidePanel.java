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

        Label logo = new Label("⬡");

        logo.setStyle(
                "-fx-text-fill: #42A5F5;" +
                        "-fx-font-size: 30px;"
        );

        Label title = new Label("SENTINEL");

        title.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        title.setTextFill(Color.WHITE);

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

        heading.setFont(Font.font("Arial", FontWeight.BOLD, 19));
        heading.setTextFill(Color.WHITE);
        heading.setWrapText(true);

        Label subtitle = new Label(
                "Verify messages before you trust them."
        );

        subtitle.setTextFill(Color.LIGHTGRAY);
        subtitle.setWrapText(true);

        VBox welcome = new VBox(8, heading, subtitle);

        welcome.setPadding(new Insets(15, 0, 20, 0));

        // SCREENSHOT ANALYSIS

        Label screenshotTitle = new Label("SCREENSHOT ANALYSIS");

        screenshotTitle.setStyle(
                "-fx-text-fill: white;" +
                        "-fx-font-size: 15px;"
        );

        Label screenshotDescription = new Label(
                "Capture or upload a message for analysis."
        );

        screenshotDescription.setTextFill(Color.LIGHTGRAY);
        screenshotDescription.setWrapText(true);

        // SCREENSHOT BUTTONS

        Button captureButton = new Button("Capture Screen");
        Button uploadButton = new Button("Upload Image");
        Button addMoreButton = new Button("＋ Add More Screenshots");

        styleButton(captureButton);
        styleButton(uploadButton);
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
                captureButton,
                uploadButton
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

                    Alert alert = new Alert(Alert.AlertType.ERROR);

                    alert.setTitle("Transmission Failed");
                    alert.setHeaderText("Could not send input to Python.");

                    alert.setContentText(error.getMessage());

                    alert.showAndWait();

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
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Identity Check");
            alert.setHeaderText("Identity analysis is not connected yet");
            alert.setContentText("The account details are ready to be entered, but Sentinel's identity comparison service has not been implemented yet.");
            alert.showAndWait();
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

        // FOOTER

        Button historyButton = new Button("Recent Activity");
        Button settingsButton = new Button("Settings");

        styleButton(historyButton);
        styleButton(settingsButton);

        settingsButton.setOnAction(event -> {
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Beta Access");
            dialog.setHeaderText("Sentinel beta access code");
            dialog.setContentText("Enter the access code shared with beta testers. Leave blank to clear it:");
            dialog.showAndWait().ifPresent(BetaAccessCodeStore::saveAccessCode);
        });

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
                "-fx-background-color: #171B24;" +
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
                "-fx-background-color: #222222;" +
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
                "-fx-background-color: #252A34;" +
                        "-fx-background-radius: 12;"
        );
    }

    // BUTTON STYLING

    private void styleButton(Labeled button) {

        button.setStyle(
                "-fx-background-color: #E0E0E0;" +
                        "-fx-background-radius: 5;" +
                        "-fx-text-fill: #222222;" +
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
