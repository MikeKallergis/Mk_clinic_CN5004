package com.mkclinic.helpers;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class IconHelper {

    private static Image cachedIcon;

    public static Image getIcon() {
        if (cachedIcon == null) {
            cachedIcon = createMedicalCrossIcon();
        }
        return cachedIcon;
    }

    public static void applyIcon(Stage stage) {
        stage.getIcons().add(getIcon());
    }

    private static Image createMedicalCrossIcon() {
        int size = 64;
        Canvas canvas = new Canvas(size, size);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        gc.setFill(Color.web("#dc2626"));
        gc.fillRoundRect(0, 0, size, size, 14, 14);

        gc.setFill(Color.WHITE);
        double crossThickness = size * 0.22;
        double crossMargin    = size * 0.20;

        gc.fillRoundRect(
                crossMargin,
                (size - crossThickness) / 2,
                size - 2 * crossMargin,
                crossThickness,
                4, 4
        );

        gc.fillRoundRect(
                (size - crossThickness) / 2,
                crossMargin,
                crossThickness,
                size - 2 * crossMargin,
                4, 4
        );

        WritableImage image = new WritableImage(size, size);
        canvas.snapshot(null, image);
        return image;
    }
}