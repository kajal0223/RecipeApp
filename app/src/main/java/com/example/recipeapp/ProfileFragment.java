package com.example.recipeapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ProfileFragment extends Fragment {

    private RecipeRepository repository;
    private TextView tvStatRecipesCount;
    private TextView tvStatShoppingCount;
    private TextView tvStatFoldersCount;
    private TextView tvProfileSubtitle;
    private TextView tvProfileName;
    private TextView tvAvatarLarge;
    private TextView tvProfileBadge;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = RecipeRepository.getInstance();
        repository.init(requireContext());

        tvStatRecipesCount = view.findViewById(R.id.tv_stat_recipes_count);
        tvStatShoppingCount = view.findViewById(R.id.tv_stat_shopping_count);
        tvStatFoldersCount = view.findViewById(R.id.tv_stat_folders_count);
        tvProfileSubtitle = view.findViewById(R.id.tv_profile_subtitle);
        tvProfileName = view.findViewById(R.id.tv_profile_name);
        tvAvatarLarge = view.findViewById(R.id.tv_avatar_large);
        tvProfileBadge = view.findViewById(R.id.tv_profile_badge);

        setClick(view, R.id.row_my_recipes, v -> open(new MyRecipesFragment()));
        setClick(view, R.id.stat_recipes, v -> open(new MyRecipesFragment()));
        setClick(view, R.id.row_shopping_list, v -> open(new ShoppingListFragment()));
        setClick(view, R.id.stat_shopping, v -> open(new ShoppingListFragment()));
        setClick(view, R.id.row_prep_calculator, v -> open(PrepCalculatorFragment.newInstance(null)));
        setClick(view, R.id.row_settings, v -> open(new SettingsFragment()));
        setClick(view, R.id.stat_folders, v -> openSavedTab());

        refreshProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshProfile();
    }

    private void setClick(View root, int id, View.OnClickListener listener) {
        View target = root.findViewById(id);
        if (target != null) {
            target.setOnClickListener(listener);
        }
    }

    private void refreshProfile() {
        if (repository == null || !isAdded()) {
            return;
        }

        int recipeCount = repository.getAllRecipes().size();
        int folderCount = repository.getFolders().size();
        int shoppingCount = repository.getShoppingItemCount();

        tvStatRecipesCount.setText(String.valueOf(recipeCount));
        tvStatFoldersCount.setText(String.valueOf(folderCount));
        tvStatShoppingCount.setText(String.valueOf(shoppingCount));

        String initials = UserSettings.getInitials(requireContext());
        tvProfileName.setText(UserSettings.getName(requireContext()));
        tvAvatarLarge.setText(initials);
        tvProfileBadge.setText(initials);

        StringBuilder subtitle = new StringBuilder();
        String bio = UserSettings.getBio(requireContext());
        subtitle.append(bio.isEmpty() ? "Personal Kitchen" : bio);
        String diet = UserSettings.getDiet(requireContext());
        if (!diet.equalsIgnoreCase("None")) {
            subtitle.append(" \u00B7 ").append(diet);
        }
        subtitle.append(" \u00B7 ").append(recipeCount).append(recipeCount == 1 ? " Recipe" : " Recipes");
        tvProfileSubtitle.setText(subtitle.toString());
    }

    private void open(Fragment fragment) {
        if (!isAdded()) {
            return;
        }
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    private void openSavedTab() {
        BottomNavigationView nav = requireActivity().findViewById(R.id.bottom_navigation);
        if (nav != null) {
            nav.setSelectedItemId(R.id.nav_saved);
        }
    }
}