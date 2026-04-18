package com.example.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.graphics.Color;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.widget.PopupMenu;
import android.widget.TextView;

public class DashboardActivity extends Activity {

    private static final String SESSION_PREFS = "user_session";
    private static final String SCORE_PREFS = "quiz_scores";
    private static final String[] CATEGORY_KEYS = {
            "general_knowledge", "technology", "history", "geography", "movie", "music", "random", "fun"
    };
    private static final String[] CATEGORY_LABELS = {
            "General Knowledge", "Technology", "History", "Geography", "Movie", "Music", "Random", "Fun"
    };
    private static final String[] LEVEL_KEYS = {"easy", "medium", "hard"};
    private static final int SCORE_CARD_LINES_COLOR = Color.parseColor("#111111");
    private static final int SCORE_CARD_CATEGORY_COLOR = Color.WHITE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        NavigationHelper.setupNavBack(this, this::onBackPressed);

        SharedPreferences scorePrefs = getSharedPreferences(SCORE_PREFS, MODE_PRIVATE);
        bindCategoryScores(findViewById(R.id.scoreGeneral), "General Knowledge", "general_knowledge", scorePrefs);
        bindCategoryScores(findViewById(R.id.scoreTechnology), "Technology", "technology", scorePrefs);
        bindCategoryScores(findViewById(R.id.scoreFun), "Fun", "fun", scorePrefs);
        bindCategoryScores(findViewById(R.id.scoreGeography), "Geography", "geography", scorePrefs);
        bindCategoryScores(findViewById(R.id.scoreMovie), "Movie", "movie", scorePrefs);
        bindCategoryScores(findViewById(R.id.scoreHistory), "History", "history", scorePrefs);
        bindCategoryScores(findViewById(R.id.scoreMusic), "Music", "music", scorePrefs);
        bindCategoryScores(findViewById(R.id.scoreRandom), "Random", "random", scorePrefs);

        bindProfileSummary(scorePrefs);

        TextView menuButton = findViewById(R.id.menuButton);
        menuButton.setOnClickListener(v -> {
            PopupMenu popupMenu = new PopupMenu(DashboardActivity.this, menuButton);
            popupMenu.getMenu().add("LOG OUT");
            popupMenu.setOnMenuItemClickListener(item -> {
                if ("LOG OUT".contentEquals(item.getTitle())) {
                    SharedPreferences sessionPrefs = getSharedPreferences(SESSION_PREFS, MODE_PRIVATE);
                    sessionPrefs.edit().clear().apply();

                    Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    return true;
                }
                return false;
            });
            popupMenu.show();
        });
    }

    private void bindCategoryScores(TextView textView, String categoryName, String categoryKey, SharedPreferences scorePrefs) {
        String scoreLines = "Easy: " + getBestScore(scorePrefs, categoryKey, "easy") + "\n"
                + "Medium: " + getBestScore(scorePrefs, categoryKey, "medium") + "\n"
                + "Hard: " + getBestScore(scorePrefs, categoryKey, "hard") + "\n";
        String cardText = scoreLines + categoryName;
        SpannableString styled = new SpannableString(cardText);
        int categoryStart = scoreLines.length();
        styled.setSpan(
                new ForegroundColorSpan(SCORE_CARD_LINES_COLOR),
                0,
                categoryStart,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        styled.setSpan(
                new ForegroundColorSpan(SCORE_CARD_CATEGORY_COLOR),
                categoryStart,
                cardText.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        textView.setText(styled);
        textView.setTextColor(SCORE_CARD_LINES_COLOR);
    }

    private void bindProfileSummary(SharedPreferences scorePrefs) {
        TextView pointsView = findViewById(R.id.profilePoints);
        TextView bestCategoryView = findViewById(R.id.profileBestCategory);
        TextView highestScoreView = findViewById(R.id.profileHighestScore);
        TextView lowestScoreView = findViewById(R.id.profileLowestScore);

        int totalPoints = 0;
        int bestCategoryIndex = 0;
        int bestCategoryPoints = Integer.MIN_VALUE;
        int highestScore = Integer.MIN_VALUE;
        int lowestNonZeroScore = Integer.MAX_VALUE;

        for (int i = 0; i < CATEGORY_KEYS.length; i++) {
            int categoryTotal = 0;
            for (String level : LEVEL_KEYS) {
                int score = getBestScore(scorePrefs, CATEGORY_KEYS[i], level);
                categoryTotal += score;
                totalPoints += score;
                if (score > highestScore) {
                    highestScore = score;
                }
                if (score > 0 && score < lowestNonZeroScore) {
                    lowestNonZeroScore = score;
                }
            }
            if (categoryTotal > bestCategoryPoints) {
                bestCategoryPoints = categoryTotal;
                bestCategoryIndex = i;
            }
        }

        if (highestScore < 0) {
            highestScore = 0;
        }
        if (lowestNonZeroScore == Integer.MAX_VALUE) {
            lowestNonZeroScore = 0;
        }

        pointsView.setText(String.valueOf(totalPoints));
        bestCategoryView.setText(CATEGORY_LABELS[bestCategoryIndex]);
        highestScoreView.setText(highestScore + " points");
        lowestScoreView.setText(lowestNonZeroScore + " points");
    }

    private int getBestScore(SharedPreferences scorePrefs, String category, String level) {
        return scorePrefs.getInt(category + "_" + level + "_best_score", 0);
    }
}
