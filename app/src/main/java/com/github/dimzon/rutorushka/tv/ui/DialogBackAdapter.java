package com.github.dimzon.rutorushka.tv.ui;

import android.app.Dialog;
import android.view.KeyEvent;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.OnBackPressedDispatcher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;

/** Routes native Back and ESC gestures in a dialog through its Activity dispatcher. */
final class DialogBackAdapter {
    private final Dialog dialog;
    private final OnBackPressedDispatcher dispatcher;
    private final LifecycleOwner lifecycleOwner;
    private final Lifecycle lifecycle;
    private final OnBackPressedCallback callback;
    private final LifecycleEventObserver lifecycleObserver;
    @Nullable
    private final Runnable onDismiss;
    private boolean backDown;
    private boolean escapeDown;
    private boolean released;

    private DialogBackAdapter(@NonNull Fragment fragment, @NonNull Dialog dialog,
                              @Nullable Runnable onDismiss) {
        FragmentActivity activity = fragment.requireActivity();
        this.dialog = dialog;
        this.dispatcher = activity.getOnBackPressedDispatcher();
        this.lifecycleOwner = fragment.getViewLifecycleOwner();
        this.lifecycle = lifecycleOwner.getLifecycle();
        this.onDismiss = onDismiss;
        this.callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!released) {
                    dialog.cancel();
                }
            }
        };
        this.lifecycleObserver = (source, event) -> {
            if (event == Lifecycle.Event.ON_DESTROY && !released) {
                dialog.dismiss();
            }
        };
    }

    static void show(@NonNull Fragment fragment, @NonNull Dialog dialog,
                     @Nullable Runnable onDismiss) {
        new DialogBackAdapter(fragment, dialog, onDismiss).show();
    }

    private void show() {
        if (released || dialog.isShowing() || lifecycle.getCurrentState() == Lifecycle.State.DESTROYED) {
            return;
        }
        dialog.setOnKeyListener((ignored, keyCode, event) -> onDialogKey(keyCode, event));
        dialog.setOnDismissListener(ignored -> {
            release();
            if (onDismiss != null) {
                onDismiss.run();
            }
        });
        lifecycle.addObserver(lifecycleObserver);
        dispatcher.addCallback(lifecycleOwner, callback);
        try {
            dialog.show();
        } catch (RuntimeException exception) {
            release();
            throw exception;
        }
    }

    private boolean onDialogKey(int keyCode, KeyEvent event) {
        if (keyCode != KeyEvent.KEYCODE_BACK && keyCode != KeyEvent.KEYCODE_ESCAPE) {
            return false;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() == 0) {
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    backDown = true;
                } else {
                    escapeDown = true;
                }
            }
            return true;
        }
        if (event.getAction() == KeyEvent.ACTION_UP) {
            boolean dispatchBack = keyCode == KeyEvent.KEYCODE_BACK ? backDown : escapeDown;
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                backDown = false;
            } else {
                escapeDown = false;
            }
            if (dispatchBack && !released) {
                dispatcher.onBackPressed();
            }
        }
        return true;
    }

    private void release() {
        if (released) {
            return;
        }
        released = true;
        callback.setEnabled(false);
        lifecycle.removeObserver(lifecycleObserver);
        dialog.setOnKeyListener(null);
    }
}
