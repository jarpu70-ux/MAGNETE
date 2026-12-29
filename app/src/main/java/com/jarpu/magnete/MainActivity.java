package com.jarpu.magnete;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener {
    private static final String[] NOMBRES = {"Baja", "Media", "Alta"};
    private static final long PULSO_MS = 40;

    private final Detector detector = new Detector();
    private SensorManager sensores;
    private Sensor magnetometro;
    private Vibrator vibrador;
    private SharedPreferences ajustes;
    private MedidorView medidor;
    private TextView estado, numero, detalle, sensibilidad;
    private long ultimoPulso, ultimaPantalla;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        sensores = getSystemService(SensorManager.class);
        vibrador = getSystemService(Vibrator.class);
        magnetometro = sensores.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED);
        if (magnetometro == null) magnetometro = sensores.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        ajustes = getPreferences(MODE_PRIVATE);
        detector.setSensibilidad(ajustes.getInt("sensibilidad", 1));
        setContentView(crearPantalla());
        pintar();
    }

    private FrameLayout crearPantalla() {
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(Color.BLACK);
        medidor = new MedidorView(this);
        raiz.addView(medidor, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        estado = texto(13, 0xFFB9BCD0);
        numero = texto(40, Color.WHITE);
        detalle = texto(12, 0xFFB9BCD0);
        col.addView(estado);
        col.addView(numero);
        col.addView(detalle);

        LinearLayout fila = new LinearLayout(this);
        TextView calibrar = boton("Calibrar");
        calibrar.setOnClickListener(v -> { detector.calibrar(); pintar(); });
        sensibilidad = boton("");
        sensibilidad.setOnClickListener(v -> {
            detector.siguienteSensibilidad();
            ajustes.edit().putInt("sensibilidad", detector.getSensibilidad()).apply();
            pintar();
        });
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(dp(74), dp(48));
        p1.rightMargin = dp(6);
        fila.addView(calibrar, p1);
        fila.addView(sensibilidad, new LinearLayout.LayoutParams(dp(74), dp(48)));
        LinearLayout.LayoutParams pf = new LinearLayout.LayoutParams(-2, -2);
        pf.topMargin = dp(6);
        col.addView(fila, pf);
        raiz.addView(col, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        return raiz;
    }

    private TextView texto(int sp, int color) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setPadding(0, dp(2), 0, dp(2));
        return t;
    }

    private TextView boton(String s) {
        TextView t = texto(13, Color.WHITE);
        t.setText(s);
        GradientDrawable f = new GradientDrawable();
        f.setColor(0xFF2C2F55);
        f.setCornerRadius(dp(24));
        t.setBackground(f);
        return t;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onResume() {
        super.onResume();
        if (magnetometro != null) {
            detector.calibrar();
            sensores.registerListener(this, magnetometro, SensorManager.SENSOR_DELAY_GAME);
        }
        pintar();
    }

    @Override protected void onPause() {
        sensores.unregisterListener(this);
        vibrador.cancel();
        super.onPause();
    }

    @Override public void onSensorChanged(SensorEvent e) {
        long ahora = SystemClock.elapsedRealtime();
        boolean calibraba = detector.isCalibrando();
        detector.lectura(e.values, ahora);
        if (calibraba && !detector.isCalibrando()) {
            vibrar(ahora, 120);
        } else {
            long cada = detector.intervalo();
            if (cada > 0 && ahora - ultimoPulso >= cada) vibrar(ahora, PULSO_MS);
        }
        if (ahora - ultimaPantalla >= 80) {
            ultimaPantalla = ahora;
            pintar();
        }
    }

    private void vibrar(long ahora, long duracion) {
        ultimoPulso = ahora;
        detector.vibro(ahora, duracion);
        vibrador.vibrate(VibrationEffect.createOneShot(duracion, VibrationEffect.DEFAULT_AMPLITUDE));
    }

    private void pintar() {
        sensibilidad.setText(NOMBRES[detector.getSensibilidad()]);
        sensibilidad.setContentDescription("Sensibilidad " + NOMBRES[detector.getSensibilidad()]);
        if (magnetometro == null) {
            estado.setText("Sin magnetómetro");
            numero.setText("--");
            detalle.setText("");
            return;
        }
        if (detector.isCalibrando()) {
            estado.setText("Calibrando…");
            numero.setText("···");
            detalle.setText("Lejos de metal,\ngira lento la muñeca");
            medidor.setNivel(0f);
            return;
        }
        float k = detector.nivel();
        estado.setText(k <= 0 ? "Nada cerca" : k < 0.4f ? "Algo cerca" : k < 0.75f ? "Más cerca" : "¡Aquí!");
        numero.setText(String.format(Locale.US, "%.0f", detector.cambio()));
        detalle.setText(String.format(Locale.US, "µT de cambio\nCampo: %.0f µT", detector.getCampo()));
        medidor.setNivel(k);
    }

    @Override public void onAccuracyChanged(Sensor s, int a) { }
}
