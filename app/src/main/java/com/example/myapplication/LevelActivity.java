package com.example.myapplication;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;

public class LevelActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_level);
        NavigationHelper.setupNavBack(this, this::finish);

        String selectedCategory = getIntent().getStringExtra("selectedCategory");
        if (selectedCategory == null) {
            selectedCategory = "General Knowledge";
        }

        TextView categoryTitle = findViewById(R.id.selectedCategoryTitle);
        categoryTitle.setText(selectedCategory);

        Spinner levelSpinner = findViewById(R.id.levelSpinner);
        Spinner typeSpinner = findViewById(R.id.typeSpinner);
        Spinner questionCountSpinner = findViewById(R.id.questionCountSpinner);
        Button startQuizButton = findViewById(R.id.startQuizButton);

        setupSpinner(levelSpinner, new String[]{"Easy", "Medium", "Hard"});
        setupSpinner(typeSpinner, new String[]{
                "Multiple Choice",
                "True or False",
                "Fill in the Blank",
                "This or That",
                "What's in the Picture"
        });
        setupSpinner(questionCountSpinner, new String[]{"5 Questions", "10 Questions"});

        String finalSelectedCategory = selectedCategory;
        startQuizButton.setOnClickListener(v -> {
            String selectedLevel = levelSpinner.getSelectedItem().toString();
            String selectedType = typeSpinner.getSelectedItem().toString();
            String selectedQuestionCountLabel = questionCountSpinner.getSelectedItem().toString();
            int selectedQuestionCount = selectedQuestionCountLabel.startsWith("5") ? 5 : 10;
            if (!"Multiple Choice".equalsIgnoreCase(selectedType)) {
                new AlertDialog.Builder(LevelActivity.this)
                        .setTitle("Coming soon")
                        .setMessage(selectedType + " mode is coming soon.")
                        .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                        .show();
                return;
            }
            openCountdown(finalSelectedCategory, selectedLevel, selectedType, selectedQuestionCount);
        });
    }

    private void setupSpinner(Spinner spinner, String[] values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.item_level_spinner_selected,
                values
        );
        adapter.setDropDownViewResource(R.layout.item_level_spinner_dropdown);
        spinner.setAdapter(adapter);
    }

    private void openCountdown(String selectedCategory, String selectedLevel, String selectedType, int selectedQuestionCount) {
        Intent intent = new Intent(LevelActivity.this, GameCountActivity.class);
        intent.putExtra("selectedCategory", selectedCategory);
        intent.putExtra("selectedLevel", selectedLevel);
        intent.putExtra("selectedType", selectedType);
        intent.putExtra("selectedQuestionCount", selectedQuestionCount);
        startActivity(intent);
    }
}
