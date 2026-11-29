package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;

import androidx.annotation.NonNull;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.databinding.ActivityMainBinding;

public final class MainActivity extends FullscreenActivity {
    public static final String EXTRA_HOME_ITEM = "home_item";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
