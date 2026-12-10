
package controllers;

import geometry2d.Circle;
import geometry2d.Figure;
import geometry2d.Rectangle;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Shape;

import java.util.Random;

public class GeometryController {

    @FXML private Pane drawingArea;
    @FXML private Label statusLabel;

    private final Random random = new Random();

    private double dragStartSceneX;
    private double dragStartSceneY;
    private double dragStartLayoutX;
    private double dragStartLayoutY;

    private Node draggedNode;

    @FXML
    private void initialize() {
        drawingArea.setOnMousePressed(event -> {
            if (event.getTarget() == drawingArea) {
                draggedNode = null;
            }
        });
    }

    @FXML
    private void addCircle() {
        double radius = 22 + random.nextDouble() * 43;
        addFigure(new Circle(radius));
    }

    @FXML
    private void addRectangle() {
        double width = 45 + random.nextDouble() * 95;
        double height = 35 + random.nextDouble() * 85;
        addFigure(new Rectangle(width, height));
    }

    private void addFigure(Figure figure) {
        Shape shape;

        if (figure instanceof Circle circle) {
            shape = new Ellipse(
                    circle.getRadius(),
                    circle.getRadius(),
                    circle.getRadius(),
                    circle.getRadius()
            );
        } else if (figure instanceof Rectangle rectangle) {
            shape = new javafx.scene.shape.Rectangle(
                    rectangle.getSideA(),
                    rectangle.getSideB()
            );
        } else {
            return;
        }

        Color color = Color.color(
                0.2 + random.nextDouble() * 0.7,
                0.2 + random.nextDouble() * 0.7,
                0.2 + random.nextDouble() * 0.7
        );

        shape.setFill(color);
        shape.setStroke(Color.web("#263238"));
        shape.setStrokeWidth(2);
        shape.setOpacity(0.88);

        double maxX = Math.max(
                0,
                drawingArea.getWidth() - shape.getLayoutBounds().getWidth()
        );

        double maxY = Math.max(
                0,
                drawingArea.getHeight() - shape.getLayoutBounds().getHeight()
        );

        shape.setLayoutX(random.nextDouble() * Math.max(1, maxX));
        shape.setLayoutY(random.nextDouble() * Math.max(1, maxY));

        shape.setOnMousePressed(this::handleShapePressed);
        shape.setOnMouseDragged(this::handleShapeDragged);
        shape.setOnMouseReleased(event -> draggedNode = null);
        shape.setOnMouseClicked(this::handleShapeClicked);

        drawingArea.getChildren().add(shape);
        statusLabel.setText("Добавлена фигура: " + figure);
    }

    private void handleShapePressed(MouseEvent event) {
        if (event.getButton() == MouseButton.PRIMARY) {
            draggedNode = (Node) event.getSource();

            dragStartSceneX = event.getSceneX();
            dragStartSceneY = event.getSceneY();

            dragStartLayoutX = draggedNode.getLayoutX();
            dragStartLayoutY = draggedNode.getLayoutY();

            // Перемещаем выбранную фигуру на передний план.
            draggedNode.toFront();

            event.consume();
        }
    }

    private void handleShapeDragged(MouseEvent event) {
        if (draggedNode == null || !event.isPrimaryButtonDown()) {
            return;
        }

        double x = dragStartLayoutX
                + event.getSceneX() - dragStartSceneX;

        double y = dragStartLayoutY
                + event.getSceneY() - dragStartSceneY;

        double maxX = Math.max(
                0,
                drawingArea.getWidth()
                        - draggedNode.getBoundsInLocal().getWidth()
        );

        double maxY = Math.max(
                0,
                drawingArea.getHeight()
                        - draggedNode.getBoundsInLocal().getHeight()
        );

        draggedNode.setLayoutX(Math.max(0, Math.min(x, maxX)));
        draggedNode.setLayoutY(Math.max(0, Math.min(y, maxY)));

        event.consume();
    }

    private void handleShapeClicked(MouseEvent event) {
        if (event.getButton() == MouseButton.SECONDARY
                && event.getSource() instanceof Shape shape) {

            shape.setFill(Color.color(
                    random.nextDouble(),
                    random.nextDouble(),
                    random.nextDouble()
            ));

            statusLabel.setText("Цвет фигуры изменён");
            event.consume();
        }
    }

    @FXML
    private void clearCanvas() {
        drawingArea.getChildren().clear();
        statusLabel.setText("Холст очищен");
        draggedNode = null;
    }
}
