package com.github.dimzon.rutorushka.tv.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.databinding.DialogSettingsBinding;
import com.github.dimzon.rutorushka.tv.web.WebRemoteServer;
import com.github.dimzon.rutorushka.tv.web.WebRemoteSettings;

/** Wires the web remote switch, generated QR codes, link and token controls. */
final class WebRemoteSettingsUi {
    private WebRemoteSettingsUi() {
    }

    static void bind(MainFragment fragment, DialogSettingsBinding binding,
                     Runnable onVisibilityChanged) {
        Context context = fragment.requireContext();
        WebRemoteServer server = WebRemoteServer.get(context);

        binding.settingsWebRemoteSwitch.setOnCheckedChangeListener(null);
        binding.settingsWebRemoteSwitch.setChecked(WebRemoteSettings.isEnabled(context));
        binding.settingsWebRemoteSwitch.setOnCheckedChangeListener((button, checked) -> {
            server.setEnabled(checked);
            render(context, binding);
            onVisibilityChanged.run();
        });
        binding.settingsWebRemoteCopy.setOnClickListener(v -> copyLink(context, binding));
        binding.settingsWebRemoteRegenerate.setOnClickListener(v ->
                confirmRegenerate(fragment, context, binding));
        binding.settingsWebRemoteNotices.setOnClickListener(v -> openNotices(context));
        render(context, binding);
    }

    private static void render(Context context, DialogSettingsBinding binding) {
        WebRemoteServer server = WebRemoteServer.get(context);
        String url = server.getUrl();
        boolean enabled = WebRemoteSettings.isEnabled(context);
        binding.settingsWebRemotePanel.setVisibility(
                enabled ? android.view.View.VISIBLE : android.view.View.GONE);

        binding.settingsWebRemoteUrl.setText(url == null
                ? context.getString(R.string.settings_web_remote_status_no_network) : url);
        if (url == null) {
            binding.settingsWebRemoteStatus.setText(
                    R.string.settings_web_remote_status_no_network);
        } else if (!enabled) {
            binding.settingsWebRemoteStatus.setText(R.string.settings_web_remote_status_off);
        } else if (!server.isRunning()) {
            binding.settingsWebRemoteStatus.setText(R.string.settings_web_remote_status_error);
        } else {
            binding.settingsWebRemoteStatus.setText(
                    context.getString(R.string.settings_web_remote_status_on, url));
        }

        String repositoryUrl = QrCodeHelper.withHttpsScheme(
                context.getString(R.string.settings_repository_url));
        String topicUrl = QrCodeHelper.withHttpsScheme(
                context.getString(R.string.settings_topic_url));

        setupQrButton(binding.settingsRepositoryQrButton,
                context.getString(R.string.settings_repository_title), repositoryUrl);
        setupQrButton(binding.settingsTopicQrButton,
                context.getString(R.string.settings_topic_title), topicUrl);
        setupQrButton(binding.settingsWebRemoteQrButton,
                context.getString(R.string.settings_web_remote_title), url);
    }

    private static void setupQrButton(Button button, String title, String content) {
        button.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(content)) {
                QrFullscreenDialog.show(v.getContext(), title, content);
            } else {
                UiToast.show(v.getContext(),
                        v.getContext().getString(R.string.settings_web_remote_status_no_network),
                        Toast.LENGTH_SHORT);
            }
        });
    }

    private static void copyLink(Context context, DialogSettingsBinding binding) {
        String url = WebRemoteServer.get(context).getUrl();
        if (url == null) {
            binding.settingsWebRemoteStatus.setText(
                    R.string.settings_web_remote_status_no_network);
            return;
        }
        ClipboardManager clipboard =
                (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("web_remote_url", url));
        }
        UiToast.show(context, context.getString(R.string.settings_web_remote_copied),
                Toast.LENGTH_SHORT);
    }

    private static void confirmRegenerate(MainFragment fragment, Context context,
                                          DialogSettingsBinding binding) {
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(R.string.settings_web_remote_regenerate)
                .setMessage(R.string.settings_web_remote_regenerate_message)
                .setPositiveButton(R.string.settings_web_remote_regenerate_confirm,
                        (unused, which) -> {
                            WebRemoteSettings.regenerateToken(context);
                            render(context, binding);
                            UiToast.show(context,
                                    context.getString(R.string.settings_web_remote_copied),
                                    Toast.LENGTH_SHORT);
                        })
                .setNegativeButton(R.string.cancel, null)
                .create();
        fragment.showTrackedDialog(dialog, null);
    }

    private static void openNotices(Context context) {
        String url = WebRemoteServer.get(context).getUrl();
        if (url == null) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url + "notices"));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (Exception ignored) {
            // A TV without a browser simply shows no license screen.
        }
    }
}
