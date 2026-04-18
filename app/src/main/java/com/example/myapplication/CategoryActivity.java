package com.example.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

public class CategoryActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category);
        NavigationHelper.setupNavBack(this, this::finish);

        ImageView profileToDashboard = findViewById(R.id.categoryProfileButton);
        profileToDashboard.setOnClickListener(v ->
                startActivity(new Intent(CategoryActivity.this, DashboardActivity.class)));

        TextView category1 = findViewById(R.id.category1);
        category1.setOnClickListener(v -> {
            Intent intent = new Intent(CategoryActivity.this, LevelActivity.class);
            intent.putExtra("selectedCategory", "General Knowledge");
            startActivity(intent);
        });

        TextView category2 = findViewById(R.id.category2);
        category2.setOnClickListener(v -> {
            Intent intent = new Intent(CategoryActivity.this, LevelActivity.class);
            intent.putExtra("selectedCategory", "Technology");
            startActivity(intent);
        });

        TextView categoryHistory = findViewById(R.id.categoryHistory);
        categoryHistory.setOnClickListener(v -> {
            Intent intent = new Intent(CategoryActivity.this, LevelActivity.class);
            intent.putExtra("selectedCategory", "History");
            startActivity(intent);
        });

        TextView categoryGeography = findViewById(R.id.categoryGeography);
        categoryGeography.setOnClickListener(v -> {
            Intent intent = new Intent(CategoryActivity.this, LevelActivity.class);
            intent.putExtra("selectedCategory", "Geography");
            startActivity(intent);
        });

        TextView categoryFun = findViewById(R.id.categoryFun);
        categoryFun.setOnClickListener(v -> {
            Intent intent = new Intent(CategoryActivity.this, LevelActivity.class);
            intent.putExtra("selectedCategory", "Fun");
            startActivity(intent);
        });

        TextView categoryRandom = findViewById(R.id.categoryRandom);
        categoryRandom.setOnClickListener(v -> {
            Intent intent = new Intent(CategoryActivity.this, LevelActivity.class);
            intent.putExtra("selectedCategory", "Random");
            startActivity(intent);
        });

        TextView categoryMovie = findViewById(R.id.categoryMovie);
        categoryMovie.setOnClickListener(v -> {
            Intent intent = new Intent(CategoryActivity.this, LevelActivity.class);
            intent.putExtra("selectedCategory", "Movie");
            startActivity(intent);
        });

        TextView categoryMusic = findViewById(R.id.categoryMusic);
        categoryMusic.setOnClickListener(v -> {
            Intent intent = new Intent(CategoryActivity.this, LevelActivity.class);
            intent.putExtra("selectedCategory", "Music");
            startActivity(intent);
        });

    } 
}
