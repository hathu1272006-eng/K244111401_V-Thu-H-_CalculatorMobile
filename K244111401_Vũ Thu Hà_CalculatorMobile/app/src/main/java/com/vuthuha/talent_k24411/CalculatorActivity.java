package com.vuthuha.talent_k24411;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class CalculatorActivity extends AppCompatActivity {

    private TextView display;
    private TextView history;
    private double storedValue = 0;
    private double memoryValue = 0;
    private String pendingOperator = null;
    private boolean startNewNumber = true;
    // true khi màn hình đang chứa số hạng thứ hai (vừa gõ, MR, √, %...)
    private boolean hasOperand = false;

    // Luôn dùng dấu chấm thập phân, kể cả khi máy đặt tiếng Việt
    private final DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
    private final DecimalFormat numberFormat = new DecimalFormat("0.##########", symbols);
    private final DecimalFormat scientificFormat = new DecimalFormat("0.##########E0", symbols);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        // Nền sáng nên biểu tượng trên thanh trạng thái và điều hướng phải màu tối
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightNavigationBars(true);
        setContentView(R.layout.activity_calculator);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        display = findViewById(R.id.textView);
        history = findViewById(R.id.historyText);
        if (savedInstanceState != null) restoreState(savedInstanceState);
        bindNumberAndOperatorButtons();
        bindActionButtons();
        bindMemoryButtons();
    }

    private void bindNumberAndOperatorButtons() {
        int[] numberIds = {
                R.id.button17, R.id.button18, R.id.button19,
                R.id.button21, R.id.button22, R.id.button23,
                R.id.button25, R.id.button26, R.id.button27,
                R.id.button30
        };
        for (int id : numberIds) {
            Button button = findViewById(id);
            button.setOnClickListener(v -> appendDigit(button.getText().toString()));
        }

        findViewById(R.id.button31).setOnClickListener(v -> appendDecimal());
        findViewById(R.id.button29).setOnClickListener(v -> toggleSign());

        findViewById(R.id.button16).setOnClickListener(v -> chooseOperator("/"));
        findViewById(R.id.button20).setOnClickListener(v -> chooseOperator("*"));
        findViewById(R.id.button24).setOnClickListener(v -> chooseOperator("-"));
        findViewById(R.id.button28).setOnClickListener(v -> chooseOperator("+"));
        findViewById(R.id.button32).setOnClickListener(v -> calculateResult());
    }

    private void bindActionButtons() {
        findViewById(R.id.button9).setOnClickListener(v -> applyPercent());
        findViewById(R.id.button10).setOnClickListener(v -> clearEntry());
        findViewById(R.id.button11).setOnClickListener(v -> clearAll());
        findViewById(R.id.button12).setOnClickListener(v -> deleteLastCharacter());
        findViewById(R.id.button13).setOnClickListener(v -> applyUnaryOperation("reciprocal"));
        findViewById(R.id.button14).setOnClickListener(v -> applyUnaryOperation("square"));
        findViewById(R.id.button15).setOnClickListener(v -> applyUnaryOperation("sqrt"));
    }

    private void bindMemoryButtons() {
        findViewById(R.id.textView6).setOnClickListener(v -> {
            memoryValue = 0;
            Toast.makeText(this, "Memory cleared", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.textView8).setOnClickListener(v -> {
            showOperand(memoryValue);
        });
        findViewById(R.id.textView9).setOnClickListener(v -> {
            if (isError()) return;
            memoryValue += currentValue();
            startNewNumber = true;
            Toast.makeText(this, "Added to memory", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.textView10).setOnClickListener(v -> {
            if (isError()) return;
            memoryValue -= currentValue();
            startNewNumber = true;
            Toast.makeText(this, "Subtracted from memory", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.textView12).setOnClickListener(v -> {
            if (isError()) return;
            memoryValue = currentValue();
            startNewNumber = true;
            Toast.makeText(this, "Saved to memory", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.textView11).setOnClickListener(v ->
                Toast.makeText(this, "Memory: " + formatNumber(memoryValue), Toast.LENGTH_SHORT).show());
    }

    private void appendDigit(String digit) {
        String current = display.getText().toString();
        if (pendingOperator == null && startNewNumber) history.setText("");
        if (startNewNumber || isError() || current.equals("0")) {
            display.setText(digit);
        } else if (current.equals("-0")) {
            display.setText("-" + digit);
        } else if (current.length() < 16) {
            display.append(digit);
        }
        startNewNumber = false;
        hasOperand = true;
    }

    private void appendDecimal() {
        String current = display.getText().toString();
        if (pendingOperator == null && startNewNumber) history.setText("");
        if (startNewNumber || isError()) {
            display.setText("0.");
        } else if (!current.contains(".")) {
            display.append(".");
        }
        startNewNumber = false;
        hasOperand = true;
    }

    private void chooseOperator(String operator) {
        if (isError()) return;
        // Bấm liên tiếp 2 + 3 + 4: tính 2 + 3 trước rồi mới nối tiếp
        if (pendingOperator != null && hasOperand) {
            calculateResult();
            if (isError()) return;
        }
        storedValue = currentValue();
        pendingOperator = operator;
        startNewNumber = true;
        hasOperand = false;
        history.setText(formatNumber(storedValue) + " " + symbolOf(operator));
    }

    private void calculateResult() {
        if (pendingOperator == null || isError()) return;
        double secondValue = currentValue();
        double result;
        switch (pendingOperator) {
            case "+": result = storedValue + secondValue; break;
            case "-": result = storedValue - secondValue; break;
            case "*": result = storedValue * secondValue; break;
            case "/":
                if (secondValue == 0) {
                    showError();
                    return;
                }
                result = storedValue / secondValue;
                break;
            default: return;
        }
        history.setText(formatNumber(storedValue) + " " + symbolOf(pendingOperator)
                + " " + formatNumber(secondValue) + " =");
        pendingOperator = null;
        hasOperand = false;
        startNewNumber = true;
        displayNumber(result);
    }

    private String symbolOf(String operator) {
        switch (operator) {
            case "*": return "×";
            case "/": return "÷";
            case "-": return "−";
            default: return operator;
        }
    }

    private void applyPercent() {
        if (isError()) return;
        double value = currentValue() / 100.0;
        // 200 + 10% = 220, còn 200 × 10% = 20
        if ("+".equals(pendingOperator) || "-".equals(pendingOperator)) {
            value *= storedValue;
        }
        showOperand(value);
    }

    private void applyUnaryOperation(String operation) {
        if (isError()) return;
        double value = currentValue();
        switch (operation) {
            case "reciprocal":
                if (value == 0) {
                    showError();
                    return;
                }
                value = 1.0 / value;
                break;
            case "square":
                value *= value;
                break;
            case "sqrt":
                if (value < 0) {
                    showError();
                    return;
                }
                value = Math.sqrt(value);
                break;
        }
        showOperand(value);
    }

    /** Đưa một số vừa tính được lên màn hình; gõ phím số sau đó sẽ thay số này. */
    private void showOperand(double value) {
        if (pendingOperator == null) history.setText("");
        hasOperand = true;
        startNewNumber = true;
        displayNumber(value);
    }

    private void toggleSign() {
        if (isError() || currentValue() == 0) return;
        String value = display.getText().toString();
        display.setText(value.startsWith("-") ? value.substring(1) : "-" + value);
        hasOperand = true;
    }

    private void clearEntry() {
        if (isError() || pendingOperator == null) history.setText("");
        display.setText("0");
        startNewNumber = true;
        hasOperand = pendingOperator != null;
    }

    private void clearAll() {
        display.setText("0");
        history.setText("");
        storedValue = 0;
        pendingOperator = null;
        hasOperand = false;
        startNewNumber = true;
    }

    private void deleteLastCharacter() {
        String value = display.getText().toString();
        // Vừa bấm phép tính thì chưa có gì để xóa
        if (pendingOperator != null && !hasOperand) return;

        if (isError() || value.length() <= 1 || value.contains("E")
                || (value.length() == 2 && value.startsWith("-"))) {
            display.setText("0");
            startNewNumber = true;
            return;
        }

        display.setText(value.substring(0, value.length() - 1));
        startNewNumber = false;
        hasOperand = true;
    }

    private boolean isError() {
        return display.getText().toString().equals("Error");
    }

    private double currentValue() {
        try {
            return Double.parseDouble(display.getText().toString());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private void displayNumber(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            showError();
            return;
        }
        display.setText(formatNumber(value));
    }

    private String formatNumber(double value) {
        if (value == 0) return "0";
        double size = Math.abs(value);
        // Số quá lớn hoặc quá nhỏ thì dùng dạng mũ để không mất giá trị
        return size >= 1e15 || size < 1e-9
                ? scientificFormat.format(value) : numberFormat.format(value);
    }

    private void showError() {
        display.setText("Error");
        history.setText("");
        pendingOperator = null;
        hasOperand = false;
        startNewNumber = true;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("display", display.getText().toString());
        outState.putString("history", history.getText().toString());
        outState.putString("operator", pendingOperator);
        outState.putDouble("stored", storedValue);
        outState.putDouble("memory", memoryValue);
        outState.putBoolean("startNew", startNewNumber);
        outState.putBoolean("hasOperand", hasOperand);
    }

    private void restoreState(Bundle state) {
        display.setText(state.getString("display", "0"));
        history.setText(state.getString("history", ""));
        pendingOperator = state.getString("operator");
        storedValue = state.getDouble("stored");
        memoryValue = state.getDouble("memory");
        startNewNumber = state.getBoolean("startNew", true);
        hasOperand = state.getBoolean("hasOperand");
    }
}
