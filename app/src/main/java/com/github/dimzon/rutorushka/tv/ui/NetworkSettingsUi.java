package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.data.NetworkClient;
import com.github.dimzon.rutorushka.tv.data.NetworkSettings;
import com.github.dimzon.rutorushka.tv.databinding.DialogSettingsBinding;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Binds the single-page DNS, proxy, TLS, mirror and diagnostics settings UI. */
final class NetworkSettingsUi {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final AtomicBoolean DIAGNOSING = new AtomicBoolean(false);

    private interface ChoiceAction {
        void run(int which);
    }

    private NetworkSettingsUi() {
    }

    static void bind(MainFragment fragment, DialogSettingsBinding binding,
                     Runnable onApplied) {
        Context context = fragment.requireContext();
        NetworkSettings.Config config = NetworkSettings.load(context);
        binding.settingsMirrorValue.setText(mirrorLabel(context, config.preferredMirror));
        binding.settingsMirrorValue.setTag(config.preferredMirror);
        binding.settingsDnsValue.setText(dnsLabel(context, config.dnsProvider));
        binding.settingsDnsValue.setTag(config.dnsProvider.name());
        binding.settingsCustomDnsPrimary.setText(config.customDnsPrimary);
        binding.settingsCustomDnsSecondary.setText(config.customDnsSecondary);
        binding.settingsProxyEnabled.setChecked(config.proxyType != NetworkSettings.ProxyType.OFF);
        binding.settingsProxyTypeValue.setText(proxyTypeLabel(context, config.proxyType));
        binding.settingsProxyTypeValue.setTag((config.proxyType == NetworkSettings.ProxyType.SOCKS
                ? NetworkSettings.ProxyType.SOCKS : NetworkSettings.ProxyType.HTTP).name());
        binding.settingsProxyHost.setText(config.proxyHost);
        binding.settingsProxyPort.setText(String.valueOf(config.proxyPort));
        binding.settingsProxyUsername.setText(config.proxyUsername);
        binding.settingsProxyPassword.setText(config.proxyPassword);
        binding.settingsTlsTrustAll.setChecked(config.trustAllTls);
        renderCustomDns(binding, config.dnsProvider);
        renderProxyFields(binding);

        binding.settingsMirrorValue.setOnClickListener(v -> showMirrorChoice(fragment, binding));
        binding.settingsDnsValue.setOnClickListener(v -> showDnsChoice(fragment, binding));
        binding.settingsProxyTypeValue.setOnClickListener(v -> showProxyTypeChoice(fragment, binding));
        binding.settingsProxyEnabled.setOnCheckedChangeListener((buttonView, checked) ->
                renderProxyFields(binding));
        binding.settingsNetworkApply.setOnClickListener(v -> {
            NetworkSettings.Config candidate = read(binding);
            String error = NetworkSettings.validate(candidate);
            if (error != null) {
                UiToast.show(context, error, android.widget.Toast.LENGTH_LONG);
                return;
            }
            NetworkSettings.save(context, candidate);
            NetworkClient.getInstance(context).reload();
            onApplied.run();
            binding.settingsNetworkStatus.setText(R.string.network_settings_saved);
            UiToast.show(context, context.getString(R.string.network_settings_saved),
                    android.widget.Toast.LENGTH_SHORT);
        });
        binding.settingsNetworkDiagnose.setOnClickListener(v -> diagnose(fragment, binding));
    }

    private static void showMirrorChoice(MainFragment fragment,
                                         DialogSettingsBinding binding) {
        List<String> values = NetworkSettings.mirrors(fragment.requireContext());
        String[] labels = new String[values.size()];
        for (int index = 0; index < values.size(); index++) {
            labels[index] = mirrorLabel(fragment.requireContext(), values.get(index));
        }
        String current = binding.settingsMirrorValue.getTag().toString();
        int selected = Math.max(0, values.indexOf(current));
        showChoice(fragment, R.string.preferred_mirror, labels, selected, which -> {
            binding.settingsMirrorValue.setText(labels[which]);
            binding.settingsMirrorValue.setTag(values.get(which));
        });
    }

    private static void showDnsChoice(MainFragment fragment,
                                      DialogSettingsBinding binding) {
        NetworkSettings.DnsProvider[] values = NetworkSettings.DnsProvider.values();
        String[] labels = new String[values.length];
        for (int index = 0; index < values.length; index++) {
            labels[index] = dnsLabel(fragment.requireContext(), values[index]);
        }
        int selected = indexOf(values, NetworkSettings.DnsProvider.valueOf(
                binding.settingsDnsValue.getTag().toString()));
        showChoice(fragment, R.string.dns_title, labels, selected, which -> {
            binding.settingsDnsValue.setText(labels[which]);
            binding.settingsDnsValue.setTag(values[which].name());
            renderCustomDns(binding, values[which]);
        });
    }

    private static void showProxyTypeChoice(MainFragment fragment,
                                            DialogSettingsBinding binding) {
        NetworkSettings.ProxyType[] values = {
                NetworkSettings.ProxyType.HTTP, NetworkSettings.ProxyType.SOCKS
        };
        String[] labels = {
                fragment.getString(R.string.proxy_http), fragment.getString(R.string.proxy_socks)
        };
        NetworkSettings.ProxyType current = NetworkSettings.ProxyType.valueOf(
                binding.settingsProxyTypeValue.getTag().toString());
        int selected = current == NetworkSettings.ProxyType.SOCKS ? 1 : 0;
        showChoice(fragment, R.string.proxy_type, labels, selected, which -> {
            binding.settingsProxyTypeValue.setText(labels[which]);
            binding.settingsProxyTypeValue.setTag(values[which].name());
        });
    }

    private static void showChoice(MainFragment fragment, int titleRes,
                                   String[] labels, int selected, ChoiceAction action) {
        AlertDialog choice = new AlertDialog.Builder(fragment.requireContext())
                .setTitle(titleRes)
                .setSingleChoiceItems(labels, selected, (dialog, which) -> {
                    action.run(which);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
        fragment.showTrackedDialog(choice, null);
        UiApplier.INSTANCE.trackDialog(choice);
        FullscreenActivity.applyFullscreen(choice.getWindow());
    }

    private static NetworkSettings.Config read(DialogSettingsBinding binding) {
        NetworkSettings.Config base = NetworkSettings.load(binding.getRoot().getContext());
        int port;
        try {
            port = Integer.parseInt(binding.settingsProxyPort.getText().toString().trim());
        } catch (NumberFormatException exception) {
            port = 0;
        }
        return base.toBuilder()
                .preferredMirror(binding.settingsMirrorValue.getTag().toString())
                .dnsProvider(NetworkSettings.DnsProvider.valueOf(
                        binding.settingsDnsValue.getTag().toString()))
                .customDnsPrimary(text(binding.settingsCustomDnsPrimary))
                .customDnsSecondary(text(binding.settingsCustomDnsSecondary))
                .proxyType(binding.settingsProxyEnabled.isChecked()
                        ? NetworkSettings.ProxyType.valueOf(
                                binding.settingsProxyTypeValue.getTag().toString())
                        : NetworkSettings.ProxyType.OFF)
                .proxyHost(text(binding.settingsProxyHost))
                .proxyPort(port)
                .proxyUsername(text(binding.settingsProxyUsername))
                .proxyPassword(text(binding.settingsProxyPassword))
                .trustAllTls(binding.settingsTlsTrustAll.isChecked())
                .build();
    }

    private static void diagnose(MainFragment fragment, DialogSettingsBinding binding) {
        Context context = fragment.requireContext();
        NetworkSettings.Config candidate = read(binding);
        String error = NetworkSettings.validate(candidate);
        if (error != null) {
            UiToast.show(context, error, android.widget.Toast.LENGTH_LONG);
            return;
        }
        if (!DIAGNOSING.compareAndSet(false, true)) {
            return;
        }
        binding.settingsNetworkDiagnose.setAlpha(0.6f);
        binding.settingsNetworkStatus.setText(R.string.network_diagnostics_running);
        EXECUTOR.execute(() -> {
            List<NetworkClient.DiagnosticResult> results;
            try {
                results = NetworkClient.getInstance(context).diagnose(candidate);
            } catch (Throwable throwable) {
                results = java.util.Collections.singletonList(new NetworkClient.DiagnosticResult(
                        context.getString(R.string.network_diagnostics_result),
                        false, throwable.getClass().getSimpleName()));
            }
            final List<NetworkClient.DiagnosticResult> finalResults = results;
            android.app.Activity activity = fragment.getActivity();
            if (activity == null) {
                DIAGNOSING.set(false);
                return;
            }
            activity.runOnUiThread(() -> {
                DIAGNOSING.set(false);
                binding.settingsNetworkDiagnose.setAlpha(1.0f);
                if (!fragment.isAdded()) {
                    return;
                }
                StringBuilder status = new StringBuilder();
                for (NetworkClient.DiagnosticResult result : finalResults) {
                    if (status.length() > 0) {
                        status.append('\n');
                    }
                    status.append(result.label).append(": ")
                            .append(result.success ? "OK" : "FAIL")
                            .append(" — ").append(result.detail);
                }
                binding.settingsNetworkStatus.setText(status);
            });
        });
    }

    private static void renderCustomDns(DialogSettingsBinding binding,
                                        NetworkSettings.DnsProvider provider) {
        binding.settingsCustomDnsContainer.setVisibility(
                provider == NetworkSettings.DnsProvider.CUSTOM ? View.VISIBLE : View.GONE);
    }

    private static void renderProxyFields(DialogSettingsBinding binding) {
        binding.settingsProxyFields.setVisibility(
                binding.settingsProxyEnabled.isChecked() ? View.VISIBLE : View.GONE);
    }

    private static String mirrorLabel(Context context, String mirror) {
        return "auto".equalsIgnoreCase(mirror)
                ? context.getString(R.string.mirror_auto) : mirror;
    }

    private static String dnsLabel(Context context, NetworkSettings.DnsProvider provider) {
        switch (provider) {
            case IPV4_FIRST:
                return context.getString(R.string.dns_ipv4_first);
            case YANDEX:
                return context.getString(R.string.dns_yandex);
            case CLOUDFLARE:
                return context.getString(R.string.dns_cloudflare);
            case GOOGLE:
                return context.getString(R.string.dns_google);
            case QUAD9:
                return context.getString(R.string.dns_quad9);
            case CUSTOM:
                return context.getString(R.string.dns_custom);
            case SYSTEM:
            default:
                return context.getString(R.string.dns_system);
        }
    }

    private static String proxyTypeLabel(Context context, NetworkSettings.ProxyType type) {
        return type == NetworkSettings.ProxyType.SOCKS
                ? context.getString(R.string.proxy_socks) : context.getString(R.string.proxy_http);
    }

    private static int indexOf(Enum<?>[] values, Enum<?> value) {
        for (int index = 0; index < values.length; index++) {
            if (values[index] == value) {
                return index;
            }
        }
        return 0;
    }

    private static String text(EditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
