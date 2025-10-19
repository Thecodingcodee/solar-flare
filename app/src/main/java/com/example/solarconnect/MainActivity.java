package com.example.solarconnect;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private TextView powerText, batteryText, gridText, energyText;
    private ProgressBar batteryBar;
    private Button startButton, stopButton;
    private Handler handler = new Handler();
    private Random rnd = new Random();
    private double batteryPercent = 60.0;
    private double energyToday = 0.0;
    private long lastUpdate = System.currentTimeMillis();
    private boolean running = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // --- Layout Setup ---
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 100, 60, 60);
        layout.setBackgroundColor(Color.parseColor("#FFF8E1"));

        // Title
        TextView title = new TextView(this);
        title.setText("☀️ Solar Dashboard");
        title.setTextSize(28);
        title.setTextColor(Color.parseColor("#F57C00"));
        layout.addView(title);

        // Power
        powerText = new TextView(this);
        powerText.setTextSize(22);
        layout.addView(powerText);

        // Battery
        batteryText = new TextView(this);
        batteryText.setTextSize(22);
        layout.addView(batteryText);

        // Battery bar
        batteryBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        batteryBar.setMax(100);
        layout.addView(batteryBar);

        // Grid
        gridText = new TextView(this);
        gridText.setTextSize(22);
        layout.addView(gridText);

        // Energy
        energyText = new TextView(this);
        energyText.setTextSize(22);
        layout.addView(energyText);

        // Start button
        startButton = new Button(this);
        startButton.setText("▶️ Start Simulation");
        layout.addView(startButton);

        // Stop button
        stopButton = new Button(this);
        stopButton.setText("⏸️ Stop Simulation");
        layout.addView(stopButton);

        setContentView(layout);

        // --- Button actions ---
        startButton.setOnClickListener(v -> {
            if (!running) {
                running = true;
                handler.post(updateRunnable);
            }
        });

        stopButton.setOnClickListener(v -> running = false);

        handler.post(updateRunnable);
    }

    // --- Simulation Runnable ---
    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            if (running) {
                updateState();
                double power = getSolarPower();
                String grid = (power > 50 || batteryPercent > 5) ? "ON" : "OFF";

                powerText.setText("⚡ Power: " + (int) power + " W");
                batteryText.setText("🔋 Battery: " + (int) batteryPercent + "%");
                batteryBar.setProgress((int) batteryPercent);
                gridText.setText("🌐 Grid: " + grid);
                energyText.setText(String.format("☀️ Energy Today: %.2f kWh", energyToday));
            }
            handler.postDelayed(this, 2000);
        }
    };

    // --- Solar power calculation ---
    private double getSolarPower() {
        long now = System.currentTimeMillis();
        long secondsOfDay = (now / 1000) % 86400;
        double hours = secondsOfDay / 3600.0;
        double solarFactor;

        if (hours < 6 || hours > 18) solarFactor = 0.0;
        else {
            double x = (hours - 6.0) / 12.0 * Math.PI;
            solarFactor = Math.sin(x);
        }

        double cloud = 0.7 + 0.6 * Math.sin(now / 1000.0 / 60.0 + 1.2) * 0.5 + (rnd.nextGaussian() * 0.05);
        cloud = Math.max(0.2, Math.min(1.2, cloud));

        double maxWatts = 5000.0;
        double raw = maxWatts * solarFactor * (1.0 / cloud);
        double noise = (rnd.nextGaussian() * 0.03 * maxWatts * solarFactor);
        double val = raw + noise;
        if (val < 0) val = 0;
        return val;
    }

    // --- Update battery and energy ---
    private void updateState() {
        long now = System.currentTimeMillis();
        double dtSeconds = (now - lastUpdate) / 1000.0;
        lastUpdate = now;

        double productionW = getSolarPower();
        double loadW = 2500.0;
        double netW = productionW - loadW;

        double batteryKWhCapacity = 10.0;
        double dtHours = dtSeconds / 3600.0;
        double deltaPercent = (netW * dtHours) / (batteryKWhCapacity * 1000.0) * 100.0;

        batteryPercent += deltaPercent;
        if (batteryPercent > 100.0) batteryPercent = 100.0;
        if (batteryPercent < 0.0) batteryPercent = 0.0;

        if (productionW > 0) {
            energyToday += (productionW * dtHours) / 1000.0;
        }
    }
}

