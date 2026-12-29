package com.jarpu.magnete;

import static org.junit.Assert.*;
import org.junit.Test;

public class DetectorTest {
    private long t = 0;

    private void leer(Detector d, float x, int veces) {
        for (int i = 0; i < veces; i++) { d.lectura(new float[]{x, 0, 0}, t); t += 20; }
    }

    private Detector listo() {
        Detector d = new Detector();
        d.calibrar();
        leer(d, 40, 210);
        assertTrue(d.isCalibrado());
        return d;
    }

    @Test public void campoNormalNoAvisa() {
        Detector d = listo();
        leer(d, 43, 50);
        assertEquals(-1, d.intervalo());
    }

    @Test public void imanAvisaYMasCercaVibraMasRapido() {
        Detector d = listo();
        leer(d, 60, 50);
        long lejos = d.intervalo();
        leer(d, 160, 50);
        long cerca = d.intervalo();
        assertTrue(lejos > 0 && cerca > 0 && cerca < lejos);
        leer(d, 2000, 50);
        assertEquals(1f, d.nivel(), 0.001f);
        assertEquals(200, d.intervalo());
    }

    @Test public void campoQueBajaTambienAvisa() {
        Detector d = listo();
        leer(d, 15, 50);
        assertTrue(d.intervalo() > 0);
    }

    @Test public void sensibilidadCambiaElUmbral() {
        Detector d = listo();
        leer(d, 48, 50);
        assertEquals(-1, d.intervalo());
        d.siguienteSensibilidad();
        assertTrue(d.intervalo() > 0);
    }

    @Test public void calibracionRuidosaSubeElUmbral() {
        Detector d = new Detector();
        d.calibrar();
        for (int i = 0; i < 210; i++) leer(d, i % 2 == 0 ? 30 : 50, 1);
        assertEquals(30f, d.umbral(), 1f);
    }

    @Test public void ignoraLecturasMientrasVibra() {
        Detector d = listo();
        d.vibro(t, 40);
        leer(d, 500, 5);
        assertEquals(0f, d.cambio(), 0.01f);
        leer(d, 500, 50);
        assertTrue(d.cambio() > 400);
    }

    @Test public void elSesgoQuedaCongelado() {
        Detector d = new Detector();
        d.calibrar();
        for (int i = 0; i < 210; i++) { d.lectura(new float[]{140, 0, 0, 100, 0, 0}, t); t += 20; }
        for (int i = 0; i < 50; i++) { d.lectura(new float[]{240, 0, 0, 200, 0, 0}, t); t += 20; }
        assertEquals(100f, d.cambio(), 0.5f);
    }
}
