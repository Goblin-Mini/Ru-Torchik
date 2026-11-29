package com.github.dimzon.rutorushka.tv.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.github.dimzon.rutorushka.tv.R;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class UiApplierTest {
    @Test
    public void repeatedBindsAreIdempotentAndRestoreTheBaseline() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            AppearanceState state = AppearanceState.INSTANCE;
            UiScale previousScale = state.getScale();
            AppearanceState.FontType previousFont = state.getFontType();
            try {
                state.setScale(100);
                state.setFont(AppearanceState.FontType.SYSTEM);

                LinearLayout root = new LinearLayout(context);
                root.setLayoutParams(new ViewGroup.LayoutParams(300, 200));
                TextView text = new TextView(context);
                text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.0f);
                text.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                text.setPadding(11, 7, 13, 9);
                text.setMinimumWidth(80);
                text.setMinimumHeight(40);
                Drawable icon = ContextCompat.getDrawable(context, R.drawable.ic_section_settings);
                Drawable.ConstantState sharedState = icon.getConstantState();
                text.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, null, null, null);
                text.setCompoundDrawablePadding(12);
                LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(120, 48);
                textParams.setMargins(4, 6, 8, 10);
                root.addView(text, textParams);

                TextView weighted = new TextView(context);
                LinearLayout.LayoutParams weightedParams = new LinearLayout.LayoutParams(0, 0, 1.0f);
                root.addView(weighted, weightedParams);
                TextView wrapping = new TextView(context);
                root.addView(wrapping, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                float baselineTextSize = text.getTextSize();
                Typeface baselineTypeface = text.getTypeface();
                UiApplier.INSTANCE.bind(root);
                UiApplier.INSTANCE.bind(root);
                assertEquals(baselineTextSize, text.getTextSize(), 0.01f);
                assertEquals(11, text.getPaddingLeft());
                assertEquals(120, textParams.width);
                assertEquals(48, textParams.height);

                state.setScale(150);
                UiApplier.INSTANCE.bind(root);
                float scaledTextSize = baselineTextSize * 1.5f;
                assertEquals(scaledTextSize, text.getTextSize(), 0.01f);
                assertEquals(Math.round(11 * 1.5f), text.getPaddingLeft());
                assertEquals(Math.round(7 * 1.5f), text.getPaddingTop());
                assertEquals(Math.round(80 * 1.5f), text.getMinimumWidth());
                assertEquals(Math.round(40 * 1.5f), text.getMinimumHeight());
                assertEquals(180, textParams.width);
                assertEquals(72, textParams.height);
                assertEquals(Math.round(4 * 1.5f), textParams.leftMargin);
                assertEquals(Math.round(10 * 1.5f), textParams.bottomMargin);
                assertEquals(450, root.getLayoutParams().width);
                assertEquals(300, root.getLayoutParams().height);
                assertEquals(0, weightedParams.width);
                assertEquals(0, weightedParams.height);
                assertEquals(1.0f, weightedParams.weight, 0.0f);
                assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, wrapping.getLayoutParams().width);
                assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, wrapping.getLayoutParams().height);
                assertEquals(Math.round(12 * 1.5f), text.getCompoundDrawablePadding());
                Drawable scaledIcon = text.getCompoundDrawablesRelative()[0];
                assertTrue(scaledIcon.getBounds().width() > 0);
                assertNotSame(sharedState, scaledIcon.getConstantState());
                int scaledIconWidth = scaledIcon.getBounds().width();
                int scaledIconHeight = scaledIcon.getBounds().height();

                UiApplier.INSTANCE.bind(root);
                UiApplier.INSTANCE.bind(root);
                assertEquals(scaledTextSize, text.getTextSize(), 0.01f);
                assertEquals(180, textParams.width);
                assertEquals(scaledIconWidth, scaledIcon.getBounds().width());
                assertEquals(scaledIconHeight, scaledIcon.getBounds().height());

                state.setFont(AppearanceState.FontType.PLAY);
                UiApplier.INSTANCE.bind(root);
                assertEquals(Typeface.BOLD, text.getTypeface().getStyle());
                assertNotEquals(baselineTypeface, text.getTypeface());
                state.setFont(AppearanceState.FontType.SYSTEM);
                UiApplier.INSTANCE.bind(root);
                assertEquals(baselineTypeface, text.getTypeface());

                state.setScale(100);
                UiApplier.INSTANCE.bind(root);
                assertEquals(baselineTextSize, text.getTextSize(), 0.01f);
                assertEquals(11, text.getPaddingLeft());
                assertEquals(120, textParams.width);
                assertEquals(48, textParams.height);
                assertEquals(12, text.getCompoundDrawablePadding());
                assertEquals(300, root.getLayoutParams().width);
                assertEquals(200, root.getLayoutParams().height);
            } finally {
                state.setFont(previousFont);
                state.setScale(previousScale);
            }
        });
    }
}
