package com.sentinel;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;

public class App extends Application {
    private FloatingLauncher floatingLauncher;
    private Button startButton;
    private Button terminateButton;
    private Label status;

    @Override public void start(Stage stage) {
        Platform.setImplicitExit(false);
        ImageView logo = new ImageView(new Image(App.class.getResourceAsStream("/genuine-logo.jpg")));
        logo.setFitWidth(104); logo.setFitHeight(104); logo.setPreserveRatio(true);
        Label title = new Label("Genuine");
        title.setFont(Font.font("Footlight MT Light", 38));
        title.setTextFill(Color.web("#78cce2"));
        Label about = new Label("A careful second look at suspicious messages and online identities.");
        about.setWrapText(true); about.setMaxWidth(430);
        about.setTextFill(Color.web("#e4eff0"));
        about.setFont(Font.font("Footlight MT Light", 20));
        status = new Label("Genuine is not running");
        status.setTextFill(Color.web("#78cce2"));
        Button tutorial = new Button("Tutorial?");
        startButton = new Button("Start Genuine");
        terminateButton = new Button("Terminate Genuine");
        for (Button b : new Button[]{tutorial, startButton, terminateButton}) {
            b.setFont(Font.font("Footlight MT Light", 17));
            b.setStyle("-fx-background-color: #78cce2; -fx-text-fill: #002439; -fx-background-radius: 9; -fx-padding: 10 18; -fx-cursor: hand;");
        }
        terminateButton.setVisible(false); terminateButton.setManaged(false);
        tutorial.setOnAction(e -> showTutorial(stage));
        startButton.setOnAction(e -> startGenuine(stage));
        terminateButton.setOnAction(e -> terminateGenuine());
        Region spacer = new Region(); VBox.setVgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(12, tutorial, startButton);
        actions.setAlignment(Pos.CENTER_RIGHT);
        HBox terminateRow = new HBox(terminateButton);
        terminateRow.setAlignment(Pos.CENTER_LEFT);
        VBox root = new VBox(18, logo, title, about, status, spacer, terminateRow, actions);
        root.setAlignment(Pos.TOP_LEFT); root.setPadding(new Insets(34));
        root.setStyle("-fx-background-color: #002439; -fx-font-family: 'Footlight MT Light';");
        stage.setTitle("Genuine"); stage.setScene(new Scene(root, 560, 440));
        stage.setMinWidth(500); stage.setMinHeight(390);
        stage.setOnCloseRequest(e -> {
            if (floatingLauncher != null) floatingLauncher.stop();
            Platform.exit();
        });
        stage.show();
    }

    private void startGenuine(Stage owner) {
        if (floatingLauncher == null) {
            floatingLauncher = new FloatingLauncher(owner);
            floatingLauncher.show();
        }
        status.setText("Genuine is now running");
        startButton.setText("Genuine is now running");
        startButton.setDisable(true);
        terminateButton.setVisible(true); terminateButton.setManaged(true);
    }

    private void terminateGenuine() {
        if (floatingLauncher != null) floatingLauncher.stop();
        floatingLauncher = null;
        status.setText("Genuine is not running");
        startButton.setText("Start Genuine"); startButton.setDisable(false);
        terminateButton.setVisible(false); terminateButton.setManaged(false);
    }

    private void showTutorial(Stage owner) {
        Alert tutorial = new Alert(Alert.AlertType.INFORMATION);
        tutorial.initOwner(owner); tutorial.setTitle("Genuine Tutorial");
        tutorial.setHeaderText("Getting started with Genuine");
        tutorial.setContentText("1. Click Start Genuine.\n2. Move your pointer to the right edge of the screen to reveal the floating Genuine icon.\n3. Click it to open the analysis panel.\n4. Choose Cybersecurity Check or Unique Identity Check and enter the details to analyze.\n5. Use Settings to enter your beta access code or customize the interface.\n6. Return here and click Terminate Genuine to stop the floating launcher.");
        tutorial.getDialogPane().setPrefWidth(470); tutorial.showAndWait();
    }

    public static void main(String[] args) { launch(args); }

    @Override public void stop() { PythonServiceManager.stop(); }
}
