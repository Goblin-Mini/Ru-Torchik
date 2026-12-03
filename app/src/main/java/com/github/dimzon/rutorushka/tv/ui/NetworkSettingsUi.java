package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.view.View;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.data.MirrorProber;
import com.github.dimzon.rutorushka.tv.data.NetworkClient;
import com.github.dimzon.rutorushka.tv.data.NetworkSettings;
import com.github.dimzon.rutorushka.tv.databinding.DialogSettingsBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Binds the single-page DNS, proxy, TLS, mirror and diagnostics settings UI. */
final class NetworkSettingsUi {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final AtomicBoolean DIAGNOSING = new AtomicBoolean(false);

    interface ChoiceAction {
        void run(int which);
    }

    private NetworkSettingsUi() {
    }

    static void bind(MainFragment fragment, DialogSettingsBinding binding,
                     Runnable onApplied) {
        Context context = fragment.requireContext();
        NetworkSettings.Config config = NetworkSettings.load(context);
        binding.settingsMirrorValue.setChoice(R.string.preferred_mirror,
                mirrorLabel(context, config.preferredMirror));
        binding.settingsMirrorValue.setTag(config.preferredMirror);
        binding.settingsDnsValue.setChoice(R.string.dns_title,
                dnsLabel(context, config.dnsProvider));
        binding.settingsDnsValue.setTag(config.dnsProvider.name());
        setText(binding.settingsCustomDnsPrimary, config.customDnsPrimary);
        setText(binding.settingsCustomDnsSecondary, config.customDnsSecondary);
        binding.settingsProxyTypeValue.setChoice(R.string.proxy_type,
                proxyTypeLabel(context, config.proxyType));
        binding.settingsProxyTypeValue.setTag(config.proxyType.name());
        setText(binding.settingsProxyHost, config.proxyHost);
        setText(binding.settingsProxyPort, String.valueOf(config.proxyPort));
        setText(binding.settingsProxyUsername, config.proxyUsername);
        setText(binding.settingsProxyPassword, config.proxyPassword);
        binding.settingsTlsTrustAll.setChecked(config.trustAllTls);
        renderCustomDns(binding, config.dnsProvider);
        renderProxyFields(binding);
        renderMirrorField(binding);

        binding.settingsMirrorValue.setOnClickListener(v -> showMirrorChoice(fragment, binding));
        binding.settingsDnsValue.setOnClickListener(v -> showDnsChoice(fragment, binding));
        binding.settingsProxyTypeValue.setOnClickListener(v -> showProxyTypeChoice(fragment, binding));
        binding.settingsNetworkApply.setOnClickListener(v -> {
            NetworkSettings.Config candidate = read(binding);
            NetworkSettings.ValidationError error = NetworkSettings.validate(candidate);
            if (error != null) {
                UiToast.show(context, context.getString(error.messageRes),
                        android.widget.Toast.LENGTH_LONG);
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
        List<Object> labels = new ArrayList<>();
        for (String value : values) {
            labels.add(mirrorLabel(fragment.requireContext(), value));
        }
        String current = binding.settingsMirrorValue.getTag().toString();
        int selected = Math.max(0, values.indexOf(current));
        showChoice(fragment, R.string.preferred_mirror, labels, selected, which -> {
            binding.settingsMirrorValue.setChoice(R.string.preferred_mirror, labels.get(which));
            binding.settingsMirrorValue.setTag(values.get(which));
        });
    }

    private static void showDnsChoice(MainFragment fragment,
                                      DialogSettingsBinding binding) {
        NetworkSettings.DnsProvider[] values = NetworkSettings.DnsProvider.values();
        List<Object> labels = new ArrayList<>();
        for (NetworkSettings.DnsProvider value : values) {
            labels.add(dnsLabel(fragment.requireContext(), value));
        }
        int selected = indexOf(values, NetworkSettings.DnsProvider.valueOf(
                binding.settingsDnsValue.getTag().toString()));
        showChoice(fragment, R.string.dns_title, labels, selected, which -> {
            binding.settingsDnsValue.setChoice(R.string.dns_title, labels.get(which));
            binding.settingsDnsValue.setTag(values[which].name());
            renderCustomDns(binding, values[which]);
        });
    }

    private static void showProxyTypeChoice(MainFragment fragment,
                                            DialogSettingsBinding binding) {
        NetworkSettings.ProxyType[] values = NetworkSettings.ProxyType.values();
        List<Object> labels = new ArrayList<>();
        for (NetworkSettings.ProxyType value : values) {
            labels.add(proxyTypeLabel(fragment.requireContext(), value));
        }
        NetworkSettings.ProxyType current = NetworkSettings.ProxyType.valueOf(
                binding.settingsProxyTypeValue.getTag().toString());
        int selected = indexOf(values, current);
        showChoice(fragment, R.string.proxy_type, labels, selected, which -> {
            binding.settingsProxyTypeValue.setChoice(R.string.proxy_type, labels.get(which));
            binding.settingsProxyTypeValue.setTag(values[which].name());
            renderProxyFields(binding);
            renderMirrorField(binding);
        });
    }

    static void showChoice(MainFragment fragment, int titleRes,
                           List<Object> labels, int selected, ChoiceAction action) {
        ChoiceDialog.show(fragment, titleRes, labels, selected, action::run);
    }

    private static NetworkSettings.Config read(DialogSettingsBinding binding) {
        NetworkSettings.Config base = NetworkSettings.load(binding.getRoot().getContext());
        int port;
        try {
            port = Integer.parseInt(text(binding.settingsProxyPort));
        } catch (NumberFormatException exception) {
            port = 0;
        }
        return base.toBuilder()
                .preferredMirror(binding.settingsMirrorValue.getTag().toString())
                .dnsProvider(NetworkSettings.DnsProvider.valueOf(
                        binding.settingsDnsValue.getTag().toString()))
                .customDnsPrimary(text(binding.settingsCustomDnsPrimary))
                .customDnsSecondary(text(binding.settingsCustomDnsSecondary))
                .proxyType(NetworkSettings.ProxyType.valueOf(
                        binding.settingsProxyTypeValue.getTag().toString()))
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
        NetworkSettings.ValidationError error = NetworkSettings.validate(candidate);
        if (error != null) {
            UiToast.show(context, context.getString(error.messageRes),
                    android.widget.Toast.LENGTH_LONG);
            return;
        }
        if (!DIAGNOSING.compareAndSet(false, true)) {
            return;
        }
        binding.settingsNetworkDiagnose.setAlpha(0.6f);
        binding.settingsNetworkStatus.setText(R.string.network_diagnostics_running);
        EXECUTOR.execute(() -> {
            final List<NetworkClient.DiagnosticResult> finalResults;
            if (candidate.proxyType == NetworkSettings.ProxyType.OFF) {
                finalResults = autoProbeResult(context);
            } else {
                List<NetworkClient.DiagnosticResult> results;
                try {
                    results = NetworkClient.getInstance(context).diagnose(candidate);
                } catch (Throwable throwable) {
                    results = java.util.Collections.singletonList(
                            new NetworkClient.DiagnosticResult(
                                    context.getString(R.string.network_diagnostics_result),
                                    false, throwable.getClass().getSimpleName()));
                }
                finalResults = results;
            }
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

    private static List<NetworkClient.DiagnosticResult> autoProbeResult(Context context) {
        NetworkClient client = NetworkClient.getInstance(context);
        com.github.dimzon.rutorushka.tv.data.RutorParser.resetSourceSelection();
        try {
            MirrorProber.Choice choice = new MirrorProber(client).probe();
            String label = context.getString(R.string.network_diagnostics_result);
            if (choice == null) {
                return java.util.Collections.singletonList(
                        new NetworkClient.DiagnosticResult(label, false,
                                context.getString(R.string.network_no_mirror)));
            }
            return java.util.Collections.singletonList(
                    new NetworkClient.DiagnosticResult(label, true, choice.toString()));
        } catch (Throwable throwable) {
            return java.util.Collections.singletonList(
                    new NetworkClient.DiagnosticResult(
                            context.getString(R.string.network_diagnostics_result),
                            false, throwable.getClass().getSimpleName()));
        }
    }

    private static void renderCustomDns(DialogSettingsBinding binding,
                                        NetworkSettings.DnsProvider provider) {
        boolean custom = provider == NetworkSettings.DnsProvider.CUSTOM;
        binding.settingsCustomDnsContainer.setVisibility(
                custom ? View.VISIBLE : View.GONE);
        binding.settingsDnsValue.setNextFocusDownId(custom
                ? R.id.settings_custom_dns_primary : R.id.settings_proxy_type_value);
        binding.settingsProxyTypeValue.setNextFocusUpId(custom
                ? R.id.settings_custom_dns_secondary : R.id.settings_dns_value);
    }

    private static void renderProxyFields(DialogSettingsBinding binding) {
        NetworkSettings.ProxyType type = NetworkSettings.ProxyType.valueOf(
                binding.settingsProxyTypeValue.getTag().toString());
        boolean enabled = type != NetworkSettings.ProxyType.OFF;
        binding.settingsProxyFields.setVisibility(enabled ? View.VISIBLE : View.GONE);
        binding.settingsProxyTypeValue.setNextFocusDownId(enabled
                ? R.id.settings_proxy_host : R.id.settings_tls_trust_all);
        binding.settingsTlsTrustAll.setNextFocusUpId(enabled
                ? R.id.settings_proxy_password : R.id.settings_proxy_type_value);
    }

    /** The mirror selector only makes sense when the user controls the route via a proxy. */
    private static void renderMirrorField(DialogSettingsBinding binding) {
        NetworkSettings.ProxyType type = NetworkSettings.ProxyType.valueOf(
                binding.settingsProxyTypeValue.getTag().toString());
        int visible = type == NetworkSettings.ProxyType.OFF ? View.GONE : View.VISIBLE;
        binding.settingsMirrorValue.setVisibility(visible);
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
        switch (type) {
            case OFF:
                return context.getString(R.string.proxy_off);
            case SOCKS:
                return context.getString(R.string.proxy_socks);
            case HTTP:
            default:
                return context.getString(R.string.proxy_http);
        }
    }

    private static int indexOf(Enum<?>[] values, Enum<?> value) {
        for (int index = 0; index < values.length; index++) {
            if (values[index] == value) {
                return index;
            }
        }
        return 0;
    }

    private static void setText(TvInputControl input, CharSequence value) {
        input.getEditor().setText(value);
    }

    private static String text(TvInputControl input) {
        CharSequence value = input.getEditor().getText();
        return value == null ? "" : value.toString().trim();
    }
}
