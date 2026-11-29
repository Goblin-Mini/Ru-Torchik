package com.github.dimzon.rutorushka.tv.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.github.dimzon.rutorushka.tv.databinding.ItemCategoryBinding;

import java.util.List;

public final class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {
    public interface OnSectionClickListener {
        void onSectionClick(RutorSection section);
    }

    private final List<RutorSection> sections;
    private final OnSectionClickListener clickListener;
    private int selectedPosition = RecyclerView.NO_POSITION;
    private UiScale uiScale = UiScale.LEVEL_1;

    public CategoryAdapter(List<RutorSection> sections, OnSectionClickListener clickListener) {
        this.sections = sections;
        this.clickListener = clickListener;
    }

    public void setUiScale(UiScale value) {
        if (uiScale == value) {
            return;
        }
        uiScale = value;
        notifyItemRangeChanged(0, getItemCount());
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

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryBinding binding = ItemCategoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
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
        private final ItemCategoryBinding binding;

        ViewHolder(ItemCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(RutorSection section, boolean selected) {
            float density = itemView.getResources().getDisplayMetrics().density;
            binding.categoryName.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP,
                    uiScale.getCategoryTextSp());
            ViewGroup.LayoutParams params = binding.getRoot().getLayoutParams();
            params.height = Math.round(uiScale.getCategoryHeightDp() * density);
            binding.getRoot().setLayoutParams(params);
            binding.categoryName.setText(section.getLabelRes());
            binding.categoryName.setActivated(selected);
            binding.categoryName.setEnabled(true);
            binding.categoryName.setOnClickListener(v -> clickListener.onSectionClick(section));
        }
    }
}
