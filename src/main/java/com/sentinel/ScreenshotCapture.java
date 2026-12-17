package com.sentinel;

import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.Cursor;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.geometry.Rectangle2D;
import javafx.embed.swing.SwingFXUtils;

import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;

import java.util.function.Consumer;

public class ScreenshotCapture {

    private Stage captureStage;
    private Canvas canvas;

    private BufferedImage originalScreenshot;
    private Image backgroundImage;

    private double startX;
    private double startY;
    private double currentX;
    private double currentY;

    private boolean selecting = false;

    private Rectangle2D screenBounds;

    private final Consumer<BufferedImage> onCapture;
    private final Runnable onCancel;

    public ScreenshotCapture(
            Consumer<BufferedImage> onCapture,
            Runnable onCancel) {

        this.onCapture = onCapture;
        this.onCancel = onCancel;
    }

    public void start() {

        try {

            // Capture the original screen before displaying overlay.

            screenBounds = Screen.getPrimary().getBounds();

            Robot robot = new Robot();

            Rectangle captureArea = new Rectangle(
                    (int) screenBounds.getMinX(),
                    (int) screenBounds.getMinY(),
                    (int) screenBounds.getWidth(),
                    (int) screenBounds.getHeight()
            );

            originalScreenshot =
                    robot.createScreenCapture(captureArea);

            backgroundImage =
                    SwingFXUtils.toFXImage(originalScreenshot, null);

            // Create transparent overlay window.

            captureStage = new Stage();

            captureStage.initStyle(StageStyle.TRANSPARENT);
            captureStage.setAlwaysOnTop(true);

            canvas = new Canvas(
                    screenBounds.getWidth(),
                    screenBounds.getHeight()
            );

            Scene scene = new Scene(
                    new javafx.scene.Group(canvas)
            );

            scene.setFill(Color.TRANSPARENT);

            captureStage.setScene(scene);

            captureStage.setX(screenBounds.getMinX());
            captureStage.setY(screenBounds.getMinY());

            captureStage.setWidth(screenBounds.getWidth());
            captureStage.setHeight(screenBounds.getHeight());

            captureStage.setTitle("Sentinel Screenshot Selection");

            // Crosshair cursor.

            scene.setCursor(Cursor.CROSSHAIR);

            // Draw initial darkened screen.

            drawOverlay();

            // Mouse selection.

            canvas.setOnMousePressed(event -> {

                if (event.getButton() != MouseButton.PRIMARY) {
                    return;
                }

                selecting = true;

                startX = event.getX();
                startY = event.getY();

                currentX = startX;
                currentY = startY;

                drawOverlay();
            });

            canvas.setOnMouseDragged(event -> {

                if (!selecting) {
                    return;
                }

                currentX = event.getX();
                currentY = event.getY();

                drawOverlay();
            });

            canvas.setOnMouseReleased(event -> {

                if (!selecting) {
                    return;
                }

                selecting = false;

                currentX = event.getX();
                currentY = event.getY();

                captureSelectedArea();
            });

            // Escape cancels screenshot selection.

            scene.setOnKeyPressed(event -> {

                if (event.getCode() == KeyCode.ESCAPE) {

                    captureStage.close();

                    if (onCancel != null) {
                        onCancel.run();
                    }
                }
            });

            captureStage.show();

            captureStage.requestFocus();

        } catch (Exception exception) {

            exception.printStackTrace();

            if (onCancel != null) {
                onCancel.run();
            }
        }
    }

    // Draw the darkened screen and selection rectangle.

    private void drawOverlay() {

        GraphicsContext gc = canvas.getGraphicsContext2D();

        double width = canvas.getWidth();
        double height = canvas.getHeight();

        gc.clearRect(0, 0, width, height);

        // Original screenshot.

        gc.drawImage(
                backgroundImage,
                0, 0,
                width, height
        );

        // Darken the entire screen.

        gc.setFill(Color.rgb(0, 0, 0, 0.45));

        gc.fillRect(0, 0, width, height);

        if (!selecting) {
            return;
        }

        double x = Math.min(startX, currentX);
        double y = Math.min(startY, currentY);

        double selectionWidth = Math.abs(currentX - startX);
        double selectionHeight = Math.abs(currentY - startY);

        // Restore the original brightness inside selection.

        gc.save();

        gc.beginPath();

        gc.rect(x, y, selectionWidth, selectionHeight);

        gc.closePath();

        gc.clip();

        gc.drawImage(
                backgroundImage,
                0, 0,
                width, height
        );

        gc.restore();

        // Blue selection outline.

        gc.setStroke(Color.web("#42A5F5"));
        gc.setLineWidth(2);

        gc.strokeRect(
                x, y,
                selectionWidth,
                selectionHeight
        );
    }

    // Capture the selected rectangular area.

    private void captureSelectedArea() {

        double x = Math.min(startX, currentX);
        double y = Math.min(startY, currentY);

        double width = Math.abs(currentX - startX);
        double height = Math.abs(currentY - startY);

        // Ignore accidental clicks.

        if (width < 5 || height < 5) {

            captureStage.close();

            if (onCancel != null) {
                onCancel.run();
            }

            return;
        }

        // Convert JavaFX coordinates to screenshot pixels.

        double scaleX =
                originalScreenshot.getWidth() / canvas.getWidth();

        double scaleY =
                originalScreenshot.getHeight() / canvas.getHeight();

        int cropX = (int) Math.round(x * scaleX);
        int cropY = (int) Math.round(y * scaleY);

        int cropWidth = (int) Math.round(width * scaleX);
        int cropHeight = (int) Math.round(height * scaleY);

        cropX = Math.max(0, Math.min(cropX,
                originalScreenshot.getWidth() - 1));

        cropY = Math.max(0, Math.min(cropY,
                originalScreenshot.getHeight() - 1));

        cropWidth = Math.min(cropWidth,
                originalScreenshot.getWidth() - cropX);

        cropHeight = Math.min(cropHeight,
                originalScreenshot.getHeight() - cropY);

        BufferedImage selectedImage =
                originalScreenshot.getSubimage(
                        cropX,
                        cropY,
                        cropWidth,
                        cropHeight
                );

        // Close overlay.

        captureStage.close();

        // Return captured image.

        if (onCapture != null) {
            onCapture.accept(selectedImage);
        }
    }
}