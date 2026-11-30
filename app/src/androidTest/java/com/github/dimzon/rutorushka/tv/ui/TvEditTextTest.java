package com.github.dimzon.rutorushka.tv.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class TvEditTextTest {
    @Test
    public void settingsBackStateMachineAndVerticalFocus() {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Activity activity = startActivity(instrumentation);
        FrameLayout[] hostRef = new FrameLayout[1];
        TvEditText[] firstRef = new TvEditText[1];
        TvEditText[] secondRef = new TvEditText[1];
        instrumentation.runOnMainSync(() -> {
            hostRef[0] = new FrameLayout(activity);
            activity.addContentView(hostRef[0], new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            firstRef[0] = new TvEditText(activity);
            secondRef[0] = new TvEditText(activity);
            firstRef[0].getEditor().setText("first");
            secondRef[0].getEditor().setText("second");
            FrameLayout.LayoutParams firstParams = new FrameLayout.LayoutParams(900, 160);
            firstParams.topMargin = 120;
            FrameLayout.LayoutParams secondParams = new FrameLayout.LayoutParams(900, 160);
            secondParams.topMargin = 320;
            hostRef[0].addView(firstRef[0], firstParams);
            hostRef[0].addView(secondRef[0], secondParams);
        });
        FrameLayout host = hostRef[0];
        TvEditText first = firstRef[0];
        TvEditText second = secondRef[0];
        try {
            instrumentation.runOnMainSync(first::requestFocus);
            assertTrue(first.hasFocus());
            assertFalse(dispatch(instrumentation, first, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
            assertFalse(dispatch(instrumentation, first, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
            assertFalse(dispatch(instrumentation, first, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP));

            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
            instrumentation.waitForIdleSync();
            assertTrue(first.isCursorVisible());
            InputMethodManager imm = (InputMethodManager) activity
                    .getSystemService(Context.INPUT_METHOD_SERVICE);
            assertTrue(imm.isActive(first));

            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
            instrumentation.waitForIdleSync();
            assertFalse(first.isImeVisible());
            assertTrue(first.isCursorVisible());

            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
            assertFalse(first.isCursorVisible());
            assertFalse(dispatch(instrumentation, first, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
            assertFalse(dispatch(instrumentation, first, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));

            assertTrue(second.isFocusable());
            View[] nextFocus = {null};
            instrumentation.runOnMainSync(() -> {
                first.requestFocus();
                nextFocus[0] = first.focusSearch(View.FOCUS_DOWN);
            });
            assertSame(second, nextFocus[0]);
            assertFalse(dispatch(instrumentation, first, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN));
            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN));
            assertTrue(dispatch(instrumentation, first, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN));
            assertTrue(second.hasFocus());
        } finally {
            instrumentation.runOnMainSync(() -> {
                host.removeAllViews();
                first.hideKeyboard();
                activity.finish();
            });
            instrumentation.waitForIdleSync();
        }
    }

    @Test
    public void searchModeUsesComponentCallbacksAndLeavesBackToParent() {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Activity activity = startActivity(instrumentation);
        FrameLayout[] hostRef = new FrameLayout[1];
        TvEditText[] searchRef = new TvEditText[1];
        instrumentation.runOnMainSync(() -> {
            hostRef[0] = new FrameLayout(activity);
            activity.addContentView(hostRef[0], new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            searchRef[0] = new TvEditText(activity, true);
            searchRef[0].setHint("Search");
            searchRef[0].setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            searchRef[0].setThreshold(0);
            hostRef[0].addView(searchRef[0]);
        });
        FrameLayout host = hostRef[0];
        TvEditText search = searchRef[0];
        int[] submits = {0};
        int[] escapes = {0};
        try {
            instrumentation.runOnMainSync(() -> {
                search.setOnSubmitListener(() -> submits[0]++);
                search.setOnEscapeListener(() -> escapes[0]++);
                search.setSuggestionsAdapter(new ArrayAdapter<>(activity,
                        android.R.layout.simple_list_item_1, new String[]{"one", "two"}));
                search.requestFocus();
            });
            instrumentation.waitForIdleSync();
            assertTrue(search.isCursorVisible());
            assertFalse(dispatch(instrumentation, search, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
            assertFalse(dispatch(instrumentation, search, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
            assertTrue(dispatch(instrumentation, search, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE));
            assertTrue(dispatch(instrumentation, search, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ESCAPE));
            assertEquals(1, escapes[0]);

            assertTrue(dispatch(instrumentation, search, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
            dispatch(instrumentation, search, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER);
            assertEquals(1, submits[0]);
        } finally {
            instrumentation.runOnMainSync(() -> {
                search.dismissSuggestions();
                search.hideKeyboard();
                host.removeAllViews();
                activity.finish();
            });
            instrumentation.waitForIdleSync();
        }
    }

    @Test
    public void editorContractAndSettingsMetricsAreStable() {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Activity activity = startActivity(instrumentation);
        try {
            instrumentation.runOnMainSync(() -> {
                TvInputControl control = new TvEditText(activity);
                assertSame(control, control.getEditor());
                control.getEditor().setText("value");
                assertEquals("value", control.getEditor().getText().toString());

                TvEditText field = new TvEditText(activity);
                field.setHint("A very long localized placeholder that must remain readable");
                field.setMaxLines(2);
                int width = Math.round(600 * activity.getResources().getDisplayMetrics().density);
                field.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                assertTrue(field.getMinimumHeight()
                        >= Math.round(48 * activity.getResources().getDisplayMetrics().density));
                assertTrue(field.getMeasuredHeight() >= field.getMinimumHeight());
            });
        } finally {
            instrumentation.runOnMainSync(activity::finish);
            instrumentation.waitForIdleSync();
        }
    }

    private static Activity startActivity(Instrumentation instrumentation) {
        Context context = instrumentation.getTargetContext();
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity = instrumentation.startActivitySync(launch);
        instrumentation.runOnMainSync(() -> activity.getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN));
        return activity;
    }

    private static boolean dispatch(Instrumentation instrumentation, TvEditText input,
                                    int action, int keyCode) {
        boolean[] handled = {false};
        instrumentation.runOnMainSync(() ->
                handled[0] = input.dispatchKeyEvent(new KeyEvent(action, keyCode)));
        return handled[0];
    }
}
