package com.example.recipeapp;

import android.app.AlertDialog;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

public class ShoppingListFragment extends Fragment {

    private RecipeRepository repository;
    private LinearLayout layoutItems;
    private TextView tvCount;
    private TextView tvEmpty;
    private EditText etNewItem;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_shopping_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = RecipeRepository.getInstance();
        repository.init(requireContext());

        layoutItems = view.findViewById(R.id.layout_shopping_items);
        tvCount = view.findViewById(R.id.tv_shopping_count);
        tvEmpty = view.findViewById(R.id.tv_empty_shopping);
        etNewItem = view.findViewById(R.id.et_new_shopping_item);

        view.findViewById(R.id.btn_back_shopping).setOnClickListener(v ->
                getParentFragmentManager().popBackStack());
        view.findViewById(R.id.btn_add_shopping_item).setOnClickListener(v -> addItem());
        view.findViewById(R.id.tv_clear_shopping).setOnClickListener(v -> confirmClear());

        etNewItem.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addItem();
                return true;
            }
            return false;
        });

        refreshList();
    }

    private void addItem() {
        String text = etNewItem.getText().toString().trim();
        if (text.isEmpty()) {
            etNewItem.setError("Enter an item");
            return;
        }
        if (repository.addShoppingItem(text)) {
            etNewItem.setText("");
            refreshList();
        } else {
            Toast.makeText(requireContext(), "Already on your list", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmClear() {
        if (repository.getShoppingItemCount() == 0) {
            return;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Clear Shopping List")
                .setMessage("Remove all items?")
                .setPositiveButton("Clear", (dialog, which) -> {
                    repository.clearShoppingItems();
                    refreshList();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void refreshList() {
        if (!isAdded()) {
            return;
        }
        layoutItems.removeAllViews();

        List<String> items = repository.getShoppingItems();
        List<String> ordered = new ArrayList<>();
        int doneCount = 0;
        for (String item : items) {
            if (!repository.isShoppingItemChecked(item)) {
                ordered.add(item);
            }
        }
        for (String item : items) {
            if (repository.isShoppingItemChecked(item)) {
                ordered.add(item);
                doneCount++;
            }
        }

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (String item : ordered) {
            View row = inflater.inflate(R.layout.item_shopping_row, layoutItems, false);
            CheckBox cbItem = row.findViewById(R.id.cb_shopping_item);
            ImageButton btnDelete = row.findViewById(R.id.btn_delete_shopping_item);

            boolean checked = repository.isShoppingItemChecked(item);
            cbItem.setText(item);
            cbItem.setChecked(checked);
            applyCheckedStyle(cbItem, checked);

            cbItem.setOnCheckedChangeListener((buttonView, isChecked) -> {
                repository.setShoppingItemChecked(item, isChecked);
                layoutItems.post(this::refreshList);
            });

            btnDelete.setOnClickListener(v -> {
                repository.removeShoppingItem(item);
                refreshList();
            });

            layoutItems.addView(row);
        }

        int count = items.size();
        String countText = count + (count == 1 ? " Item" : " Items");
        if (doneCount > 0) {
            countText += " \u00B7 " + doneCount + " done";
        }
        tvCount.setText(countText);
        tvEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    private void applyCheckedStyle(CheckBox cbItem, boolean checked) {
        if (checked) {
            cbItem.setPaintFlags(cbItem.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            cbItem.setAlpha(0.5f);
        } else {
            cbItem.setPaintFlags(cbItem.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            cbItem.setAlpha(1f);
        }
    }
}