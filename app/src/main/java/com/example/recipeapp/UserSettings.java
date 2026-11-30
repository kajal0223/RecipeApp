package com.example.recipeapp;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

public class UserSettings {

    private static final String PREFS_NAME = "user_settings";
    private static final String KEY_NAME = "name";
    private static final String KEY_BIO = "bio";
    private static final String KEY_DIET = "diet";
    private static final String KEY_RESTRICTIONS = "restrictions";
    private static final String KEY_METRIC = "metric";

    public static final String[] DIETS = {
            "None", "Vegetarian", "Vegan", "Pescatarian", "Keto", "Gluten-Free", "Dairy-Free"
    };

    private static final String[] IMPERIAL_UNITS = {
            "pcs", "tsp", "tbsp", "cup", "oz", "lb", "fl oz", "pinch", "g", "kg", "ml", "l"
    };

    private static final String[] METRIC_UNITS = {
            "pcs", "g", "kg", "ml", "l", "tsp", "tbsp", "cup", "pinch", "oz", "lb", "fl oz"
    };

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String getName(Context context) {
        return prefs(context).getString(KEY_NAME, "Home Cook");
    }

    public static String getBio(Context context) {
        return prefs(context).getString(KEY_BIO, "");
    }

    public static String getDiet(Context context) {
        return prefs(context).getString(KEY_DIET, "None");
    }

    public static String getRestrictions(Context context) {
        return prefs(context).getString(KEY_RESTRICTIONS, "");
    }

    public static boolean isMetric(Context context) {
        return prefs(context).getBoolean(KEY_METRIC, false);
    }

    public static void save(Context context, String name, String bio, String diet,
                            String restrictions, boolean metric) {
        prefs(context).edit()
                .putString(KEY_NAME, name)
                .putString(KEY_BIO, bio)
                .putString(KEY_DIET, diet)
                .putString(KEY_RESTRICTIONS, restrictions)
                .putBoolean(KEY_METRIC, metric)
                .apply();
    }

    public static String[] getUnits(Context context) {
        return isMetric(context) ? METRIC_UNITS : IMPERIAL_UNITS;
    }

    public static String getInitials(Context context) {
        return initialsOf(getName(context));
    }

    public static String initialsOf(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            return "?";
        }
        String[] parts = trimmed.split("\\s+");
        String initials = parts[0].substring(0, 1);
        if (parts.length > 1) {
            initials += parts[parts.length - 1].substring(0, 1);
        }
        return initials.toUpperCase(Locale.US);
    }
}