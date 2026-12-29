package com.jarpu.magnete;

/** Lógica de detección, sin dependencias de Android para poder probarla sola. */
public final class Detector {
    /** Umbral en µT para sensibilidad baja, media y alta. */
    static final float[] UMBRALES = {30f, 12f, 5f};
    static final long CALIBRACION_MS = 4000;
    /** El motor de vibración genera su propio campo: se ignoran lecturas mientras vibra. */
    static final long PAUSA_TRAS_VIBRAR_MS = 60;
    private static final float ESCALA = 15f;
    private static final float SUAVIZADO = 0.3f;
    private static final int MUESTRAS_MINIMAS = 20;

    private int sensibilidad = 1;
    private boolean calibrando;
    private boolean calibrado;
    private long inicioCal = -1;
    private int n;
    private double media, m2;
    private final float[] sesgo = new float[3];
    private float base, ruido, campo;
    private boolean hayCampo;
    private long ignorarHasta = Long.MIN_VALUE;

    public void calibrar() {
        calibrando = true;
        calibrado = false;
        inicioCal = -1;
        n = 0;
        media = 0;
        m2 = 0;
        hayCampo = false;
    }

    /** v: 3 valores (calibrado) o 6 (sin calibrar: campo crudo + sesgo estimado). */
    public void lectura(float[] v, long ms) {
        if (ms < ignorarHasta) return;
        if (calibrando && inicioCal < 0) {
            inicioCal = ms;
            // El sesgo se congela: si se siguiera actualizando, el sistema
            // "aprendería" el imán cercano y la señal desaparecería.
            for (int i = 0; i < 3; i++) sesgo[i] = v.length >= 6 ? v[i + 3] : 0f;
        }
        double x = v[0] - sesgo[0], y = v[1] - sesgo[1], z = v[2] - sesgo[2];
        float total = (float) Math.sqrt(x * x + y * y + z * z);
        campo = hayCampo ? campo + SUAVIZADO * (total - campo) : total;
        hayCampo = true;
        if (!calibrando) return;
        n++;
        double d = total - media;
        media += d / n;
        m2 += d * (total - media);
        if (ms - inicioCal >= CALIBRACION_MS && n >= MUESTRAS_MINIMAS) {
            base = (float) media;
            ruido = (float) Math.sqrt(m2 / n);
            campo = base;
            calibrando = false;
            calibrado = true;
        }
    }

    public void vibro(long ms, long duracion) {
        ignorarHasta = ms + duracion + PAUSA_TRAS_VIBRAR_MS;
    }

    public void siguienteSensibilidad() { sensibilidad = (sensibilidad + 1) % UMBRALES.length; }
    public void setSensibilidad(int s) { if (s >= 0 && s < UMBRALES.length) sensibilidad = s; }
    public int getSensibilidad() { return sensibilidad; }
    public boolean isCalibrando() { return calibrando; }
    public boolean isCalibrado() { return calibrado; }
    public float getCampo() { return campo; }
    public float cambio() { return calibrado ? Math.abs(campo - base) : 0f; }

    /** Nunca por debajo del ruido medido al calibrar. */
    public float umbral() { return Math.max(UMBRALES[sensibilidad], 3f * ruido); }

    /** 0 = nada; de 0 a 1 en escala logarítmica conforme crece el cambio. */
    public float nivel() {
        float c = cambio(), u = umbral();
        if (!calibrado || c < u) return 0f;
        return (float) Math.min(1.0, 0.05 + 0.95 * Math.log(c / u) / Math.log(ESCALA));
    }

    /** Milisegundos entre vibraciones; -1 si no debe vibrar. */
    public long intervalo() {
        float k = nivel();
        return k <= 0f ? -1 : Math.round(900 - 700 * k);
    }
}
