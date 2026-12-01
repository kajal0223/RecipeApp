package com.example.recipeapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

public class PrepCalculatorFragment extends Fragment {

    private static final String ARG_RECIPE_ID = "arg_recipe_id";

    private RecipeRepository repository;
    private final List<Recipe> recipes = new ArrayList<>();
    private Recipe selectedRecipe;
    private int targetServings = 1;

    private TextView tvServings;
    private TextView tvOriginal;
    private LinearLayout layoutIngredients;

    public static PrepCalculatorFragment newInstance(@Nullable String recipeId) {
        PrepCalculatorFragment fragment = new PrepCalculatorFragment();
        Bundle args = new Bundle();
        args.putString(ARG_RECIPE_ID, recipeId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_prep_calculator, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = RecipeRepository.getInstance();
        repository.init(requireContext());
        recipes.clear();
        recipes.addAll(repository.getAllRecipes());

        Spinner spRecipe = view.findViewById(R.id.sp_calc_recipe);
        tvServings = view.findViewById(R.id.tv_calc_servings);
        tvOriginal = view.findViewById(R.id.tv_calc_original);
        layoutIngredients = view.findViewById(R.id.layout_calc_ingredients);
        TextView tvEmpty = view.findViewById(R.id.tv_calc_empty);
        View layoutContent = view.findViewById(R.id.layout_calc_content);

        view.findViewById(R.id.btn_back_calc).setOnClickListener(v ->
                getParentFragmentManager().popBackStack());

        if (recipes.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            layoutContent.setVisibility(View.GONE);
            return;
        }

        List<String> titles = new ArrayList<>();
        for (Recipe recipe : recipes) {
            titles.add(recipe.getTitle());
        }
        spRecipe.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, titles));

        String startId = getArguments() != null ? getArguments().getString(ARG_RECIPE_ID) : null;
        int startIndex = 0;
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).getId().equals(startId)) {
                startIndex = i;
                break;
            }
        }
        spRecipe.setSelection(startIndex);
        selectRecipe(recipes.get(startIndex));

        spRecipe.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View itemView, int position, long id) {
                if (recipes.get(position) != selectedRecipe) {
                    selectRecipe(recipes.get(position));
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        view.findViewById(R.id.btn_calc_minus).setOnClickListener(v -> {
            if (targetServings > 1) {
                targetServings--;
                renderIngredients();
            }
        });

        view.findViewById(R.id.btn_calc_plus).setOnClickListener(v -> {
            targetServings++;
            renderIngredients();
        });

        View btnApply = view.findViewById(R.id.btn_calc_apply_recipe);
        if (btnApply != null) {
            btnApply.setOnClickListener(v -> applyToRecipe());
        }

        view.findViewById(R.id.btn_calc_add_shopping).setOnClickListener(v -> addAllToShoppingList());
    }

    private void selectRecipe(Recipe recipe) {
        selectedRecipe = recipe;
        int original = Math.max(1, recipe.getServings());
        targetServings = original;
        updateOriginalLabel(original);
        renderIngredients();
    }

    private void updateOriginalLabel(int original) {
        tvOriginal.setText("Original recipe makes " + original + (original == 1 ? " serving" : " servings"));
    }

    private void renderIngredients() {
        tvServings.setText(String.valueOf(targetServings));
        layoutIngredients.removeAllViews();
        int padding = (int) (6 * getResources().getDisplayMetrics().density);

        for (String line : buildScaledLines()) {
            TextView tv = new TextView(requireContext());
            tv.setText("\u2022  " + line);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_dark));
            tv.setTextSize(15);
            tv.setPadding(0, padding, 0, padding);
            layoutIngredients.addView(tv);
        }
    }

    private List<String> buildScaledLines() {
        List<String> lines = new ArrayList<>();
        if (selectedRecipe == null) {
            return lines;
        }
        double factor = (double) targetServings / Math.max(1, selectedRecipe.getServings());
        for (String name : selectedRecipe.getIngredientNames()) {
            String scaledAmount = scaleAmountValue(selectedRecipe.getAmountFor(name), factor);
            if (scaledAmount.isEmpty()) {
                lines.add(name);
            } else {
                lines.add(scaledAmount + " " + name);
            }
        }
        return lines;
    }

    private void applyToRecipe() {
        if (selectedRecipe == null) {
            return;
        }
        double factor = (double) targetServings / Math.max(1, selectedRecipe.getServings());

        for (String name : selectedRecipe.getIngredientNames()) {
            String scaledAmount = scaleAmountValue(selectedRecipe.getAmountFor(name), factor);
            selectedRecipe.setAmountFor(name, scaledAmount);
        }
        selectedRecipe.setServings(targetServings);

        repository.updateRecipe(selectedRecipe);

        int updatedServings = Math.max(1, selectedRecipe.getServings());
        targetServings = updatedServings;
        updateOriginalLabel(updatedServings);
        renderIngredients();

        Toast.makeText(
                requireContext(),
                "Updated recipe for " + updatedServings + (updatedServings == 1 ? " serving" : " servings"),
                Toast.LENGTH_SHORT
        ).show();
    }

    private void addAllToShoppingList() {
        int added = 0;
        for (String line : buildScaledLines()) {
            if (repository.addShoppingItem(line)) {
                added++;
            }
        }
        String message = added == 0
                ? "Already on your Shopping List"
                : "Added " + added + (added == 1 ? " item" : " items") + " to Shopping List";
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    private static String scaleAmountValue(String amount, double factor) {
        if (amount == null || amount.trim().isEmpty()) {
            return "";
        }
        String[] parts = amount.trim().split("\\s+", 2);
        try {
            double qty = Double.parseDouble(parts[0]) * factor;
            String unit = parts.length > 1 ? " " + parts[1] : "";
            return formatNumber(qty) + unit;
        } catch (NumberFormatException e) {
            return amount.trim();
        }
    }

    private static String formatNumber(double value) {
        double rounded = Math.round(value * 100.0) / 100.0;
        if (rounded == Math.floor(rounded)) {
            return String.valueOf((long) rounded);
        }
        return String.valueOf(rounded);
    }
}