package com.example.hotelbooking.ui.view;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Room class photograph with a graceful placeholder when the administrator has not
 * uploaded one. The placeholder stays underneath the image, so a large photo never
 * paints outside its card and the card keeps its shape while the picture loads.
 */
public final class RoomPreview {

    private RoomPreview() {
    }

    public static StackPane photo(Path image, double width, double height) {
        StackPane frame = new StackPane(placeholder());
        frame.getStyleClass().add("room-photo");
        frame.setMinSize(width, height);
        frame.setPrefSize(width, height);
        frame.setMaxSize(width, height);
        frame.setClip(new Rectangle(width, height));

        if (image != null && Files.isRegularFile(image)) {
            try {
                Image picture = new Image(image.toUri().toString(), width, height, false, true, true);
                ImageView view = new ImageView(picture);
                view.setFitWidth(width);
                view.setFitHeight(height);
                view.setPreserveRatio(false);
                view.setSmooth(true);
                frame.getChildren().add(view);
            } catch (RuntimeException unreadable) {
                // The placeholder alone is enough for an unreadable file.
            }
        }
        return frame;
    }

    private static VBox placeholder() {
        Label mark = new Label("LQ");
        mark.getStyleClass().add("photo-placeholder-mark");
        Label caption = new Label("Photo coming soon");
        caption.getStyleClass().add("photo-placeholder-copy");
        VBox placeholder = new VBox(6, mark, caption);
        placeholder.setAlignment(Pos.CENTER);
        placeholder.getStyleClass().add("photo-placeholder");
        return placeholder;
    }
}
