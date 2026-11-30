package com.example.recipeapp;

import android.app.AlertDialog;
import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AddRecipeDialog {

    public interface OnRecipeSavedListener {
        void onRecipeSaved(Recipe recipe);
    }

    public interface ImagePickerHost {
        void onPickImageRequested(OnImagePickedCallback callback);
    }

    public interface OnImagePickedCallback {
        void onImagePicked(String imageUriString);
    }

    private static final String[] CATEGORIES = {"Breakfast", "Lunch", "Dinner", "Dessert"};
    private static final String[] DIFFICULTIES = {"Easy", "Medium", "Hard"};

    private static OnImagePickedCallback activeImageCallback;

    public static void deliverPickedImage(String imageUriString) {
        if (activeImageCallback != null) {
            activeImageCallback.onImagePicked(imageUriString);
        }
    }

    public static void show(Context context, RecipeRepository repository, OnRecipeSavedListener listener) {
        show(context, repository, null, null, listener);
    }

    public static void show(Context context, RecipeRepository repository,
                            @Nullable Recipe existingRecipe, OnRecipeSavedListener listener) {
        show(context, repository, existingRecipe, null, listener);
    }

    public static void show(Context context, RecipeRepository repository,
                            @Nullable Recipe existingRecipe,
                            @Nullable ImagePickerHost imagePickerHost,
                            OnRecipeSavedListener listener) {
        if (context == null || repository == null) {
            return;
        }

        boolean isEditing = existingRecipe != null;
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_add_recipe, null, false);

        ImageView ivPreview = dialogView.findViewById(R.id.iv_recipe_preview);
        Button btnPickImage = dialogView.findViewById(R.id.btn_pick_recipe_image);
        EditText etTitle = dialogView.findViewById(R.id.et_recipe_title);
        Spinner spCategory = dialogView.findViewById(R.id.sp_recipe_category);
        Spinner spDifficulty = dialogView.findViewById(R.id.sp_recipe_difficulty);
        EditText etPrepTime = dialogView.findViewById(R.id.et_recipe_prep_time);
        EditText etServings = dialogView.findViewById(R.id.et_recipe_servings);
        LinearLayout layoutIngredientRows = dialogView.findViewById(R.id.layout_ingredient_rows);
        Button btnAddIngredientRow = dialogView.findViewById(R.id.btn_add_ingredient_row);
        EditText etInstructions = dialogView.findViewById(R.id.et_recipe_instructions);
        EditText etNotes = dialogView.findViewById(R.id.et_recipe_notes);
        String[] units = UserSettings.getUnits(context);

        spCategory.setAdapter(new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_dropdown_item, CATEGORIES));
        spDifficulty.setAdapter(new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_dropdown_item, DIFFICULTIES));

        final String[] selectedImageUri = {""};
        if (isEditing && existingRecipe.getImageUri() != null && !existingRecipe.getImageUri().isEmpty()) {
            selectedImageUri[0] = existingRecipe.getImageUri();
            bindImagePreview(ivPreview, selectedImageUri[0], existingRecipe.getImageResId());
        } else if (isEditing && existingRecipe.getImageResId() != 0) {
            ivPreview.setImageResource(existingRecipe.getImageResId());
        } else {
            ivPreview.setImageResource(R.drawable.ic_recipes);
        }

        if (btnPickImage != null) {
            if (imagePickerHost != null) {
                btnPickImage.setOnClickListener(v -> {
                    activeImageCallback = pickedUri -> {
                        if (pickedUri != null && !pickedUri.isEmpty()) {
                            selectedImageUri[0] = pickedUri;
                            bindImagePreview(ivPreview, pickedUri,
                                    isEditing ? existingRecipe.getImageResId() : 0);
                        }
                    };
                    imagePickerHost.onPickImageRequested(activeImageCallback);
                });
            } else {
                btnPickImage.setVisibility(View.GONE);
            }
        }

        if (isEditing) {
            etTitle.setText(existingRecipe.getTitle());
            etPrepTime.setText(String.valueOf(existingRecipe.getPrepTimeMinutes()));
            etServings.setText(String.valueOf(existingRecipe.getServings()));
            etInstructions.setText(joinLines(existingRecipe.getInstructions()));
            etNotes.setText(existingRecipe.getNotes());

            for (String name : existingRecipe.getIngredientNames()) {
                addIngredientRow(context, layoutIngredientRows, units, name,
                        existingRecipe.getAmountFor(name));
            }

            for (int i = 0; i < CATEGORIES.length; i++) {
                if (CATEGORIES[i].equalsIgnoreCase(existingRecipe.getCategory())) {
                    spCategory.setSelection(i);
                    break;
                }
            }

            for (int i = 0; i < DIFFICULTIES.length; i++) {
                if (DIFFICULTIES[i].equalsIgnoreCase(existingRecipe.getDifficulty())) {
                    spDifficulty.setSelection(i);
                    break;
                }
            }
        }

        if (layoutIngredientRows.getChildCount() == 0) {
            addIngredientRow(context, layoutIngredientRows, units, "", "");
        }

        btnAddIngredientRow.setOnClickListener(v ->
                addIngredientRow(context, layoutIngredientRows, units, "", ""));

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(isEditing ? "Edit Recipe" : "Add Recipe")
                .setView(dialogView)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnDismissListener(d -> activeImageCallback = null);

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String category = spCategory.getSelectedItem() != null
                    ? spCategory.getSelectedItem().toString()
                    : "Dinner";
            String difficulty = spDifficulty.getSelectedItem() != null
                    ? spDifficulty.getSelectedItem().toString()
                    : Recipe.DEFAULT_DIFFICULTY;
            String prepRaw = etPrepTime.getText().toString().trim();
            String servingsRaw = etServings.getText().toString().trim();
            String instructionsRaw = etInstructions.getText().toString().trim();
            String notes = etNotes.getText().toString().trim();

            if (title.isEmpty()) {
                etTitle.setError("Title is required");
                return;
            }

            int prepTimeMinutes;
            int servings;
            try {
                prepTimeMinutes = Integer.parseInt(prepRaw);
                if (prepTimeMinutes <= 0) {
                    etPrepTime.setError("Enter minutes > 0");
                    return;
                }
            } catch (NumberFormatException e) {
                etPrepTime.setError("Enter a valid number");
                return;
            }

            try {
                servings = Integer.parseInt(servingsRaw);
                if (servings <= 0) {
                    etServings.setError("Enter servings > 0");
                    return;
                }
            } catch (NumberFormatException e) {
                etServings.setError("Enter a valid number");
                return;
            }

            List<String> ingredientNames = new ArrayList<>();
            Map<String, String> ingredientAmounts = new LinkedHashMap<>();
            for (int i = 0; i < layoutIngredientRows.getChildCount(); i++) {
                View row = layoutIngredientRows.getChildAt(i);
                EditText etQty = row.findViewById(R.id.et_ingredient_qty);
                Spinner spUnit = row.findViewById(R.id.sp_ingredient_unit);
                EditText etName = row.findViewById(R.id.et_ingredient_name);

                String name = Recipe.normalizeIngredient(etName.getText().toString());
                if (name.isEmpty() || ingredientNames.contains(name)) {
                    continue;
                }
                ingredientNames.add(name);

                String qty = etQty.getText().toString().trim();
                if (!qty.isEmpty()) {
                    String unit = spUnit.getSelectedItem() != null
                            ? spUnit.getSelectedItem().toString()
                            : "";
                    ingredientAmounts.put(name, (qty + " " + unit).trim());
                }
            }

            if (ingredientNames.isEmpty()) {
                Toast.makeText(context, "Add at least one ingredient", Toast.LENGTH_SHORT).show();
                return;
            }

            List<String> instructions = parseLines(instructionsRaw);
            if (instructions.isEmpty()) {
                etInstructions.setError("Enter at least one instruction step");
                return;
            }

            String recipeId = isEditing ? existingRecipe.getId() : UUID.randomUUID().toString();
            int imageResId = isEditing ? existingRecipe.getImageResId() : 0;
            boolean favorite = isEditing && existingRecipe.isFavorite();

            Recipe savedRecipe = new Recipe(
                    recipeId,
                    title,
                    category,
                    prepTimeMinutes,
                    servings,
                    imageResId,
                    selectedImageUri[0],
                    difficulty,
                    favorite,
                    ingredientNames,
                    ingredientAmounts,
                    instructions,
                    notes
            );

            boolean success = isEditing
                    ? repository.updateRecipe(savedRecipe)
                    : repository.addRecipe(savedRecipe);

            if (success) {
                String message = isEditing
                        ? "Updated \"" + savedRecipe.getTitle() + "\""
                        : "Added \"" + savedRecipe.getTitle() + "\"";
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
                if (listener != null) {
                    listener.onRecipeSaved(savedRecipe);
                }
                dialog.dismiss();
            } else {
                String errorMsg = isEditing ? "Could not update recipe" : "Could not add recipe";
                Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show();
            }
        }));

        dialog.show();
    }

    private static void addIngredientRow(Context context, LinearLayout container, String[] units,
                                         String name, String amount) {
        View row = LayoutInflater.from(context).inflate(R.layout.item_ingredient_row, container, false);
        EditText etQty = row.findViewById(R.id.et_ingredient_qty);
        Spinner spUnit = row.findViewById(R.id.sp_ingredient_unit);
        EditText etName = row.findViewById(R.id.et_ingredient_name);
        ImageButton btnRemove = row.findViewById(R.id.btn_remove_ingredient);

        spUnit.setAdapter(new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_dropdown_item, units));
        etName.setText(name);

        if (amount != null && !amount.trim().isEmpty()) {
            String[] parts = amount.trim().split("\\s+", 2);
            etQty.setText(parts[0]);
            if (parts.length > 1) {
                for (int i = 0; i < units.length; i++) {
                    if (units[i].equalsIgnoreCase(parts[1])) {
                        spUnit.setSelection(i);
                        break;
                    }
                }
            }
        }

        btnRemove.setOnClickListener(v -> {
            if (container.getChildCount() > 1) {
                container.removeView(row);
            } else {
                etQty.setText("");
                etName.setText("");
            }
        });

        container.addView(row);
    }

    private static void bindImagePreview(ImageView imageView, String uriString, int fallbackResId) {
        if (imageView == null) {
            return;
        }
        if (uriString != null && !uriString.isEmpty()) {
            try {
                imageView.setImageURI(Uri.parse(uriString));
                return;
            } catch (Exception ignored) {
            }
        }
        imageView.setImageResource(fallbackResId != 0 ? fallbackResId : R.drawable.ic_recipes);
    }

    private static String joinLines(List<String> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    private static List<String> parseLines(String raw) {
        List<String> lines = new ArrayList<>();
        String[] parts = raw.split("\\n");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                lines.add(trimmed);
            }
        }
        return lines;
    }
}