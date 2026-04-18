package com.example.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class ForgotPasswordActivity extends Activity {

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_forgot_password);
		NavigationHelper.setupNavBack(this, this::finish);

		EditText email = findViewById(R.id.forgotEmail);
		Button resetButton = findViewById(R.id.resetPasswordButton);
		TextView goLogin = findViewById(R.id.goLoginFromForgot);

		resetButton.setOnClickListener(v -> {
			String emailText = email.getText().toString().trim();
			if (emailText.isEmpty()) {
				Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show();
				return;
			}
			if (!android.util.Patterns.EMAIL_ADDRESS.matcher(emailText).matches()) {
				Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
				return;
			}
			Toast.makeText(this, "Reset link flow coming soon", Toast.LENGTH_SHORT).show();
		});

		goLogin.setOnClickListener(v -> {
			startActivity(new Intent(this, LoginActivity.class));
			finish();
		});
	}
}
