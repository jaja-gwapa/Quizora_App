package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {
    MyDatabaseHelper db;
    private static final String SESSION_PREFS = "user_session";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences sessionPrefs = getSharedPreferences(SESSION_PREFS, MODE_PRIVATE);
        if (sessionPrefs.getBoolean("logged_in", false)) {
            startActivity(new Intent(this, CategoryActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);
        NavigationHelper.setupNavBack(this, () -> {
            startActivity(new Intent(this, WelcomeActivity.class));
            finish();
        });
		final TextInputEditText email = findViewById(R.id.email);
		final TextInputEditText password = findViewById(R.id.password);
		final Button submitButton = findViewById(R.id.login);
		TextView forgetPassword = findViewById(R.id.forgetpassword);
		db = new MyDatabaseHelper(this);

        TextView goRegister = findViewById(R.id.goRegister);
        goRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

		forgetPassword.setOnClickListener(v -> {
			startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
		});

		submitButton.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				String emailText = email.getText().toString().trim();
				String passwordText = password.getText().toString().trim();

				if (emailText.isEmpty() || passwordText.isEmpty()) {
					Toast.makeText(LoginActivity.this, "Please fill all the fields", Toast.LENGTH_SHORT).show();
					return;
				}

				if (!android.util.Patterns.EMAIL_ADDRESS.matcher(emailText).matches()) {
					Toast.makeText(LoginActivity.this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
					return;
				}

				if (passwordText.length() < 6) {
					Toast.makeText(LoginActivity.this, "Password must be at least 6 characters long", Toast.LENGTH_SHORT).show();
					return;
				}

				boolean userData = db.checkUser(emailText, passwordText);
				if(userData) {
					SharedPreferences sessionPrefs = getSharedPreferences(SESSION_PREFS, MODE_PRIVATE);
					sessionPrefs.edit()
							.putBoolean("logged_in", true)
							.putString("email", emailText.toLowerCase())
							.apply();
					Toast.makeText(LoginActivity.this, "Loading Game...", Toast.LENGTH_SHORT).show();
				Intent intent = new Intent(LoginActivity.this, CategoryActivity.class);
    			startActivity(intent);
				} else {
					Toast.makeText(LoginActivity.this, "Wrong Credentials", Toast.LENGTH_SHORT).show();
				}
			}
		});	
    }
}

