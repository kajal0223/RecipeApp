package com.example.recipeapp;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class Recipe {
    public static final String DEFAULT_DIFFICULTY = "Easy";

    private final String id;
    private final String title;
    private final String category;
    private final int prepTimeMinutes;
    private int servings;
    private final int imageResId;
    private boolean favorite;
    private final List<String> ingredientNames;
    private final Map<String, String> ingredientAmounts;
    private final List<String> instructions;
    private final String notes;
    private String imageUri;
    private String difficulty;

    public Recipe(String id, String title, String category, int prepTimeMinutes,
                  int servings, int imageResId, boolean favorite,
                  List<String> ingredientNames, List<String> instructions, String notes) {
        this(id, title, category, prepTimeMinutes, servings, imageResId, "", DEFAULT_DIFFICULTY,
                favorite, ingredientNames, null, instructions, notes);
    }

    public Recipe(String id, String title, String category, int prepTimeMinutes,
                  int servings, int imageResId, String imageUri, boolean favorite,
                  List<String> ingredientNames, List<String> instructions, String notes) {
        this(id, title, category, prepTimeMinutes, servings, imageResId, imageUri, DEFAULT_DIFFICULTY,
                favorite, ingredientNames, null, instructions, notes);
    }

    public Recipe(String id, String title, String category, int prepTimeMinutes,
                  int servings, int imageResId, String imageUri, String difficulty,
                  boolean favorite, List<String> ingredientNames, List<String> instructions,
                  String notes) {
        this(id, title, category, prepTimeMinutes, servings, imageResId, imageUri, difficulty,
                favorite, ingredientNames, null, instructions, notes);
    }

    public Recipe(String id, String title, String category, int prepTimeMinutes,
                  int servings, int imageResId, String imageUri, String difficulty,
                  boolean favorite, List<String> ingredientNames,
                  Map<String, String> ingredientAmounts, List<String> instructions,
                  String notes) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.prepTimeMinutes = prepTimeMinutes;
        this.servings = Math.max(1, servings);
        this.imageResId = imageResId;
        this.imageUri = imageUri != null ? imageUri : "";
        this.difficulty = normalizeDifficulty(difficulty);
        this.favorite = favorite;
        this.ingredientNames = normalizeList(ingredientNames);
        this.ingredientAmounts = new LinkedHashMap<>();
        if (ingredientAmounts != null) {
            for (Map.Entry<String, String> entry : ingredientAmounts.entrySet()) {
                String key = normalizeIngredient(entry.getKey());
                String value = entry.getValue() != null ? entry.getValue().trim() : "";
                if (!key.isEmpty() && !value.isEmpty()) {
                    this.ingredientAmounts.put(key, value);
                }
            }
        }
        this.instructions = instructions != null ? instructions : new ArrayList<>();
        this.notes = notes != null ? notes : "";
    }

    private static String normalizeDifficulty(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return DEFAULT_DIFFICULTY;
        }
        return raw.trim();
    }

    public static String normalizeIngredient(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.US);
    }

    private static List<String> normalizeList(List<String> rawItems) {
        List<String> cleaned = new ArrayList<>();
        if (rawItems == null) {
            return cleaned;
        }
        for (String item : rawItems) {
            String normalized = normalizeIngredient(item);
            if (!normalized.isEmpty() && !cleaned.contains(normalized)) {
                cleaned.add(normalized);
            }
        }
        return cleaned;
    }

    public int countMatchingIngredients(Set<String> selectedIngredients) {
        if (selectedIngredients == null || selectedIngredients.isEmpty()) {
            return 0;
        }
        Set<String> normalizedSelected = new HashSet<>();
        for (String item : selectedIngredients) {
            String normalized = normalizeIngredient(item);
            if (!normalized.isEmpty()) {
                normalizedSelected.add(normalized);
            }
        }
        int matches = 0;
        for (String required : ingredientNames) {
            if (normalizedSelected.contains(required)) {
                matches++;
            }
        }
        return matches;
    }

    public String formatIngredientMatchText(Set<String> selectedIngredients) {
        int matched = countMatchingIngredients(selectedIngredients);
        int selectedCount = 0;
        if (selectedIngredients != null) {
            Set<String> normalizedSelected = new HashSet<>();
            for (String item : selectedIngredients) {
                String normalized = normalizeIngredient(item);
                if (!normalized.isEmpty()) {
                    normalizedSelected.add(normalized);
                }
            }
            selectedCount = normalizedSelected.size();
        }
        return "Uses " + matched + "/" + selectedCount + " selected ingredients";
    }

    public boolean matchesTitleQuery(String query) {
        if (query == null) {
            return true;
        }
        String trimmed = query.trim().toLowerCase(Locale.US);
        if (trimmed.isEmpty()) {
            return true;
        }
        return title != null && title.toLowerCase(Locale.US).contains(trimmed);
    }

    public String getAmountFor(String ingredientName) {
        String value = ingredientAmounts.get(normalizeIngredient(ingredientName));
        return value != null ? value : "";
    }

    public void setAmountFor(String ingredientName, String amount) {
        String key = normalizeIngredient(ingredientName);
        if (key.isEmpty()) {
            return;
        }
        String trimmed = amount != null ? amount.trim() : "";
        if (trimmed.isEmpty()) {
            ingredientAmounts.remove(key);
        } else {
            ingredientAmounts.put(key, trimmed);
        }
    }

    public String formatIngredientLine(String ingredientName) {
        String amount = getAmountFor(ingredientName);
        return amount.isEmpty() ? ingredientName : amount + " " + ingredientName;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public int getPrepTimeMinutes() { return prepTimeMinutes; }
    public int getServings() { return servings; }
    public void setServings(int servings) { this.servings = Math.max(1, servings); }
    public int getImageResId() { return imageResId; }
    public String getImageUri() { return imageUri != null ? imageUri : ""; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri != null ? imageUri : ""; }
    public String getDifficulty() { return difficulty != null ? difficulty : DEFAULT_DIFFICULTY; }
    public void setDifficulty(String difficulty) { this.difficulty = normalizeDifficulty(difficulty); }
    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }
    public List<String> getIngredientNames() { return ingredientNames; }
    public Map<String, String> getIngredientAmounts() { return ingredientAmounts; }
    public List<String> getInstructions() { return instructions; }
    public String getNotes() { return notes; }
}