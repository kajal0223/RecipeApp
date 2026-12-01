package com.example.recipeapp;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

//Displays full recipe details (photo, quick info, ingredients, instructions, notes) and edit action
public class RecipeDetailFragment extends Fragment {

    private static final String ARG_RECIPE_ID = "arg_recipe_id";

    private RecipeRepository repository;
    private String recipeId;

    private ImageView ivPhoto;
    private ImageButton btnFavorite;
    private TextView tvTitle;
    private TextView tvCategory;
    private TextView tvEffort;
    private TextView tvPrepTime;
    private TextView tvServings;
    private TextView tvIngredients;
    private TextView tvInstructions;
    private LinearLayout layoutNotesSection;
    private TextView tvNotes;
    private TextView tvPantryStatus;
    private MaterialButton btnAddMissing;

    //Image picker launcher that delivers copied internal storage URI back to AddRecipeDialog
    private final ActivityResultLauncher<String> pickRecipeImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    String savedUri = copyImageToInternalStorage(uri);
                    AddRecipeDialog.deliverPickedImage(
                            savedUri != null ? savedUri : uri.toString()
                    );
                }
            });

    //Launch RecipeDetailFragment for a specific recipe ID
    public static RecipeDetailFragment newInstance(String recipeId) {
        RecipeDetailFragment fragment = new RecipeDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_RECIPE_ID, recipeId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_recipe_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = RecipeRepository.getInstance();
        repository.init(requireContext());

        if (getArguments() != null) {
            recipeId = getArguments().getString(ARG_RECIPE_ID);
        }

        //Bind header and content views
        ImageButton btnBack = view.findViewById(R.id.btn_detail_back);
        btnFavorite = view.findViewById(R.id.btn_detail_favorite);
        tvTitle = view.findViewById(R.id.tv_detail_title);
        ivPhoto = view.findViewById(R.id.iv_detail_photo);
        tvCategory = view.findViewById(R.id.tv_detail_category);
        tvEffort = view.findViewById(R.id.tv_detail_effort);
        tvPrepTime = view.findViewById(R.id.tv_detail_prep_time);
        tvServings = view.findViewById(R.id.tv_detail_servings);
        tvIngredients = view.findViewById(R.id.tv_detail_ingredients);
        tvInstructions = view.findViewById(R.id.tv_detail_instructions);
        layoutNotesSection = view.findViewById(R.id.layout_detail_notes_section);
        tvNotes = view.findViewById(R.id.tv_detail_notes);
        MaterialButton btnPrepCalculator = view.findViewById(R.id.btn_detail_prep_calculator);
        MaterialButton btnEditRecipe = view.findViewById(R.id.btn_detail_edit_recipe);
        tvPantryStatus = view.findViewById(R.id.tv_detail_pantry_status);
        btnAddMissing = view.findViewById(R.id.btn_detail_add_missing);
        btnAddMissing.setOnClickListener(v -> addMissingToShoppingList());

        btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        btnFavorite.setOnClickListener(v -> {
            Recipe current = findRecipeById(recipeId);
            if (current != null) {
                repository.toggleFavorite(current);
                bindRecipe();
            }
        });

        //Prep Calculator feature
        btnPrepCalculator.setOnClickListener(v ->
                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, PrepCalculatorFragment.newInstance(recipeId))
                        .addToBackStack(null)
                        .commit()
        );

        //Open AddRecipeDialog in edit mode and refresh detail screen on save
        btnEditRecipe.setOnClickListener(v -> {
            Recipe current = findRecipeById(recipeId);
            if (current == null) {
                return;
            }
            AddRecipeDialog.show(
                    requireContext(),
                    repository,
                    current,
                    callback -> pickRecipeImageLauncher.launch("image/*"),
                    savedRecipe -> bindRecipe()
            );
        });

        bindRecipe();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (repository != null && recipeId != null) {
            bindRecipe();
        }
    }

    //Finds recipe by ID from RecipeRepository
    @Nullable
    private Recipe findRecipeById(@Nullable String id) {
        if (id == null) {
            return null;
        }
        List<Recipe> recipes = repository.getAllRecipes();
        for (Recipe recipe : recipes) {
            if (id.equals(recipe.getId())) {
                return recipe;
            }
        }
        return null;
    }

    //Populates all UI sections from latest Recipe state in RecipeRepository
    private void bindRecipe() {
        Recipe recipe = findRecipeById(recipeId);
        if (recipe == null) {
            getParentFragmentManager().popBackStack();
            return;
        }

        tvTitle.setText(recipe.getTitle());
        tvCategory.setText(recipe.getCategory());
        CategoryBadgeHelper.apply(tvCategory, recipe.getCategory());
        tvEffort.setText(recipe.getDifficulty());

        int prepMinutes = recipe.getPrepTimeMinutes();
        tvPrepTime.setText(prepMinutes + " min");
        TextViewCompat.setCompoundDrawableTintList(
                tvPrepTime,
                tvPrepTime.getTextColors()
        );

        int servings = recipe.getServings();
        tvServings.setText(servings == 1 ? "1 serving" : servings + " servings");
        TextViewCompat.setCompoundDrawableTintList(
                tvServings,
                tvServings.getTextColors()
        );

        btnFavorite.setImageResource(
                recipe.isFavorite() ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline
        );

        //Load persisted image URI with drawable fallback
        if (!TextUtils.isEmpty(recipe.getImageUri())) {
            try {
                ivPhoto.setImageURI(Uri.parse(recipe.getImageUri()));
            } catch (Exception e) {
                ivPhoto.setImageResource(
                        recipe.getImageResId() != 0 ? recipe.getImageResId() : R.drawable.ic_recipes
                );
            }
        } else {
            ivPhoto.setImageResource(
                    recipe.getImageResId() != 0 ? recipe.getImageResId() : R.drawable.ic_recipes
            );
        }

        //Format bulleted ingredients list
        List<String> ingredients = recipe.getIngredientNames();
        if (ingredients == null || ingredients.isEmpty()) {
            tvIngredients.setText("No ingredients listed.");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < ingredients.size(); i++) {
                if (i > 0) sb.append("\n");
                sb.append("- ").append(recipe.formatIngredientLine(ingredients.get(i)));
            }
            tvIngredients.setText(sb.toString());
        }
        bindPantryStatus(recipe);
        //Format numbered instructions list
        List<String> instructions = recipe.getInstructions();
        if (instructions == null || instructions.isEmpty()) {
            tvInstructions.setText("No instructions listed.");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < instructions.size(); i++) {
                if (i > 0) sb.append("\n");
                String step = instructions.get(i).trim();
                if (step.matches("^\\d+[.)]\\s*.*")) {
                    sb.append(step);
                } else {
                    sb.append(i + 1).append(") ").append(step);
                }
            }
            tvInstructions.setText(sb.toString());
        }

        //Show notes card only when notes exist
        if (TextUtils.isEmpty(recipe.getNotes())) {
            layoutNotesSection.setVisibility(View.GONE);
        } else {
            layoutNotesSection.setVisibility(View.VISIBLE);
            tvNotes.setText(recipe.getNotes().trim());
        }
    }

    //Copies newly picked gallery image into internal app storage so its URI persists
    private String copyImageToInternalStorage(Uri sourceUri) {
        try {
            File imagesDir = new File(requireContext().getFilesDir(), "recipe_images");
            if (!imagesDir.exists() && !imagesDir.mkdirs()) {
                return null;
            }
            File destFile = new File(imagesDir, "recipe_" + System.currentTimeMillis() + ".jpg");
            try (InputStream in = requireContext().getContentResolver().openInputStream(sourceUri);
                 FileOutputStream out = new FileOutputStream(destFile)) {
                if (in == null) {
                    return null;
                }
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }
            return Uri.fromFile(destFile).toString();
        } catch (Exception e) {
            return null;
        }
    }
    private void bindPantryStatus(Recipe recipe) {
        int total = recipe.getIngredientNames().size();
        int missing = repository.getMissingIngredients(recipe).size();
        int have = total - missing;

        if (missing == 0) {
            tvPantryStatus.setText("You have all " + total + " ingredients in your pantry.");
            btnAddMissing.setVisibility(View.GONE);
        } else {
            tvPantryStatus.setText("You have " + have + " of " + total + " ingredients in your pantry.");
            btnAddMissing.setText("Add " + missing + " Missing to Shopping List");
            btnAddMissing.setVisibility(View.VISIBLE);
        }
    }

    private void addMissingToShoppingList() {
        Recipe recipe = findRecipeById(recipeId);
        if (recipe == null) {
            return;
        }
        int added = 0;
        for (String name : repository.getMissingIngredients(recipe)) {
            if (repository.addShoppingItem(recipe.formatIngredientLine(name))) {
                added++;
            }
        }
        String message = added == 0
                ? "Already on your Shopping List"
                : "Added " + added + (added == 1 ? " item" : " items") + " to Shopping List";
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }
}