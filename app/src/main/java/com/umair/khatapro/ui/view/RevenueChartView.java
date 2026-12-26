package com.umair.khatapro.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.umair.khatapro.R;
import com.umair.khatapro.util.FormatUtil;

public class RevenueChartView extends View {
    private float[] sales = new float[7];
    private float[] expenses = new float[7];
    private String[] labels = {"M", "T", "W", "T", "F", "S", "S"};
    private int selectedIndex = -1;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint baselinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barSalesPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barExpPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint yAxisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeDayBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final int activeDayTextColor;
    private final int mutedTextColor;

    public RevenueChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        gridPaint.setColor(ContextCompat.getColor(context, R.color.chart_grid));
        gridPaint.setStrokeWidth(2f);
        gridPaint.setPathEffect(new DashPathEffect(new float[]{8f, 8f}, 0));

        baselinePaint.setColor(ContextCompat.getColor(context, R.color.divider));
        baselinePaint.setStrokeWidth(2f);

        mutedTextColor = ContextCompat.getColor(context, R.color.text_muted);
        activeDayTextColor = ContextCompat.getColor(context, R.color.primary_dark);

        textPaint.setColor(mutedTextColor);
        textPaint.setTextSize(26f);
        textPaint.setTextAlign(Paint.Align.CENTER);

        yAxisPaint.setColor(mutedTextColor);
        yAxisPaint.setTextSize(21f);
        yAxisPaint.setTextAlign(Paint.Align.LEFT);

        boolean isDark = (context.getResources().getConfiguration().uiMode
            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        tooltipBgPaint.setColor(Color.parseColor(isDark ? "#0E7C61" : "#0B1220"));
        tooltipTextPaint.setColor(Color.WHITE);
        tooltipTextPaint.setTextSize(24f);
        tooltipTextPaint.setTextAlign(Paint.Align.CENTER);
        tooltipTextPaint.setFakeBoldText(true);

        activeDayBgPaint.setColor(ContextCompat.getColor(context, R.color.primary_soft));
    }

    public void setData(float[] sales, float[] expenses, String[] labels) {
        if (sales != null) this.sales = sales;
        if (expenses != null) this.expenses = expenses;
        if (labels != null) this.labels = labels;
        // Auto-select the day with the highest sales for a lively default state
        int best = -1;
        float bestVal = -1f;
        if (sales != null) {
            for (int i = 0; i < sales.length; i++) {
                if (sales[i] > bestVal) {
                    bestVal = sales[i];
                    best = i;
                }
            }
        }
        selectedIndex = best >= 0 ? best : (sales != null && sales.length > 0 ? sales.length - 1 : -1);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || sales.length == 0) return;

        float padLeft = 68f;
        float padRight = 18f;
        float padTop = 72f;
        float padBottom = 62f;
        float chartW = w - padLeft - padRight;
        float chartH = h - padTop - padBottom;

        float maxVal = 1000f;
        for (int i = 0; i < sales.length; i++) {
            if (sales[i] > maxVal) maxVal = sales[i];
            if (i < expenses.length && expenses[i] > maxVal) maxVal = expenses[i];
        }
        maxVal *= 1.15f;

        // Horizontal dashed grid lines + compact Y-axis labels
        for (int g = 0; g <= 2; g++) {
            float gy = padTop + chartH * g / 2f;
            float axisVal = maxVal * (1f - (g / 2f));
            canvas.drawLine(padLeft, gy, w - padRight, gy, g == 2 ? baselinePaint : gridPaint);
            canvas.drawText(shortAmount(axisVal), 4f, gy + 7f, yAxisPaint);
        }

        int n = sales.length;
        float slotW = chartW / n;
        float barW = Math.min(30f, slotW * 0.28f);

        for (int i = 0; i < n; i++) {
            float cx = padLeft + slotW * i + slotW / 2f;
            boolean active = (selectedIndex == i || selectedIndex == -1);

            // Sales bar with vertical emerald gradient
            float sH = Math.max(sales[i] > 0 ? 8f : 0f, (sales[i] / maxVal) * chartH);
            if (sH > 0) {
                float top = padTop + chartH - sH;
                barSalesPaint.setShader(new LinearGradient(
                    0, top, 0, padTop + chartH,
                    Color.parseColor(active ? "#14B88E" : "#86EFAC"),
                    Color.parseColor(active ? "#0B5D4A" : "#6EE7B7"),
                    Shader.TileMode.CLAMP
                ));
                barSalesPaint.setAlpha(active ? 255 : 135);
                rect.set(cx - barW - 3f, top, cx - 3f, padTop + chartH);
                canvas.drawRoundRect(rect, 10f, 10f, barSalesPaint);
            }

            // Expense bar with amber gradient
            float eVal = i < expenses.length ? expenses[i] : 0;
            float eH = Math.max(eVal > 0 ? 8f : 0f, (eVal / maxVal) * chartH);
            if (eH > 0) {
                float top = padTop + chartH - eH;
                barExpPaint.setShader(new LinearGradient(
                    0, top, 0, padTop + chartH,
                    Color.parseColor(active ? "#FBBF24" : "#FDE68A"),
                    Color.parseColor(active ? "#D97706" : "#FCD34D"),
                    Shader.TileMode.CLAMP
                ));
                barExpPaint.setAlpha(active ? 255 : 135);
                rect.set(cx + 3f, top, cx + barW + 3f, padTop + chartH);
                canvas.drawRoundRect(rect, 10f, 10f, barExpPaint);
            }

            // Active day pill highlight behind label
            String lbl = i < labels.length ? labels[i] : "";
            if (selectedIndex == i) {
                rect.set(cx - 32f, h - 46f, cx + 32f, h - 10f);
                canvas.drawRoundRect(rect, 18f, 18f, activeDayBgPaint);
                textPaint.setFakeBoldText(true);
                textPaint.setColor(activeDayTextColor);
            } else {
                textPaint.setFakeBoldText(false);
                textPaint.setColor(mutedTextColor);
            }
            canvas.drawText(lbl, cx, h - 19f, textPaint);
        }

        // Floating tooltip pill showing both Sales & Expenses
        if (selectedIndex >= 0 && selectedIndex < n) {
            float expVal = selectedIndex < expenses.length ? expenses[selectedIndex] : 0;
            String tip = labels[selectedIndex]
                + "  •  Sales Rs. " + FormatUtil.moneyPlain(sales[selectedIndex])
                + "  •  Exp Rs. " + FormatUtil.moneyPlain(expVal);
            float tw = tooltipTextPaint.measureText(tip) + 48f;
            float tx = padLeft + slotW * selectedIndex + slotW / 2f;
            tx = Math.max(tw / 2f + 6f, Math.min(w - tw / 2f - 6f, tx));
            rect.set(tx - tw / 2f, 8f, tx + tw / 2f, 54f);
            canvas.drawRoundRect(rect, 23f, 23f, tooltipBgPaint);
            canvas.drawText(tip, tx, 39f, tooltipTextPaint);
        }
    }

    private String shortAmount(float v) {
        if (v >= 1000f) {
            return Math.round(v / 1000f) + "k";
        }
        return String.valueOf(Math.round(v));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) {
            float chartW = getWidth() - 86f;
            if (chartW > 0 && sales.length > 0) {
                int idx = (int) ((event.getX() - 68f) / (chartW / sales.length));
                idx = Math.max(0, Math.min(sales.length - 1, idx));
                if (idx != selectedIndex) {
                    selectedIndex = idx;
                    invalidate();
                }
            }
            return true;
        }
        return super.onTouchEvent(event);
    }
}
