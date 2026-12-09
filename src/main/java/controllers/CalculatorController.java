package controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;

import java.util.regex.Pattern;

public class CalculatorController {
    private static final Pattern VALID_PARTIAL_INPUT =
            Pattern.compile("-?(?:\\d*(?:\\.\\d*)?)?");
    @FXML private TextField display;
    @FXML private GridPane keypad;

    private double accumulator;
    private String pendingOperator;
    private boolean startNewNumber = true;
    private boolean errorState;

    @FXML
    private void initialize() {
        display.setText("0");
        display.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change ->
                VALID_PARTIAL_INPUT.matcher(change.getControlNewText()).matches() ? change : null));
        keypad.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKey);
        display.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKey);
    }

    @FXML
    private void onButton(javafx.event.ActionEvent event) {
        if (!(event.getSource() instanceof javafx.scene.control.Button button)) return;
        String value = button.getText();
        if (value.matches("\\d") || value.equals(".")) {
            enterDigit(value);
        } else {
            switch (value) {
                case "+", "−", "×", "÷" -> chooseOperator(value);
                case "=" -> calculateResult();
                case "C" -> clear();
                case "⌫" -> backspace();
                case "±" -> changeSign();
                default -> { }
            }
        }
    }

    private void handleKey(KeyEvent event) {
        if (event.getEventType() != KeyEvent.KEY_PRESSED) return;
        if (event.getCode().isDigitKey() && event.getText() != null && event.getText().matches("\\d")) {
            enterDigit(event.getText());
            event.consume();
        } else if (event.getCode() == KeyCode.PERIOD || event.getCode() == KeyCode.DECIMAL) {
            enterDigit(".");
            event.consume();
        } else if (event.getCode() == KeyCode.ADD || event.getCode() == KeyCode.PLUS) {
            chooseOperator("+"); event.consume();
        } else if (event.getCode() == KeyCode.SUBTRACT || event.getCode() == KeyCode.MINUS) {
            chooseOperator("−"); event.consume();
        } else if (event.getCode() == KeyCode.MULTIPLY) {
            chooseOperator("×"); event.consume();
        } else if (event.getCode() == KeyCode.DIVIDE || event.getCode() == KeyCode.SLASH) {
            chooseOperator("÷"); event.consume();
        } else if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.EQUALS) {
            calculateResult(); event.consume();
        } else if (event.getCode() == KeyCode.BACK_SPACE) {
            backspace(); event.consume();
        } else if (event.getCode() == KeyCode.ESCAPE) {
            clear(); event.consume();
        }
    }

    private void enterDigit(String digit) {
        if (errorState) clear();
        String current = display.getText();
        if (startNewNumber) {
            display.setText(digit.equals(".") ? "0." : digit);
            startNewNumber = false;
            return;
        }
        if (digit.equals(".") && current.contains(".")) return;
        if (current.equals("0") && !digit.equals(".")) display.setText(digit);
        else if (current.equals("-0") && !digit.equals(".")) display.setText("-" + digit);
        else display.appendText(digit);
    }

    private void chooseOperator(String operator) {
        if (errorState) return;
        double current = readDisplay();
        if (pendingOperator != null && !startNewNumber) {
            if (!apply(current)) return;
        } else {
            accumulator = current;
        }
        pendingOperator = operator;
        startNewNumber = true;
    }

    private void calculateResult() {
        if (errorState || pendingOperator == null) return;
        double current = readDisplay();
        if (apply(current)) {
            display.setText(format(accumulator));
            pendingOperator = null;
            startNewNumber = true;
        }
    }

    private boolean apply(double right) {
        switch (pendingOperator) {
            case "+" -> accumulator += right;
            case "−" -> accumulator -= right;
            case "×" -> accumulator *= right;
            case "÷" -> {
                if (right == 0.0) {
                    showError("Деление на ноль", "На ноль делить нельзя. Нажмите C, чтобы продолжить.");
                    return false;
                }
                accumulator /= right;
            }
            default -> accumulator = right;
        }
        if (!Double.isFinite(accumulator)) {
            showError("Ошибка вычисления", "Результат не является конечным числом.");
            return false;
        }
        display.setText(format(accumulator));
        return true;
    }

    private double readDisplay() {
        String value = display.getText();
        if (value == null || value.isBlank() || value.equals("-") || value.equals(".")) return 0;
        if (value.endsWith(".")) value = value.substring(0, value.length() - 1);
        return Double.parseDouble(value);
    }

    private void changeSign() {
        if (errorState) return;
        String value = display.getText();
        if (value.startsWith("-")) display.setText(value.substring(1));
        else if (!value.equals("0")) display.setText("-" + value);
        startNewNumber = false;
    }

    private void backspace() {
        if (errorState) { clear(); return; }
        if (startNewNumber) return;
        String value = display.getText();
        if (value.length() <= 1 || (value.length() == 2 && value.startsWith("-"))) display.setText("0");
        else display.setText(value.substring(0, value.length() - 1));
    }

    private void clear() {
        accumulator = 0;
        pendingOperator = null;
        startNewNumber = true;
        errorState = false;
        display.setText("0");
    }

    private void showError(String header, String message) {
        errorState = true;
        display.setText("Ошибка");
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка калькулятора");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private String format(double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1e15) return Long.toString((long) value);
        return String.format(java.util.Locale.US, "%.10g", value);
    }
}
