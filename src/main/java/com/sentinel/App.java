package com.sentinel;

import javafx.application.Platform;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.concurrent.CompletableFuture;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        Platform.setImplicitExit(false);

        // HEADER
        Label logo = new Label("⬡");
        logo.setStyle("-fx-text-fill: #42A5F5; -fx-font-size: 30px;");

        Label title = new Label("SENTINEL");
        title.setFont(Font.font("Footlight MT Light", FontWeight.BOLD, 32));
        title.setTextFill(Color.WHITE);

        HBox header = new HBox(12, logo, title);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(20));

        // WELCOME SECTION
        Label heading = new Label("Your Digital Security Assistant");
        heading.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        heading.setTextFill(Color.WHITE);

        Label subtitle = new Label(
                "Verify messages before you trust them."
        );
        subtitle.setTextFill(Color.LIGHTGRAY);

        VBox welcome = new VBox(8, heading, subtitle);
        welcome.setPadding(new Insets(15, 20, 20, 20));

        // SCREENSHOT SECTION
        Label screenshotTitle = new Label("SCREENSHOT ANALYSIS");
        screenshotTitle.setStyle("-fx-text-fill: white; -fx-font-size: 15px;");

        Label screenshotDescription =
                new Label("Capture or upload a message for analysis.");

        screenshotDescription.setTextFill(Color.LIGHTGRAY);

        Button captureButton = new Button("Capture Screen");
        Button uploadButton = new Button("Upload Image");

        HBox screenshotButtons = new HBox(12, captureButton, uploadButton);

        VBox screenshotCard = new VBox(
                15,
                screenshotTitle,
                screenshotDescription,
                screenshotButtons
        );

        // TEXT SECTION
        Label textTitle = new Label("TEXT ANALYSIS");
        textTitle.setStyle("-fx-text-fill: white; -fx-font-size: 15px;");

        Label textDescription =
                new Label("Paste a message you want to verify.");

        textDescription.setTextFill(Color.LIGHTGRAY);

        TextArea messageInput = new TextArea();
        messageInput.setPromptText("Paste your message here...");
        messageInput.setPrefRowCount(4);
        messageInput.setWrapText(true);

        Button analyseButton = new Button("Analyse Message");

        VBox textCard = new VBox(
                15,
                textTitle,
                textDescription,
                messageInput,
                analyseButton
        );

        // CARD STYLING
        String cardStyle =
                "-fx-background-color: #252A34;" +
                        "-fx-background-radius: 12;";

        screenshotCard.setStyle(cardStyle);
        textCard.setStyle(cardStyle);

        screenshotCard.setPadding(new Insets(20));
        textCard.setPadding(new Insets(20));

        // FOOTER
        Button historyButton = new Button("Recent Activity");
        Button settingsButton = new Button("Settings");

        HBox footer = new HBox(15, historyButton, settingsButton);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(20));

        // MAIN LAYOUT
        VBox root = new VBox(
                header,
                welcome,
                screenshotCard,
                textCard,
                footer
        );

        root.setPadding(new Insets(10));
        root.setSpacing(15);
        root.setStyle("-fx-background-color: #171B24;");

        Scene scene = new Scene(root, 650, 750);

        stage.setTitle("Sentinel");
        stage.setScene(scene);
        stage.setMinWidth(550);
        stage.setMinHeight(650);

        stage.setOnCloseRequest(event -> {
            event.consume();
            stage.hide();
        });

        CompletableFuture.runAsync(PythonConnector::ensureServiceReady)
                .exceptionally(error -> {
                    Platform.runLater(() -> {
                        Alert alert = new Alert(Alert.AlertType.WARNING);
                        alert.setTitle("Analysis Service Unavailable");
                        alert.setHeaderText("Sentinel could not start its Python service");
                        Throwable cause = error.getCause() == null ? error : error.getCause();
                        alert.setContentText(cause.getMessage());
                        alert.show();
                    });
                    return null;
                });

        new FloatingLauncher(stage).show();
    }

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void stop() {
        PythonServiceManager.stop();
    }
}
