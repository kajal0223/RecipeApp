package com.example.recipeapp;

import android.content.Context;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.Locale;

//Applies category-specific pill drawable and matching text color to category badges
public final class CategoryBadgeHelper {

    private CategoryBadgeHelper() {
    }

    public static void apply(TextView badgeView, String category) {
        if (badgeView == null) {
            return;
        }
        Context context = badgeView.getContext();
        String normalized = category != null ? category.trim().toLowerCase(Locale.US) : "";

        int bgDrawableRes;
        int textColorRes;

        switch (normalized) {
            case "breakfast":
                bgDrawableRes = R.drawable.bg_badge_yellow;
                textColorRes = R.color.yellow_dark_font;
                break;
            case "lunch":
                bgDrawableRes = R.drawable.bg_badge_green;
                textColorRes = R.color.green_dark_font;
                break;
            case "dessert":
                bgDrawableRes = R.drawable.bg_badge_purple;
                textColorRes = R.color.purple_dark_font;
                break;
            case "dinner":
            default:
                bgDrawableRes = R.drawable.bg_badge_orange;
                textColorRes = R.color.orange_dark;
                break;
        }

        badgeView.setBackgroundResource(bgDrawableRes);
        badgeView.setTextColor(ContextCompat.getColor(context, textColorRes));
    }
}
