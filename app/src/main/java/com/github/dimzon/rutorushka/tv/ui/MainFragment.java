package com.github.dimzon.rutorushka.tv.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.dimzon.rutorushka.tv.BuildConfig;
import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.data.FavoritesStore;
import com.github.dimzon.rutorushka.tv.tv.HomeChannelsManager;
import com.github.dimzon.rutorushka.tv.data.RecentlyOpenedStore;
import com.github.dimzon.rutorushka.tv.data.RutorParser;
import com.github.dimzon.rutorushka.tv.data.SearchHistoryStore;
import com.github.dimzon.rutorushka.tv.data.TorrentItem;
import com.github.dimzon.rutorushka.tv.data.TorrentSort;
import com.github.dimzon.rutorushka.tv.data.WatchHistoryStore;
import com.github.dimzon.rutorushka.tv.databinding.DialogSettingsBinding;
import com.github.dimzon.rutorushka.tv.databinding.FragmentMainBinding;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

public final class MainFragment extends Fragment {
    private static final int PAGE_BUTTON_COUNT = 5;
    private static final String PREFS_UI = "main_ui";
    private static final String PREF_SORT = "torrent_sort";
    private static final String STATE_SECTION = "section";
    private static final String STATE_PAGE = "page";
    private static final String STATE_QUERY = "query";

    private final RutorParser parser = new RutorParser();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ActivityResultLauncher<Intent> voiceSearchLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    this::handleVoiceSearchResult);

    private FragmentMainBinding binding;
    private Dialog settingsDialog;
    private final List<Dialog> shownDialogs = new ArrayList<>();
    private CategoryAdapter categoryAdapter;
    private TorrentListAdapter torrentAdapter;
    private FavoritesStore favoritesStore;
    private WatchHistoryStore watchHistoryStore;
    private RecentlyOpenedStore recentlyOpenedStore;
    private SearchHistoryStore searchHistoryStore;
    private HomeChannelsManager homeChannelsManager;

    private RutorSection currentSection = RutorSection.KINO;
    private int currentPage;
    private String currentQuery = "";
    private TorrentSort currentSort = TorrentSort.SEEDERS;
    private final AppearanceState.Listener appearanceListener = (scale, fontType) -> {
        if (binding == null) {
            return;
        }
        UiApplier.INSTANCE.refreshAll();
        fitCategoryPanelWidth();
        refreshSearchHistorySuggestions();
    };
    private int loadGeneration;
    private boolean viewReady;
    private boolean firstResume = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMainBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        currentSection = RutorSection.fromString(
                savedInstanceState == null ? null : savedInstanceState.getString(STATE_SECTION));
        currentPage = Math.max(0, savedInstanceState == null ? 0 : savedInstanceState.getInt(STATE_PAGE));
        currentQuery = savedInstanceState == null ? "" :
                nullableString(savedInstanceState.getString(STATE_QUERY));
        SharedPreferences preferences = requireContext()
                .getSharedPreferences(PREFS_UI, requireContext().MODE_PRIVATE);
        currentSort = preferences.getString(PREF_SORT, null) == null
                ? TorrentSort.SEEDERS : TorrentSort.fromString(preferences.getString(PREF_SORT, null));

        favoritesStore = new FavoritesStore(requireContext());
        watchHistoryStore = new WatchHistoryStore(requireContext());
        recentlyOpenedStore = new RecentlyOpenedStore(requireContext());
        searchHistoryStore = new SearchHistoryStore(requireContext());
        homeChannelsManager = new HomeChannelsManager(requireContext());

        setupViews();
        UiApplier.INSTANCE.bind(binding.getRoot());
        categoryAdapter = new CategoryAdapter(Arrays.asList(RutorSection.values()), this::selectSection);
        categoryAdapter.select(currentSection);
        binding.categoryList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.categoryList.setAdapter(categoryAdapter);

        torrentAdapter = new TorrentListAdapter(this::openItem, this::onRightAction,
                this::focusNextPageButton);
        torrentAdapter.setFavoriteLookup(favoritesStore::contains);
        binding.torrentList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.torrentList.setAdapter(torrentAdapter);

        AppearanceState.INSTANCE.addListener(appearanceListener);
        fitCategoryPanelWidth();
        viewReady = true;
        firstResume = true;
        if (savedInstanceState == null && !currentSection.isSearch()) {
            binding.categoryList.post(() -> focusCategory(currentSection));
        }
        homeChannelsManager.syncAsync();
        loadSection(currentSection, currentPage, false);
    }

    private void setupViews() {
        binding.searchInput.setText(currentQuery);
        refreshSearchHistorySuggestions();
        binding.searchInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                binding.searchInput.post(binding.searchInput::showDropDown);
            }
        });
        binding.searchInput.setOnItemClickListener((parent, view, position, id) -> submitSearch());
        binding.searchInput.setOnEscapeListener(() -> handleBackPressed());
        binding.searchInput.setOnEditorActionListener((textView, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN)) {
                submitSearch();
                return true;
            }
            return false;
        });
        binding.searchButton.setOnClickListener(v -> submitSearch());
        binding.voiceSearchButton.setOnClickListener(v -> launchVoiceSearch());
    }

    private void refreshSearchHistorySuggestions() {
        if (binding == null || searchHistoryStore == null) {
            return;
        }
        AppearanceArrayAdapter adapter = new AppearanceArrayAdapter(requireContext(),
                searchHistoryStore.items());
        binding.searchInput.setAdapter(adapter);
    }

    boolean handleBackPressed() {
        if (!isSearchUiActive()) {
            return false;
        }
        if (hideKeyboard()) {
            return true;
        }
        if (binding.searchInput.isPopupShowing()) {
            binding.searchInput.dismissDropDown();
            return true;
        }
        if (binding.searchInput.getVisibility() == View.VISIBLE
                && binding.searchInput.hasFocus()) {
            binding.searchInput.clearFocus();
            focusCategory(RutorSection.SEARCH);
            return true;
        }
        return false;
    }

    private boolean isSearchUiActive() {
        return binding != null && binding.searchPanel.getVisibility() == View.VISIBLE;
    }

    private void selectSection(RutorSection section) {
        if (section == RutorSection.SETTINGS) {
            showSettingsDialog();
            return;
        }
        if (!section.isSearch() && section != currentSection) {
            loadSection(section, 0, false);
        } else if (section.isSearch()) {
            loadSection(section, 0, false);
            focusSearchInput();
        }
    }

    void loadSection(RutorSection section, int page, boolean focusFirstTorrent) {
        if (!viewReady || binding == null || torrentAdapter == null) {
            return;
        }
        currentSection = section;
        currentPage = section.isFavorites() || section.isHistory() ? 0 : Math.max(0, page);
        final int generation = ++loadGeneration;
        categoryAdapter.select(section);
        torrentAdapter.submitList(new ArrayList<>());
        showEmptyState(0);
        binding.pageContainer.removeAllViews();
        binding.searchPanel.setVisibility(section.isSearch() ? View.VISIBLE : View.GONE);
        if (!section.isSearch()) {
            hideKeyboard();
        }

        if (section.isSearch() && currentQuery.trim().isEmpty()) {
            return;
        }
        if (section.isFavorites()) {
            commitLocalList(favoritesStore.items(), -1, focusFirstTorrent);
            return;
        }
        if (section.isHistory()) {
            commitLocalList(watchHistoryStore.items(), -1, focusFirstTorrent);
            return;
        }

        final int requestedPage = currentPage;
        final TorrentSort requestedSort = currentSort;
        final String requestedQuery = currentQuery;
        try {
            executor.execute(() -> {
                List<TorrentItem> result;
                try {
                    if (section.isSearch()) {
                        result = parser.searchTorrents(requestedQuery, requestedPage, requestedSort);
                    } else if (section.getCategoryId() != null) {
                        result = parser.getCategoryList(requestedPage,
                                section.getCategoryId(), requestedSort);
                    } else {
                        result = parser.getMainList(requestedPage, requestedSort);
                    }
                } catch (Exception exception) {
                    postLoadError(generation, exception);
                    return;
                }
                postRemoteResult(generation, section, result, focusFirstTorrent);
            });
        } catch (RejectedExecutionException ignored) {
            // The fragment is already being destroyed.
        }
    }

    private void postRemoteResult(int generation, RutorSection section,
                                  List<TorrentItem> loaded, boolean focusFirstTorrent) {
        android.app.Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (!isCurrentLoad(generation)) {
                return;
            }
            List<TorrentItem> results = loaded == null
                    ? new ArrayList<>() : new ArrayList<>(loaded);
            for (TorrentItem item : results) {
                item.setFreeContent(section.isFreeContent());
            }
            Integer categoryId = section.getCategoryId();
            if (categoryId != null && (categoryId == 1 || categoryId == 4)) {
                homeChannelsManager.syncCategoryFeed(categoryId, new ArrayList<>(results));
            }
            torrentAdapter.submitList(results, () -> {
                if (!isCurrentLoad(generation)) {
                    return;
                }
                binding.torrentList.scrollToPosition(0);
                renderPageNumbers();
                if (focusFirstTorrent && !results.isEmpty()) {
                    focusTorrentPosition(0);
                }
            });
            showEmptyState(results.isEmpty()
                    ? (section.isSearch() ? R.string.search_empty_results : R.string.no_torrents)
                    : 0);
        });
    }

    private void postLoadError(int generation, Exception exception) {
        android.util.Log.e("RutorushkaLoad", "Catalog load failed", exception);
        android.app.Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (!isCurrentLoad(generation)) {
                return;
            }
            String message = exception.getMessage();
            if (TextUtils.isEmpty(message)) {
                showToast(R.string.network_error);
            } else {
                showToast(message);
            }
            renderPageNumbers();
        });
    }

    private boolean isCurrentLoad(int generation) {
        return viewReady && binding != null && generation == loadGeneration && isAdded();
    }

    private void commitLocalList(List<TorrentItem> items, int preferredPosition,
                                 boolean focusFirst) {
        List<TorrentItem> results = items == null ? new ArrayList<>() : new ArrayList<>(items);
        binding.pageContainer.removeAllViews();
        torrentAdapter.submitList(results, () -> {
            if (!viewReady || binding == null) {
                return;
            }
            binding.torrentList.scrollToPosition(0);
            if (!results.isEmpty()) {
                int position = focusFirst ? 0
                        : Math.max(0, Math.min(preferredPosition, results.size() - 1));
                if (focusFirst || preferredPosition >= 0) {
                    focusTorrentPosition(position);
                }
            }
        });
        showEmptyState(results.isEmpty()
                ? (currentSection.isFavorites()
                        ? R.string.favorites_empty : R.string.watch_history_empty)
                : 0);
    }

    void toggleFavorite(TorrentItem item) {
        if (favoritesStore == null || torrentAdapter == null) {
            return;
        }
        int position = findPosition(item);
        boolean added = favoritesStore.toggle(item);
        if (currentSection.isFavorites()) {
            List<TorrentItem> favorites = favoritesStore.items();
            commitLocalList(favorites, position, false);
            if (favorites.isEmpty()) {
                binding.categoryList.post(() -> focusCategory(RutorSection.FAVORITES));
            }
        } else if (position >= 0) {
            torrentAdapter.notifyItemChanged(position);
        }
        showToast(added ? R.string.favorite_added : R.string.favorite_removed);
        homeChannelsManager.syncAsync();
    }

    void removeHistoryItem(TorrentItem item) {
        if (watchHistoryStore == null || torrentAdapter == null) {
            return;
        }
        int position = findPosition(item);
        if (!watchHistoryStore.remove(item.getDetailUrl())) {
            return;
        }
        List<TorrentItem> remaining = watchHistoryStore.items();
        commitLocalList(remaining, position, false);
        if (remaining.isEmpty()) {
            binding.categoryList.post(() -> focusCategory(RutorSection.HISTORY));
        }
        showToast(R.string.watch_history_removed);
        homeChannelsManager.syncAsync();
    }

    private int findPosition(TorrentItem item) {
        List<TorrentItem> current = torrentAdapter.getCurrentList();
        for (int position = 0; position < current.size(); position++) {
            if (TextUtils.equals(current.get(position).getDetailUrl(), item.getDetailUrl())) {
                return position;
            }
        }
        return -1;
    }

    private void onRightAction(TorrentItem item) {
        if (currentSection.isHistory()) {
            removeHistoryItem(item);
        } else {
            toggleFavorite(item);
        }
    }

    private void openItem(TorrentItem item) {
        if (item == null || item.getDetailUrl().trim().isEmpty()) {
            return;
        }
        recentlyOpenedStore.add(item);
        homeChannelsManager.syncOpenedItem(item);
        startActivity(DetailsActivity.createIntent(requireContext(), item, false));
    }

    void focusTorrentPosition(int position) {
        if (!viewReady || binding == null || torrentAdapter.getItemCount() == 0) {
            return;
        }
        int safePosition = Math.max(0, Math.min(position, torrentAdapter.getItemCount() - 1));
        binding.torrentList.scrollToPosition(safePosition);
        binding.torrentList.post(() -> requestTorrentFocus(safePosition, 0));
    }

    private void requestTorrentFocus(int position, int attempt) {
        if (!viewReady || binding == null || attempt > 2) {
            return;
        }
        RecyclerView.ViewHolder holder = binding.torrentList.findViewHolderForAdapterPosition(position);
        if (holder != null) {
            holder.itemView.requestFocus();
        } else {
            binding.torrentList.post(() -> requestTorrentFocus(position, attempt + 1));
        }
    }

    void focusCategory(int position) {
        if (!viewReady || binding == null || categoryAdapter == null || position < 0) {
            return;
        }
        binding.categoryList.scrollToPosition(position);
        binding.categoryList.post(() -> requestCategoryFocus(position, 0));
    }

    private void focusCategory(RutorSection section) {
        focusCategory(Arrays.asList(RutorSection.values()).indexOf(section));
    }

    private void requestCategoryFocus(int position, int attempt) {
        if (!viewReady || binding == null || attempt > 2) {
            return;
        }
        RecyclerView.ViewHolder holder = binding.categoryList.findViewHolderForAdapterPosition(position);
        if (holder != null) {
            holder.itemView.requestFocus();
        } else {
            binding.categoryList.post(() -> requestCategoryFocus(position, attempt + 1));
        }
    }

    void renderPageNumbers() {
        if (binding == null) {
            return;
        }
        binding.pageContainer.removeAllViews();
        if (currentSection.isFavorites() || currentSection.isHistory() || currentSection.isSearch()
                && currentQuery.trim().isEmpty()) {
            return;
        }
        int start = Math.max(currentPage - 2, 0);
        for (int index = 0; index < PAGE_BUTTON_COUNT; index++) {
            binding.pageContainer.addView(createPageButton(start + index));
        }
    }

    boolean focusNextPageButton() {
        if (binding == null) {
            return false;
        }
        int nextPage = currentPage + 1;
        for (int index = 0; index < binding.pageContainer.getChildCount(); index++) {
            View child = binding.pageContainer.getChildAt(index);
            if (child.getTag() instanceof Integer && ((Integer) child.getTag()) == nextPage) {
                child.post(child::requestFocus);
                return true;
            }
        }
        return false;
    }

    private TextView createPageButton(int page) {
        float density = getResources().getDisplayMetrics().density;
        TextView button = new TextView(requireContext());
        button.setText(String.valueOf(page + 1));
        button.setTag(page);
        button.setTextColor(Color.WHITE);
        button.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13.0f);
        button.setGravity(android.view.Gravity.CENTER);
        button.setFocusable(true);
        button.setClickable(true);
        button.setActivated(page == currentPage);
        int horizontalPadding = Math.round(14.0f * density);
        int verticalPadding = Math.round(5.0f * density);
        int margin = Math.round(4.0f * density);
        button.setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding);
        button.setBackgroundResource(R.drawable.bg_tv_list_item);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        params.setMarginStart(margin);
        params.setMarginEnd(margin);
        button.setLayoutParams(params);
        button.setOnClickListener(v -> {
            if (page != currentPage) {
                loadSection(currentSection, page, true);
            }
        });
        UiApplier.INSTANCE.bind(button);
        return button;
    }

    private void submitSearch() {
        if (binding == null) {
            return;
        }
        String query = binding.searchInput.getText().toString().trim();
        if (query.isEmpty()) {
            showToast(R.string.search_empty);
            return;
        }
        currentQuery = query;
        searchHistoryStore.add(query);
        refreshSearchHistorySuggestions();
        binding.searchInput.dismissDropDown();
        hideKeyboard();
        loadSection(RutorSection.SEARCH, 0, false);
    }

    private void launchVoiceSearch() {
        hideKeyboard();
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_search_prompt));
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try {
            voiceSearchLauncher.launch(intent);
        } catch (ActivityNotFoundException exception) {
            showToast(R.string.voice_search_unavailable);
            if (binding != null) {
                binding.voiceSearchButton.requestFocus();
            }
        }
    }

    private void handleVoiceSearchResult(androidx.activity.result.ActivityResult result) {
        if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
            showToast(R.string.voice_search_no_result);
            return;
        }
        ArrayList<String> matches = result.getData().getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS);
        if (matches == null || matches.isEmpty() || matches.get(0).trim().isEmpty()) {
            showToast(R.string.voice_search_no_result);
            return;
        }
        if (binding != null) {
            binding.searchInput.setText(matches.get(0));
            binding.searchInput.setSelection(matches.get(0).length());
        }
        submitSearch();
    }

    private void focusSearchInput() {
        if (binding == null) {
            return;
        }
        binding.searchInput.post(() -> {
            if (binding == null) {
                return;
            }
            binding.searchInput.requestFocus();
            InputMethodManager imm = (InputMethodManager) requireContext()
                    .getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(binding.searchInput, InputMethodManager.SHOW_IMPLICIT);
            }
        });
    }

    private boolean isImeVisible() {
        if (binding == null || getContext() == null) {
            return false;
        }
        View root = binding.getRoot();
        int threshold = Math.max(Math.round(48.0f * getResources().getDisplayMetrics().density),
                root.getHeight() / 8);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            android.view.WindowInsets insets = root.getRootWindowInsets();
            return insets != null
                    && insets.getInsets(android.view.WindowInsets.Type.ime()).bottom > threshold;
        }
        Rect visibleFrame = new Rect();
        root.getWindowVisibleDisplayFrame(visibleFrame);
        return root.getHeight() - visibleFrame.bottom > threshold;
    }

    private boolean hideKeyboard() {
        if (!isImeVisible()) {
            return false;
        }
        InputMethodManager imm = (InputMethodManager) requireContext()
                .getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(binding.searchInput.getWindowToken(), 0);
        }
        return true;
    }

    private void showSettingsDialog() {
        if (!viewReady || binding == null || settingsDialog != null) {
            return;
        }
        final Dialog dialog = new Dialog(requireContext());
        final DialogSettingsBinding dialogBinding = DialogSettingsBinding.inflate(
                LayoutInflater.from(requireContext()));
        dialog.setContentView(dialogBinding.getRoot());
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        final TextView[] sortViews = {
                dialogBinding.settingsSortSeeders,
                dialogBinding.settingsSortNewest,
                dialogBinding.settingsSortLeechers,
                dialogBinding.settingsSortSize
        };
        final TorrentSort[] sorts = {
                TorrentSort.SEEDERS, TorrentSort.NEWEST, TorrentSort.LEECHERS,
                TorrentSort.SIZE
        };
        final Runnable renderSortSelection = () -> {
            for (int index = 0; index < sorts.length; index++) {
                sortViews[index].setActivated(sorts[index] == currentSort);
            }
        };
        renderSortSelection.run();
        for (int index = 0; index < sorts.length; index++) {
            final TorrentSort sort = sorts[index];
            sortViews[index].setOnClickListener(v -> selectSort(sort, renderSortSelection));
        }

        final SeekBar scaleSeekBar = dialogBinding.settingsUiScale;
        final TextView scaleValue = dialogBinding.settingsUiScaleValue;
        scaleSeekBar.setProgress(AppearanceState.INSTANCE.getScalePercent() - UiScale.MIN_PERCENT);
        scaleValue.setText(AppearanceState.INSTANCE.getScalePercent() + "%");
        scaleSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int percent = progress + UiScale.MIN_PERCENT;
                scaleValue.setText(percent + "%");
                selectScale(UiScale.fromPercent(percent));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        final TextView[] fontTypeViews = {
                dialogBinding.settingsFontSystem,
                dialogBinding.settingsFontPlay,
                dialogBinding.settingsFontPtSansNarrow
        };
        final AppearanceState.FontType[] fontTypes = {
                AppearanceState.FontType.SYSTEM,
                AppearanceState.FontType.PLAY,
                AppearanceState.FontType.PT_SANS_NARROW
        };
        final AppearanceState.FontType[] selectedFontType = {
                AppearanceState.INSTANCE.getFontType()
        };
        final Runnable renderFontSelection = () -> {
            for (int index = 0; index < fontTypes.length; index++) {
                fontTypeViews[index].setActivated(fontTypes[index] == selectedFontType[0]);
            }
        };
        renderFontSelection.run();
        for (int index = 0; index < fontTypes.length; index++) {
            final AppearanceState.FontType fontType = fontTypes[index];
            fontTypeViews[index].setOnClickListener(v -> {
                if (fontType == selectedFontType[0]) {
                    return;
                }
                selectedFontType[0] = fontType;
                AppearanceState.INSTANCE.setFont(fontType);
                renderFontSelection.run();
            });
        }

        NetworkSettingsUi.bind(this, dialogBinding,
                () -> loadSection(currentSection, currentPage, false));

        final Runnable updateHistoryButton = () -> {
            boolean hasHistory = watchHistoryStore != null && watchHistoryStore.hasAny();
            dialogBinding.settingsHistoryClear.setEnabled(hasHistory);
            dialogBinding.settingsHistoryClear.setAlpha(hasHistory ? 1.0f : 0.45f);
        };
        updateHistoryButton.run();
        dialogBinding.settingsHistoryClear.setOnClickListener(v -> confirmClearHistory(updateHistoryButton));
        dialogBinding.settingsVersion.setText(
                getString(R.string.settings_version, BuildConfig.VERSION_NAME));
        dialogBinding.settingsClose.setOnClickListener(v -> dialog.dismiss());
        dialog.setOnShowListener(ignored -> {
            if (window == null) {
                return;
            }
            WindowManager.LayoutParams params = window.getAttributes();
            params.width = Math.min(Math.round(900.0f * getResources().getDisplayMetrics().density),
                    Math.round(getResources().getDisplayMetrics().widthPixels * 0.90f));
            params.height = Math.round(getResources().getDisplayMetrics().heightPixels * 0.94f);
            window.setAttributes(params);
            TextView selectedSort = sortViews[0];
            for (int index = 0; index < sorts.length; index++) {
                if (sorts[index] == currentSort) {
                    selectedSort = sortViews[index];
                }
            }
            selectedSort.requestFocus();
        });
        settingsDialog = dialog;
        showTrackedDialog(dialog, () -> {
            if (settingsDialog == dialog) {
                settingsDialog = null;
            }
        });
        UiApplier.INSTANCE.trackDialog(dialog);
        FullscreenActivity.applyFullscreen(window);
    }

    void showTrackedDialog(Dialog dialog, @Nullable Runnable onDismiss) {
        if (!viewReady || binding == null || !isAdded() || dialog.isShowing()) {
            return;
        }
        final View invokingView = binding.getRoot().findFocus();
        shownDialogs.add(dialog);
        try {
            DialogBackAdapter.show(this, dialog, () -> {
                shownDialogs.remove(dialog);
                if (onDismiss != null) {
                    onDismiss.run();
                }
                if (viewReady && invokingView != null && invokingView.isAttachedToWindow()) {
                    invokingView.requestFocus();
                }
            });
        } catch (RuntimeException exception) {
            shownDialogs.remove(dialog);
            throw exception;
        }
    }

    private void selectSort(TorrentSort sort, Runnable renderSelection) {
        if (sort == currentSort) {
            return;
        }
        currentSort = sort;
        requireContext().getSharedPreferences(PREFS_UI, requireContext().MODE_PRIVATE)
                .edit().putString(PREF_SORT, sort.name()).apply();
        renderSelection.run();
        loadSection(currentSection, 0, false);
    }

    private void selectScale(UiScale scale) {
        AppearanceState.INSTANCE.setScale(scale);
    }

    private void confirmClearHistory(Runnable updateHistoryButton) {
        AlertDialog confirmDialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.watch_history_clear_title)
                .setMessage(R.string.watch_history_clear_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.watch_history_clear_confirm, (dialog, which) -> {
                    if (watchHistoryStore.clear()) {
                        if (currentSection.isHistory()) {
                            commitLocalList(new ArrayList<>(), -1, false);
                            focusCategory(RutorSection.HISTORY);
                        }
                        homeChannelsManager.syncAsync();
                        showToast(R.string.watch_history_cleared);
                    }
                    updateHistoryButton.run();
                })
                .create();
        showTrackedDialog(confirmDialog, null);
        UiApplier.INSTANCE.trackDialog(confirmDialog);
        FullscreenActivity.applyFullscreen(confirmDialog.getWindow());
    }

    private void fitCategoryPanelWidth() {
        if (binding == null || getContext() == null) {
            return;
        }
        android.util.DisplayMetrics metrics = getResources().getDisplayMetrics();
        UiScale scale = AppearanceState.INSTANCE.getScale();
        float factor = scale.getFactor();
        Paint paint = new Paint();
        paint.setTypeface(UiApplier.INSTANCE.getCurrentTypeface(requireContext(), false));
        float maxTextWidth = 0.0f;
        boolean widestHasIcon = false;
        for (RutorSection section : RutorSection.values()) {
            float baselineSp = section == RutorSection.SETTINGS ? 15.0f : 16.0f;
            paint.setTextSize(baselineSp * factor * metrics.scaledDensity);
            float width = paint.measureText(getString(section.getLabelRes()));
            if (width > maxTextWidth) {
                maxTextWidth = width;
                widestHasIcon = section.isSearch() || section.isFavorites()
                        || section.isHistory() || section == RutorSection.SETTINGS;
            }
        }
        float iconWidth = widestHasIcon ? 36.0f * factor * metrics.density : 0.0f;
        float contentWidth = maxTextWidth * 1.15f + iconWidth
                + 36.0f * factor * metrics.density;
        float panelWidth = Math.max(120.0f * factor * metrics.density,
                contentWidth + 16.0f * factor * metrics.density);
        ViewGroup.LayoutParams params = binding.categoryPanel.getLayoutParams();
        params.width = Math.round(panelWidth);
        binding.categoryPanel.setLayoutParams(params);
    }

    private void showEmptyState(int messageRes) {
        if (binding == null) {
            return;
        }
        boolean show = messageRes != 0;
        binding.torrentList.setVisibility(show ? View.GONE : View.VISIBLE);
        binding.emptyState.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            binding.emptyState.setText(messageRes);
        }
    }

    private void showToast(int messageRes) {
        if (getContext() != null) {
            UiToast.show(requireContext(), getString(messageRes), android.widget.Toast.LENGTH_SHORT);
        }
    }

    private void showToast(String message) {
        if (getContext() != null) {
            UiToast.show(requireContext(), message, android.widget.Toast.LENGTH_LONG);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!viewReady || binding == null) {
            return;
        }
        torrentAdapter.notifyItemRangeChanged(0, torrentAdapter.getItemCount());
        refreshSearchHistorySuggestions();
        if (!firstResume) {
            if (currentSection.isFavorites()) {
                commitLocalList(favoritesStore.items(), -1, false);
            } else if (currentSection.isHistory()) {
                commitLocalList(watchHistoryStore.items(), -1, false);
            }
        }
        firstResume = false;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString(STATE_SECTION, currentSection.name());
        outState.putInt(STATE_PAGE, currentPage);
        outState.putString(STATE_QUERY, currentQuery);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onDestroyView() {
        loadGeneration++;
        viewReady = false;
        firstResume = true;
        AppearanceState.INSTANCE.removeListener(appearanceListener);
        for (Dialog dialog : new ArrayList<>(shownDialogs)) {
            dialog.dismiss();
        }
        shownDialogs.clear();
        settingsDialog = null;
        binding = null;
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private static String nullableString(String value) {
        return value == null ? "" : value;
    }

}
