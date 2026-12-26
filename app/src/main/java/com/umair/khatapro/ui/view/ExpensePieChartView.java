package com.umair.khatapro.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.umair.khatapro.R;
import com.umair.khatapro.util.FormatUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ExpensePieChartView extends View {

    private static final int[] PALETTE = {
        Color.parseColor("#0B5D4A"),
        Color.parseColor("#F59E0B"),
        Color.parseColor("#2970FF"),
        Color.parseColor("#D92D20"),
        Color.parseColor("#6938EF"),
        Color.parseColor("#0D9488")
    };

    private final List<String> names = new ArrayList<>();
    private final List<Double> values = new ArrayList<>();
    private double total = 0;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint swatchPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    public ExpensePieChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.bg_subtle));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.BUTT);

        textPaint.setColor(ContextCompat.getColor(context, R.color.text_dark));
        textPaint.setTextSize(28f);
        textPaint.setFakeBoldText(true);

        subPaint.setColor(ContextCompat.getColor(context, R.color.text_muted));
        subPaint.setTextSize(22f);
    }

    public void setData(Map<String, Double> map) {
        names.clear();
        values.clear();
        total = 0;
        if (map != null) {
            for (Map.Entry<String, Double> e : map.entrySet()) {
                if (e.getValue() > 0) {
                    names.add(e.getKey());
                    values.add(e.getValue());
                    total += e.getValue();
                }
            }
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float donutSize = Math.min(h * 0.80f, w * 0.39f);
        float stroke = Math.max(26f, donutSize * 0.21f);
        arcPaint.setStrokeWidth(stroke);
        trackPaint.setStrokeWidth(stroke);

        float cx = donutSize / 2f + 18f;
        float cy = h / 2f;
        float r = (donutSize - stroke) / 2f;
        oval.set(cx - r, cy - r, cx + r, cy + r);

        canvas.drawArc(oval, 0, 360, false, trackPaint);

        if (total <= 0) {
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTextSize(24f);
            canvas.drawText("No data", cx, cy + 8f, textPaint);
            return;
        }

        float startAngle = -90f;
        for (int i = 0; i < values.size(); i++) {
            float sweep = (float) ((values.get(i) / total) * 360.0);
            arcPaint.setColor(PALETTE[i % PALETTE.length]);
            canvas.drawArc(oval, startAngle, Math.max(2.5f, sweep - 2.5f), false, arcPaint);
            startAngle += sweep;
        }

        // Center total
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(26f);
        textPaint.setFakeBoldText(true);
        canvas.drawText("Rs. " + FormatUtil.moneyPlain(total), cx, cy + 2f, textPaint);
        subPaint.setTextAlign(Paint.Align.CENTER);
        subPaint.setTextSize(19f);
        canvas.drawText("30d Total", cx, cy + 27f, subPaint);

        // Right-side legend with percentage share
        float lx = cx + donutSize / 2f + 34f;
        float ly = Math.max(38f, cy - (Math.min(names.size(), 6) * 48f) / 2f + 18f);

        int maxRows = Math.min(names.size(), 6);
        for (int i = 0; i < maxRows; i++) {
            int pct = (int) Math.round((values.get(i) / total) * 100.0);
            swatchPaint.setColor(PALETTE[i % PALETTE.length]);
            canvas.drawRoundRect(lx, ly - 15f, lx + 14f, ly - 1f, 5f, 5f, swatchPaint);

            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setTextSize(23f);
            textPaint.setFakeBoldText(true);
            canvas.drawText(names.get(i), lx + 24f, ly - 1f, textPaint);

            subPaint.setTextAlign(Paint.Align.RIGHT);
            subPaint.setTextSize(22f);
            canvas.drawText("Rs. " + FormatUtil.moneyPlain(values.get(i)) + "  (" + pct + "%)", w - 10f, ly - 1f, subPaint);
            ly += 48f;
        }
    }
}
