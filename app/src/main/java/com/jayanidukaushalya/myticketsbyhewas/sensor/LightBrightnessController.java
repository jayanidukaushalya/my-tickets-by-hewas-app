package com.jayanidukaushalya.myticketsbyhewas.sensor;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Window;
import android.view.WindowManager;

/**
 * Raises screen brightness based on ambient light while a ticket QR code is shown,
 * so the code stays readable for the gate scanner.
 */
public class LightBrightnessController implements SensorEventListener {

    private static final float MIN_BRIGHTNESS = 0.6f;
    private static final float FULL_BRIGHTNESS_LUX = 1000f;
    private static final float MIN_CHANGE = 0.05f;

    private final Window window;
    private final SensorManager sensorManager;
    private final Sensor lightSensor;
    private float appliedBrightness = -1f;
    private float lastLux = -1f;

    public LightBrightnessController(Window window) {
        this.window = window;
        this.sensorManager = window.getContext().getSystemService(SensorManager.class);
        this.lightSensor = sensorManager != null
                ? sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
                : null;
    }

    public boolean isAvailable() {
        return lightSensor != null;
    }

    public float getLastLux() {
        return lastLux;
    }

    public void start() {
        if (lightSensor == null) {
            applyBrightness(1f);
            return;
        }
        sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL);
    }

    public void stop() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        applyBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        lastLux = event.values[0];
        applyBrightness(brightnessForLux(lastLux));
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    static float brightnessForLux(float lux) {
        double scale = Math.log10(Math.max(lux, 1f)) / Math.log10(FULL_BRIGHTNESS_LUX);
        return (float) (MIN_BRIGHTNESS + (1f - MIN_BRIGHTNESS) * Math.min(1d, scale));
    }

    private void applyBrightness(float brightness) {
        if (Math.abs(brightness - appliedBrightness) < MIN_CHANGE
                && brightness != WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) {
            return;
        }
        appliedBrightness = brightness;
        WindowManager.LayoutParams params = window.getAttributes();
        params.screenBrightness = brightness;
        window.setAttributes(params);
    }
}
