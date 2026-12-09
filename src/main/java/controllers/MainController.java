package controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainController {
    @FXML
    private void openCalculator() throws Exception {
        openWindow("/fxml/calculator.fxml", "Калькулятор", 390, 540, 340, 460);
    }

    @FXML
    private void openGeometry() throws Exception {
        openWindow("/fxml/geometry.fxml", "Геометрические фигуры", 850, 620, 560, 420);
    }

    private void openWindow(String resource, String title, double width, double height,
                            double minWidth, double minHeight) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(resource));
        Scene scene = new Scene(loader.load(), width, height);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        Stage stage = new Stage();
        stage.setTitle(title);
        stage.setMinWidth(minWidth);
        stage.setMinHeight(minHeight);
        stage.setScene(scene);
        stage.show();
    }
}