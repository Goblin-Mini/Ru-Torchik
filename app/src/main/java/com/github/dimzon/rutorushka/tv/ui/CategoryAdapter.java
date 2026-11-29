package com.github.dimzon.rutorushka.tv.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.github.dimzon.rutorushka.tv.R;
import com.github.dimzon.rutorushka.tv.databinding.ItemCategoryBinding;
import com.github.dimzon.rutorushka.tv.databinding.ItemCategorySettingsBinding;

import java.util.List;

public final class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {
    private static final int VIEW_TYPE_CATEGORY = 0;
    private static final int VIEW_TYPE_SETTINGS = 1;

    public interface OnSectionClickListener {
        void onSectionClick(RutorSection section);
    }

    private final List<RutorSection> sections;
    private final OnSectionClickListener clickListener;
    private int selectedPosition = RecyclerView.NO_POSITION;

    public CategoryAdapter(List<RutorSection> sections, OnSectionClickListener clickListener) {
        this.sections = sections;
        this.clickListener = clickListener;
    }

    public void select(RutorSection section) {
        int position = sections.indexOf(section);
        if (position < 0) {
            return;
        }
        if (position == selectedPosition) {
            notifyItemChanged(position);
            return;
        }
        int previous = selectedPosition;
        selectedPosition = position;
        if (previous != RecyclerView.NO_POSITION) {
            notifyItemChanged(previous);
        }
        notifyItemChanged(position);
    }

    @Override
    public int getItemViewType(int position) {
        return sections.get(position) == RutorSection.SETTINGS
                ? VIEW_TYPE_SETTINGS : VIEW_TYPE_CATEGORY;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_TYPE_SETTINGS) {
            ItemCategorySettingsBinding binding = ItemCategorySettingsBinding.inflate(
                    inflater, parent, false);
            return new ViewHolder(binding.getRoot(), binding.categoryName);
        }
        ItemCategoryBinding binding = ItemCategoryBinding.inflate(inflater, parent, false);
        return new ViewHolder(binding.getRoot(), binding.categoryName);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(sections.get(position), position == selectedPosition);
    }

    @Override
    public int getItemCount() {
        return sections.size();
    }

    final class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView categoryName;

        ViewHolder(View itemView, TextView categoryName) {
            super(itemView);
            this.categoryName = categoryName;
        }

        void bind(RutorSection section, boolean selected) {
            categoryName.setText(section.getLabelRes());
            categoryName.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    iconFor(section), 0, 0, 0);
            categoryName.setActivated(selected);
            categoryName.setEnabled(true);
            categoryName.setOnClickListener(v -> clickListener.onSectionClick(section));
            UiApplier.INSTANCE.bind(itemView);
        }

        private int iconFor(RutorSection section) {
            if (section.isSearch()) {
                return R.drawable.ic_section_search;
            }
            if (section.isFavorites()) {
                return R.drawable.ic_section_favorites;
            }
            if (section.isHistory()) {
                return R.drawable.ic_section_history;
            }
            if (section == RutorSection.SETTINGS) {
                return R.drawable.ic_section_settings;
            }
            return 0;
        }
    }
}
