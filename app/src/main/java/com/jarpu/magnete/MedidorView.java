package com.jarpu.magnete;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

/** Anillo en el borde de la pantalla: verde, amarillo y rojo conforme sube el nivel. */
public class MedidorView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float nivel;

    public MedidorView(Context c) {
        super(c);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setNivel(float n) {
        if (n != nivel) { nivel = n; invalidate(); }
    }

    @Override protected void onDraw(Canvas c) {
        float g = getWidth() * 0.04f, m = g;
        p.setStrokeWidth(g);
        p.setColor(0xFF23253D);
        c.drawArc(m, m, getWidth() - m, getHeight() - m, 135, 270, false, p);
        if (nivel <= 0) return;
        p.setColor(Color.HSVToColor(new float[]{120f * (1f - nivel), 0.8f, 1f}));
        c.drawArc(m, m, getWidth() - m, getHeight() - m, 135, 270 * nivel, false, p);
    }
}
