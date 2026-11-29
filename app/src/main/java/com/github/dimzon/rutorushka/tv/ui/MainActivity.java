package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.data.TorrentItem;
import com.github.dimzon.rutorushka.tv.databinding.ActivityMainBinding;

public final class MainActivity extends FullscreenActivity {
    public static final String EXTRA_HOME_ITEM = "home_item";
    private static final long BACK_EXIT_INTERVAL_MS = 5_000L;
    private long lastBackPressUptimeMs;
    private final OnBackPressedCallback rootBackCallback = new OnBackPressedCallback(true) {
        @Override
        public void handleOnBackPressed() {
            Fragment fragment = getSupportFragmentManager()
                    .findFragmentById(R.id.main_browse_fragment_container);
            if (fragment instanceof MainFragment
                    && ((MainFragment) fragment).handleBackPressed()) {
                return;
            }
            long now = SystemClock.elapsedRealtime();
            if (lastBackPressUptimeMs != 0L
                    && now - lastBackPressUptimeMs <= BACK_EXIT_INTERVAL_MS) {
                lastBackPressUptimeMs = 0L;
                finishAndRemoveTask();
                return;
            }
            lastBackPressUptimeMs = now;
            UiToast.show(MainActivity.this, getString(R.string.msg_press_again_to_exit),
                    Toast.LENGTH_SHORT);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getOnBackPressedDispatcher().addCallback(this, rootBackCallback);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.main_browse_fragment_container, new MainFragment())
                    .commitNow();
        }
        openHomeItem(getIntent());
    }

    @Override
    protected void onPause() {
        lastBackPressUptimeMs = 0L;
        super.onPause();
    }

    @Override
    protected void onStop() {
        lastBackPressUptimeMs = 0L;
        super.onStop();
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openHomeItem(intent);
    }

    public static Intent createMainIntent(Context context) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return intent;
    }

    public static Intent createHomeItemIntent(Context context, TorrentItem item) {
        Intent intent = createMainIntent(context);
        intent.putExtra(EXTRA_HOME_ITEM, true);
        intent.putExtra(DetailsActivity.DETAIL_URL, item.getDetailUrl());
        intent.putExtra(DetailsActivity.IS_FREE_CONTENT, item.isFreeContent());
        intent.putExtra(DetailsActivity.TORRENT_TITLE, item.getTitle());
        intent.putExtra(DetailsActivity.TORRENT_SIZE, item.getSize());
        intent.putExtra(DetailsActivity.TORRENT_SEEDS, item.getSeeds());
        intent.putExtra(DetailsActivity.TORRENT_LEECHERS, item.getLeechers());
        return intent;
    }

    private void openHomeItem(Intent sourceIntent) {
        if (sourceIntent == null
                || !sourceIntent.getBooleanExtra(EXTRA_HOME_ITEM, false)) {
            return;
        }
        sourceIntent.removeExtra(EXTRA_HOME_ITEM);
        String detailUrl = sourceIntent.getStringExtra(DetailsActivity.DETAIL_URL);
        if (detailUrl == null || detailUrl.trim().isEmpty()) {
            return;
        }
        Intent intent = new Intent(this, DetailsActivity.class);
        intent.putExtra(DetailsActivity.DETAIL_URL, detailUrl);
        intent.putExtra(DetailsActivity.IS_FREE_CONTENT,
                sourceIntent.getBooleanExtra(DetailsActivity.IS_FREE_CONTENT, false));
        intent.putExtra(DetailsActivity.TORRENT_TITLE,
                valueOrEmpty(sourceIntent.getStringExtra(DetailsActivity.TORRENT_TITLE)));
        intent.putExtra(DetailsActivity.TORRENT_SIZE,
                valueOrEmpty(sourceIntent.getStringExtra(DetailsActivity.TORRENT_SIZE)));
        intent.putExtra(DetailsActivity.TORRENT_SEEDS,
                valueOrEmpty(sourceIntent.getStringExtra(DetailsActivity.TORRENT_SEEDS)));
        intent.putExtra(DetailsActivity.TORRENT_LEECHERS,
                valueOrEmpty(sourceIntent.getStringExtra(DetailsActivity.TORRENT_LEECHERS)));
        startActivity(intent);
    }

    private static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
