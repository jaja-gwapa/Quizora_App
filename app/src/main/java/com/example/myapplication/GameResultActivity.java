package com.example.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ProgressBar;
import android.view.View;
import android.widget.TextView;
import android.graphics.Color;

public class GameResultActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_result);
        NavigationHelper.setupNavBack(this, this::onBackPressed);

        int score = getIntent().getIntExtra("score", 0);
        int correctAnswers = getIntent().getIntExtra("correctAnswers", 0);
        int totalQuestions = getIntent().getIntExtra("totalQuestions", 10);
        boolean isPersonalBest = getIntent().getBooleanExtra("isPersonalBest", false);
        String summary = getIntent().getStringExtra("summary");
        String selectedCategory = getIntent().getStringExtra("selectedCategory");
        String selectedLevel = getIntent().getStringExtra("selectedLevel");

        if (summary == null) {
            summary = "No answer details available.";
        }
        if (selectedCategory == null) {
            selectedCategory = "General Knowledge";
        }
        if (selectedLevel == null) {
            selectedLevel = "Easy";
        }

        TextView scoreText = findViewById(R.id.resultScore);
        TextView personalBestText = findViewById(R.id.resultPersonalBest);
        TextView correctCountText = findViewById(R.id.resultCorrectCount);
        TextView totalCountText = findViewById(R.id.resultTotalCount);
        TextView reviewText = findViewById(R.id.resultReviewText);
        View reviewContainer = findViewById(R.id.resultReviewContainer);
        TextView reviewAction = findViewById(R.id.resultReviewAction);
        TextView replayAction = findViewById(R.id.resultReplayAction);
        TextView exitAction = findViewById(R.id.resultExitAction);
        ProgressBar progressBar = findViewById(R.id.resultProgressBar);
        TextView ratioText = findViewById(R.id.resultRatioText);
        TextView star1 = findViewById(R.id.resultStar1);
        TextView star2 = findViewById(R.id.resultStar2);
        TextView star3 = findViewById(R.id.resultStar3);
        TextView star4 = findViewById(R.id.resultStar4);

        scoreText.setText(String.valueOf(score));
        personalBestText.setText(isPersonalBest ? "That's a Personal Best" : "Keep going for a new best");
        correctCountText.setText(String.valueOf(correctAnswers));
        totalCountText.setText(String.valueOf(totalQuestions));
        int progressPercent = totalQuestions > 0 ? (correctAnswers * 100) / totalQuestions : 0;
        progressBar.setProgress(progressPercent);
        ratioText.setText(correctAnswers + " / " + totalQuestions + " Correct");
        int starCount = Math.max(1, Math.min(4, Math.round((correctAnswers * 4f) / Math.max(totalQuestions, 1))));
        updateStar(star1, starCount >= 1);
        updateStar(star2, starCount >= 2);
        updateStar(star3, starCount >= 3);
        updateStar(star4, starCount >= 4);
        reviewText.setText(summary);

        reviewContainer.setVisibility(View.GONE);

        String finalSelectedCategory = selectedCategory;
        String finalSelectedLevel = selectedLevel;
        replayAction.setOnClickListener(v -> {
            Intent intent = new Intent(GameResultActivity.this, GameActivity.class);
            intent.putExtra("selectedCategory", finalSelectedCategory);
            intent.putExtra("selectedLevel", finalSelectedLevel);
            startActivity(intent);
            finish();
        });

        reviewAction.setOnClickListener(v -> {
            boolean showing = reviewContainer.getVisibility() == View.VISIBLE;
            reviewContainer.setVisibility(showing ? View.GONE : View.VISIBLE);
            reviewAction.setText(showing ? "REVIEW ANSWERS \u203a" : "HIDE ANSWERS \u203a");
        });

        exitAction.setOnClickListener(v -> {
            Intent intent = new Intent(GameResultActivity.this, CategoryActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }

    private void updateStar(TextView starView, boolean earned) {
        starView.setTextColor(Color.parseColor(earned ? "#FCD34D" : "#D1D5DB"));
    }
}
