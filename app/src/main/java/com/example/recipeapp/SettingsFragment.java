package com.example.recipeapp;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.materialswitch.MaterialSwitch;

public class SettingsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        EditText etName = view.findViewById(R.id.et_settings_name);
        EditText etBio = view.findViewById(R.id.et_settings_bio);
        EditText etRestrictions = view.findViewById(R.id.et_settings_restrictions);
        Spinner spDiet = view.findViewById(R.id.sp_settings_diet);
        MaterialSwitch swMetric = view.findViewById(R.id.sw_settings_metric);
        TextView tvAvatar = view.findViewById(R.id.tv_settings_avatar);

        view.findViewById(R.id.btn_back_settings).setOnClickListener(v ->
                getParentFragmentManager().popBackStack());

        spDiet.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, UserSettings.DIETS));

        etName.setText(UserSettings.getName(requireContext()));
        etBio.setText(UserSettings.getBio(requireContext()));
        etRestrictions.setText(UserSettings.getRestrictions(requireContext()));
        swMetric.setChecked(UserSettings.isMetric(requireContext()));
        tvAvatar.setText(UserSettings.getInitials(requireContext()));

        String currentDiet = UserSettings.getDiet(requireContext());
        for (int i = 0; i < UserSettings.DIETS.length; i++) {
            if (UserSettings.DIETS[i].equalsIgnoreCase(currentDiet)) {
                spDiet.setSelection(i);
                break;
            }
        }

        etName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                tvAvatar.setText(UserSettings.initialsOf(s.toString()));
            }
        });

        view.findViewById(R.id.btn_settings_save).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                etName.setError("Name is required");
                return;
            }
            UserSettings.save(
                    requireContext(),
                    name,
                    etBio.getText().toString().trim(),
                    spDiet.getSelectedItem().toString(),
                    etRestrictions.getText().toString().trim(),
                    swMetric.isChecked()
            );
            Toast.makeText(requireContext(), "Settings saved", Toast.LENGTH_SHORT).show();
            getParentFragmentManager().popBackStack();
        });
    }
}