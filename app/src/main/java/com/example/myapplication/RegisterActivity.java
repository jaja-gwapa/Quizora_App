package com.example.myapplication;

import android.app.*;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import java.util.Locale;

public class RegisterActivity extends Activity {
	MyDatabaseHelper db;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_register);
		NavigationHelper.setupNavBack(this, this::finish);
		final TextView helloTextView = (TextView) findViewById(R.id.text);
		final EditText name = (EditText) findViewById(R.id.name);
		final EditText email = (EditText) findViewById(R.id.email);
		final EditText password = (EditText) findViewById(R.id.password);
		final Button submitButton = (Button) findViewById(R.id.register);
		db = new MyDatabaseHelper(this);
		
		TextView goLogin = findViewById(R.id.goLogin);
		goLogin.setOnClickListener(v -> {
			Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
			startActivity(intent);
			finish();
		});

		submitButton.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				String nameText = name.getText().toString().trim();
				String emailText = email.getText().toString().trim();
				String passwordText = password.getText().toString().trim();

				if (nameText.isEmpty() || emailText.isEmpty() || passwordText.isEmpty()) {
					Toast.makeText(RegisterActivity.this, "Please fill all the fields", Toast.LENGTH_SHORT).show();
					return;
				}

				if (!android.util.Patterns.EMAIL_ADDRESS.matcher(emailText).matches()) {
					Toast.makeText(RegisterActivity.this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
					return;
				}

				if (nameText.length() < 2) {
					Toast.makeText(RegisterActivity.this, "Name must be at least 2 characters long", Toast.LENGTH_SHORT).show();
					return;
				}

				if (passwordText.length() < 6) {
					Toast.makeText(RegisterActivity.this, "Password must be at least 6 characters long", Toast.LENGTH_SHORT).show();
					return;
				}

				String normalizedEmail = emailText.toLowerCase(Locale.US);
				if (db.userExistsByEmail(normalizedEmail)) {
					Toast.makeText(RegisterActivity.this, "Email is already registered", Toast.LENGTH_SHORT).show();
					return;
				}

				boolean userData = db.addUser(nameText, emailText, passwordText);
				if(userData) {
					Toast.makeText(RegisterActivity.this, "Registered", Toast.LENGTH_SHORT).show();
				Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
    			startActivity(intent);
    			finish();
				} else {
					Toast.makeText(RegisterActivity.this, "Not Registered", Toast.LENGTH_SHORT).show();
				}
			}
		});	
	}
}
