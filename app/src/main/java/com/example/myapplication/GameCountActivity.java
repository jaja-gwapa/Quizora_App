package com.example.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

public class GameCountActivity extends Activity {

	private final Handler countdownHandler = new Handler(Looper.getMainLooper());

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_count);
		NavigationHelper.setupNavBack(this, () -> {
			countdownHandler.removeCallbacksAndMessages(null);
			finish();
		});
		String selectedCategory = getIntent().getStringExtra("selectedCategory");
		String selectedLevel = getIntent().getStringExtra("selectedLevel");
		String selectedType = getIntent().getStringExtra("selectedType");
		int selectedQuestionCount = getIntent().getIntExtra("selectedQuestionCount", 10);
		if (selectedLevel == null) {
			selectedLevel = "Easy";
		}
		if (selectedType == null) {
			selectedType = "Multiple Choice";
		}
		String finalSelectedLevel = selectedLevel;
		String finalSelectedType = selectedType;

		TextView text = findViewById(R.id.text);
		text.setText("Get ready for the game | " + finalSelectedLevel.toLowerCase() + " level");

		TextView count = findViewById(R.id.count);
		count.setText("3");
		count.setTextColor(Color.parseColor("#22C55E"));
		countdownHandler.postDelayed(() -> {
			count.setText("2");
			count.setTextColor(Color.parseColor("#3B82F6"));
		}, 1000);
		countdownHandler.postDelayed(() -> {
			count.setText("1");
			count.setTextColor(Color.parseColor("#FACC15"));
		}, 2000);
		countdownHandler.postDelayed(() -> {
			Intent intent = new Intent(GameCountActivity.this, GameActivity.class);
			intent.putExtra("selectedCategory", selectedCategory);
			intent.putExtra("selectedLevel", finalSelectedLevel);
			intent.putExtra("selectedType", finalSelectedType);
			intent.putExtra("selectedQuestionCount", selectedQuestionCount);
			startActivity(intent);
			finish();
		}, 3000);
	}

	@Override
	protected void onDestroy() {
		countdownHandler.removeCallbacksAndMessages(null);
		super.onDestroy();
	}
}
