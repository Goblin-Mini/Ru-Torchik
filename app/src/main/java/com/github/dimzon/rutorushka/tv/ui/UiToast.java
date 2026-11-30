package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.github.dimzon.rutorushka.tv.R;

/** Compact toast that does not inflate platform/AppCompat layouts on old TV devices. */
public final class UiToast {
    private static final float TEXT_SIZE_SP = 16.0f;
    private static final float HORIZONTAL_PADDING_DP = 20.0f;
    private static final float VERTICAL_PADDING_DP = 10.0f;
    private static final float CORNER_RADIUS_DP = 8.0f;
    private static final float STROKE_WIDTH_DP = 2.0f;
    private static final float BOTTOM_OFFSET_DP = 48.0f;
    private static final float MAX_WIDTH_FRACTION = 0.82f;

    private UiToast() {
    }

    private static int resolveColor(Context context, int attr, int fallback) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(attr, value, true)) {
            return value.data;
        }
        return fallback;
    }

    public static void show(Context context, CharSequence message, int duration) {
        if (context == null || message == null || message.length() == 0) {
            return;
        }
        Context appContext = context.getApplicationContext();
        float spatialFactor = AppearanceState.INSTANCE.getScale().getSpatialFactor();
        float density = appContext.getResources().getDisplayMetrics().density;

        TextView view = new TextView(appContext);
        view.setText(message);
        view.setTextColor(resolveColor(context, R.attr.uiTextPrimary, Color.WHITE));
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SIZE_SP);
        int horizontalPadding = Math.round(HORIZONTAL_PADDING_DP * density);
        int verticalPadding = Math.round(VERTICAL_PADDING_DP * density);
        view.setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding);
        view.setGravity(Gravity.CENTER);
        int maxWidth = Math.round(appContext.getResources().getDisplayMetrics().widthPixels
                * MAX_WIDTH_FRACTION * spatialFactor);
        view.setMaxWidth(Math.min(maxWidth,
                appContext.getResources().getDisplayMetrics().widthPixels));

        GradientDrawable background = new GradientDrawable();
        background.setColor(resolveColor(context, R.attr.uiAccentPressed, 0xF02E7D32));
        background.setCornerRadius(CORNER_RADIUS_DP * density * spatialFactor);
        background.setStroke(Math.round(STROKE_WIDTH_DP * density * spatialFactor),
                resolveColor(context, R.attr.uiFocusStroke, 0xFFA5D6A7));
        view.setBackground(background);

        Toast toast = new Toast(appContext);
        view.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        toast.setView(view);
        UiApplier.INSTANCE.bind(view);
        toast.setDuration(duration);
        toast.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0,
                Math.round(BOTTOM_OFFSET_DP * density * spatialFactor));
        toast.show();
    }
}
