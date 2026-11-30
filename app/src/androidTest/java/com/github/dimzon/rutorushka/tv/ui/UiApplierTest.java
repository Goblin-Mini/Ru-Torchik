package com.github.dimzon.rutorushka.tv.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.View;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.github.dimzon.rutorushka.tv.R;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class UiApplierTest {
    @Test
    public void windowManagerLayoutParamsAreNeverSpatiallyScaled() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            AppearanceState state = AppearanceState.INSTANCE;
            UiScale previousScale = state.getScale();
            try {
                state.setScale(150);

                View windowView = new View(context);
                WindowManager.LayoutParams windowParams = new WindowManager.LayoutParams();
                windowParams.width = 1805;
                windowParams.height = 972;
                windowView.setLayoutParams(windowParams);
                assertEquals(1805, windowView.getLayoutParams().width);
                UiApplier.INSTANCE.bind(windowView);
                assertEquals(1805, windowParams.width);
                assertEquals(972, windowParams.height);

                View regularView = new View(context);
                ViewGroup.LayoutParams regularParams =
                        new ViewGroup.LayoutParams(100, 80);
                regularView.setLayoutParams(regularParams);
                UiApplier.INSTANCE.bind(regularView);
                assertEquals(150, regularParams.width);
                assertEquals(120, regularParams.height);
            } finally {
                state.setScale(previousScale);
            }
        });
    }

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

    @Test
    public void choiceDialogEagerlyCreatesAndScalesEveryRow() {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Context context = instrumentation.getTargetContext();
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity = instrumentation.startActivitySync(launch);
        AppearanceState state = AppearanceState.INSTANCE;
        UiScale previousScale = state.getScale();
        AppearanceState.FontType previousFont = state.getFontType();
        ChoiceDialog[] dialog = new ChoiceDialog[1];
        int[] selectedIndex = {-1};
        int[] rowCount = {0};
        int[] firstRowHeight = {0};
        String[] firstRowText = {null};
        boolean[] uniformHeight = {true};
        try {
            instrumentation.runOnMainSync(() -> {
                state.setScale(120);
                state.setFont(AppearanceState.FontType.SYSTEM);
                List<Object> values = new ArrayList<>();
                values.add(new StringBuilder("Custom language"));
                for (int index = 1; index < 30; index++) {
                    values.add("Language " + index);
                }
                dialog[0] = new ChoiceDialog(activity, "Language", values, 0,
                        index -> selectedIndex[0] = index);
                UiApplier.INSTANCE.trackDialog(dialog[0]);
                dialog[0].show();
            });
            instrumentation.waitForIdleSync();
            instrumentation.runOnMainSync(() -> {
                LinearLayout container = dialog[0].findViewById(R.id.choice_container);
                ScrollView scroll = dialog[0].findViewById(R.id.choice_scroll);
                rowCount[0] = container.getChildCount();
                firstRowHeight[0] = container.getChildAt(0).getHeight();
                firstRowText[0] = ((TextView) container.getChildAt(0)
                        .findViewById(R.id.choice_label)).getText().toString();
                for (int index = 1; index < container.getChildCount(); index++) {
                    uniformHeight[0] &= container.getChildAt(index).getHeight() == firstRowHeight[0];
                }
                scroll.fullScroll(View.FOCUS_DOWN);
            });
            instrumentation.waitForIdleSync();
            instrumentation.runOnMainSync(() -> {
                LinearLayout container = dialog[0].findViewById(R.id.choice_container);
                View last = container.getChildAt(container.getChildCount() - 1);
                last.requestFocus();
                assertTrue(last.hasFocus());
                last.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,
                        KeyEvent.KEYCODE_DPAD_CENTER));
                last.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,
                        KeyEvent.KEYCODE_DPAD_CENTER));
            });
            instrumentation.waitForIdleSync();
            assertEquals(30, rowCount[0]);
            assertTrue(firstRowHeight[0] > 0);
            assertEquals("Custom language", firstRowText[0]);
            assertTrue(uniformHeight[0]);
            assertEquals(29, selectedIndex[0]);
        } finally {
            instrumentation.runOnMainSync(() -> {
                if (dialog[0] != null) {
                    dialog[0].dismiss();
                }
                activity.finish();
                state.setFont(previousFont);
                state.setScale(previousScale);
            });
            instrumentation.waitForIdleSync();
        }
    }
}
