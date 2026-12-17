package com.sentinel;

import javafx.animation.*;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.awt.MouseInfo;
import java.awt.PointerInfo;

public class FloatingLauncher {

    private final Stage mainStage;

    private Stage launcherStage;
    private StackPane root;

    private AnimationTimer mouseMonitor;
    private ParallelTransition animation;

    private final PauseTransition hideDelay =
            new PauseTransition(Duration.millis(250));

    private Rectangle2D screen;

    private double screenRight;
    private double screenMiddle;

    private boolean targetVisible = false;
    private boolean mainWindowOpen = false;
    private boolean stopped = false;

    public FloatingLauncher(Stage mainStage) {
        this.mainStage = mainStage;

        mainStage.setOnHidden(event -> mainWindowOpen = false);
    }

    public void show() {

        screen = Screen.getPrimary().getBounds();

        screenRight = screen.getMaxX();
        screenMiddle = screen.getMinY() + screen.getHeight() / 2;

        launcherStage = new Stage();

        launcherStage.initStyle(StageStyle.TRANSPARENT);
        launcherStage.setAlwaysOnTop(true);

        ImageView logoImage = new ImageView(new Image(App.class.getResourceAsStream("/genuine-logo.jpg")));
        logoImage.setFitWidth(44);
        logoImage.setFitHeight(44);
        logoImage.setPreserveRatio(true);
        Button logo = new Button("", logoImage);

        logo.setPrefSize(54, 54);

        logo.setStyle(
                "-fx-background-color: #002439;" +
                        "-fx-background-radius: 27;" +
                "-fx-border-color: #78cce2;" +
                        "-fx-border-radius: 27;" +
                        "-fx-border-width: 1.5;" +
                        "-fx-padding: 2;" +
                        "-fx-cursor: hand;"
        );

        root = new StackPane(logo);

        root.setStyle("-fx-background-color: transparent;");

        Scene scene = new Scene(root, 58, 58);

        scene.setFill(Color.TRANSPARENT);

        launcherStage.setScene(scene);

        launcherStage.setX(screenRight - 58);
        launcherStage.setY(screenMiddle - 29);

        // Initial animation state

        root.setOpacity(0);
        root.setTranslateX(12);

        // Logo click

        logo.setOnAction(event -> {

            hideDelay.stop();

            animateOut();

            new SidePanel(mainStage).show();
        });

        // Mouse leaves launcher

        root.setOnMouseExited(event -> scheduleHide());

        root.setOnMouseEntered(event -> hideDelay.stop());

        // Hide delay

        hideDelay.setOnFinished(event -> animateOut());

        // Mouse monitoring

        mouseMonitor = new AnimationTimer() {

            @Override
            public void handle(long now) {
                checkMousePosition();
            }
        };

        mouseMonitor.start();
    }

    public void stop() {
        stopped = true;
        hideDelay.stop();
        if (mouseMonitor != null) mouseMonitor.stop();
        if (animation != null) animation.stop();
        if (launcherStage != null) launcherStage.close();
    }

    private void checkMousePosition() {

        if (mainWindowOpen || stopped) {
            return;
        }

        PointerInfo pointer = MouseInfo.getPointerInfo();

        if (pointer == null) {
            return;
        }

        double mouseX = pointer.getLocation().getX();
        double mouseY = pointer.getLocation().getY();

        boolean insideTrigger =
                mouseX >= screenRight - 12 &&
                        mouseY >= screenMiddle - 55 &&
                        mouseY <= screenMiddle + 55;

        boolean insideLauncher =
                mouseX >= screenRight - 58 &&
                        mouseX <= screenRight &&
                        mouseY >= screenMiddle - 29 &&
                        mouseY <= screenMiddle + 29;

        if (insideTrigger || insideLauncher) {

            hideDelay.stop();

            animateIn();

        } else if (launcherStage.isShowing() &&
                targetVisible &&
                hideDelay.getStatus() != Animation.Status.RUNNING) {

            scheduleHide();
        }
    }

    // Smooth appearance

    private void animateIn() {

        if (!launcherStage.isShowing()) {
            launcherStage.show();
        }

        if (targetVisible) {
            return;
        }

        targetVisible = true;

        if (animation != null) {
            animation.stop();
        }

        FadeTransition fade = new FadeTransition(
                Duration.millis(200), root
        );

        fade.setFromValue(root.getOpacity());
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(
                Duration.millis(200), root
        );

        slide.setFromX(root.getTranslateX());
        slide.setToX(0);

        RotateTransition spin = new RotateTransition(Duration.millis(420), root);
        spin.setFromAngle(-160);
        spin.setToAngle(0);
        animation = new ParallelTransition(fade, slide, spin);

        animation.play();
    }

    // Smooth disappearance

    private void animateOut() {

        if (!launcherStage.isShowing() || !targetVisible) {
            return;
        }

        targetVisible = false;

        if (animation != null) {
            animation.stop();
        }

        FadeTransition fade = new FadeTransition(
                Duration.millis(200), root
        );

        fade.setFromValue(root.getOpacity());
        fade.setToValue(0);

        TranslateTransition slide = new TranslateTransition(
                Duration.millis(200), root
        );

        slide.setFromX(root.getTranslateX());
        slide.setToX(12);

        RotateTransition spin = new RotateTransition(Duration.millis(420), root);
        spin.setFromAngle(root.getRotate());
        spin.setToAngle(root.getRotate() + 160);
        animation = new ParallelTransition(fade, slide, spin);

        animation.setOnFinished(event -> {

            if (!targetVisible) {
                launcherStage.hide();
                root.setRotate(0);
            }
        });

        animation.play();
    }

    private void scheduleHide() {
        if (targetVisible) {
            hideDelay.playFromStart();
        }
    }
}
