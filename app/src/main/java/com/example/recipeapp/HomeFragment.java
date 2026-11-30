package com.example.recipeapp;

import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private static final String[] CATEGORY_NAMES = {"All", "Breakfast", "Lunch", "Dinner", "Dessert"};

    private RecipeRepository repository;
    private FolderRecipesAdapter adapter;

    private final MaterialButton[] categoryButtons = new MaterialButton[5];
    private final MaterialButton[] prepButtons = new MaterialButton[4];
    private int selectedCategory = 0;
    private int selectedPrep = 0;

    private View layoutFavorites;
    private LinearLayout rowFavorites;
    private TextView tvRecipeCount;
    private TextView tvEmpty;
    private TextView tvBadge;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = RecipeRepository.getInstance();
        repository.init(requireContext());

        layoutFavorites = view.findViewById(R.id.layout_home_favorites);
        rowFavorites = view.findViewById(R.id.row_home_favorites);
        tvRecipeCount = view.findViewById(R.id.tv_home_recipe_count);
        tvEmpty = view.findViewById(R.id.tv_home_empty);
        tvBadge = view.findViewById(R.id.tv_profile_badge);
        RecyclerView rvRecipes = view.findViewById(R.id.rv_home_recipes);

        int[] categoryIds = {
                R.id.btn_cat_all, R.id.btn_cat_breakfast, R.id.btn_cat_lunch,
                R.id.btn_cat_dinner, R.id.btn_cat_dessert
        };
        for (int i = 0; i < categoryIds.length; i++) {
            final int index = i;
            categoryButtons[i] = view.findViewById(categoryIds[i]);
            categoryButtons[i].setOnClickListener(v -> {
                selectedCategory = index;
                refresh();
            });
        }

        int[] prepIds = {
                R.id.btn_prep_any, R.id.btn_prep_under15, R.id.btn_prep_15_30, R.id.btn_prep_30plus
        };
        for (int i = 0; i < prepIds.length; i++) {
            final int index = i;
            prepButtons[i] = view.findViewById(prepIds[i]);
            prepButtons[i].setOnClickListener(v -> {
                selectedPrep = index;
                refresh();
            });
        }

        rvRecipes.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new FolderRecipesAdapter(new FolderRecipesAdapter.OnFolderRecipeListener() {
            @Override
            public void onRecipeClick(Recipe recipe) {
                openRecipe(recipe);
            }

            @Override
            public void onFavoriteClick(Recipe recipe) {
                repository.toggleFavorite(recipe);
                refresh();
            }
        });
        rvRecipes.setAdapter(adapter);

        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            refresh();
        }
    }

    private void refresh() {
        if (!isAdded()) {
            return;
        }

        tvBadge.setText(UserSettings.getInitials(requireContext()));

        for (int i = 0; i < categoryButtons.length; i++) {
            styleChip(categoryButtons[i], i == selectedCategory, R.color.orange_light, R.color.orange_dark);
        }
        for (int i = 0; i < prepButtons.length; i++) {
            styleChip(prepButtons[i], i == selectedPrep, R.color.green_light, R.color.green_dark_font);
        }

        List<Recipe> all = repository.getAllRecipes();
        List<Recipe> favorites = new ArrayList<>();
        List<Recipe> filtered = new ArrayList<>();
        for (Recipe recipe : all) {
            if (recipe.isFavorite()) {
                favorites.add(recipe);
            }
            if (matchesCategory(recipe) && matchesPrep(recipe)) {
                filtered.add(recipe);
            }
        }

        renderFavorites(favorites);
        adapter.submitList(filtered);

        int count = filtered.size();
        tvRecipeCount.setText(count + (count == 1 ? " recipe" : " recipes"));
        if (count == 0) {
            tvEmpty.setVisibility(View.VISIBLE);
            tvEmpty.setText(all.isEmpty()
                    ? "No recipes yet. Add one in Profile > My Recipes."
                    : "No recipes match these filters.");
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
    }

    private boolean matchesCategory(Recipe recipe) {
        return selectedCategory == 0
                || CATEGORY_NAMES[selectedCategory].equalsIgnoreCase(recipe.getCategory());
    }

    private boolean matchesPrep(Recipe recipe) {
        int minutes = recipe.getPrepTimeMinutes();
        if (selectedPrep == 1) {
            return minutes < 15;
        }
        if (selectedPrep == 2) {
            return minutes >= 15 && minutes <= 30;
        }
        if (selectedPrep == 3) {
            return minutes > 30;
        }
        return true;
    }

    private void renderFavorites(List<Recipe> favorites) {
        rowFavorites.removeAllViews();
        layoutFavorites.setVisibility(favorites.isEmpty() ? View.GONE : View.VISIBLE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Recipe recipe : favorites) {
            View card = inflater.inflate(R.layout.item_favorite_card, rowFavorites, false);
            ImageView ivThumb = card.findViewById(R.id.iv_fav_thumb);
            TextView tvTitle = card.findViewById(R.id.tv_fav_title);
            TextView tvMeta = card.findViewById(R.id.tv_fav_meta);

            tvTitle.setText(recipe.getTitle());
            tvMeta.setText(recipe.getCategory() + " \u00B7 " + recipe.getPrepTimeMinutes() + " min");
            bindThumb(ivThumb, recipe);
            card.setOnClickListener(v -> openRecipe(recipe));

            rowFavorites.addView(card);
        }
    }

    private void bindThumb(ImageView imageView, Recipe recipe) {
        if (!TextUtils.isEmpty(recipe.getImageUri())) {
            try {
                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                imageView.setPadding(0, 0, 0, 0);
                imageView.clearColorFilter();
                imageView.setImageURI(Uri.parse(recipe.getImageUri()));
                return;
            } catch (Exception ignored) {
            }
        }
        if (recipe.getImageResId() != 0) {
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setPadding(0, 0, 0, 0);
            imageView.clearColorFilter();
            imageView.setImageResource(recipe.getImageResId());
            return;
        }
        int padding = (int) (28 * getResources().getDisplayMetrics().density);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setPadding(padding, padding, padding, padding);
        imageView.setImageResource(R.drawable.ic_recipes);
        imageView.setColorFilter(ContextCompat.getColor(requireContext(), R.color.orange_dark));
    }

    private void styleChip(MaterialButton chip, boolean selected, int selectedBgRes, int selectedTextRes) {
        int background = ContextCompat.getColor(requireContext(),
                selected ? selectedBgRes : R.color.white_cards);
        int stroke = ContextCompat.getColor(requireContext(),
                selected ? selectedBgRes : R.color.card_outlines);
        int text = ContextCompat.getColor(requireContext(),
                selected ? selectedTextRes : R.color.text_light);

        chip.setBackgroundTintList(ColorStateList.valueOf(background));
        chip.setStrokeColor(ColorStateList.valueOf(stroke));
        chip.setTextColor(text);
    }

    private void openRecipe(Recipe recipe) {
        if (!isAdded()) {
            return;
        }
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, RecipeDetailFragment.newInstance(recipe.getId()))
                .addToBackStack(null)
                .commit();
    }
}