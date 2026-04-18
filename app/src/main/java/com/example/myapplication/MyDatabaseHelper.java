package com.example.myapplication;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;    
import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

public class MyDatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "users.db";
    public static final String TABLE_NAME = "users";
    public static final String COL_ID = "_id";
    public static final String COL_NAME = "full_name";
    public static final String COL_EMAILADDRESS = "email_address";
    public static final String COL_PASSWORD = "password";
    private static final String PASSWORD_HASH_PREFIX = "sha256$";
    private static final int DATABASE_VERSION = 1;

    private static final String DATABASE_CREATE = "create table " + TABLE_NAME + "(" + COL_ID + " integer primary key autoincrement, " + COL_NAME + " text not null, " + COL_EMAILADDRESS + " text not null, " + COL_PASSWORD + " text not null);";
    
    public MyDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(DATABASE_CREATE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.w(MyDatabaseHelper.class.getName(), "Upgrading database from version " + oldVersion + " to " + newVersion + ", which will destroy all old data");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }

    public boolean addUser(String full_name, String email, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        String normalizedEmail = normalizeEmail(email);
        if (userExistsByEmail(normalizedEmail)) {
            return false;
        }

        ContentValues contentValues = new ContentValues();
        contentValues.put(COL_NAME, full_name);
        contentValues.put(COL_EMAILADDRESS, normalizedEmail);
        contentValues.put(COL_PASSWORD, hashPassword(password));
        long result = db.insert(TABLE_NAME, null, contentValues);
        return result != -1;
    }
    
    public boolean checkUser(String email, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        String normalizedEmail = normalizeEmail(email);
        Cursor cursor = db.query(
                TABLE_NAME,
                new String[]{COL_ID, COL_PASSWORD},
                COL_EMAILADDRESS + " = ?",
                new String[]{normalizedEmail},
                null,
                null,
                null
        );

        boolean userExists = false;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                long userId = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
                String storedPassword = cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD));
                String hashedInput = hashPassword(password);

                if (storedPassword != null && storedPassword.startsWith(PASSWORD_HASH_PREFIX)) {
                    userExists = storedPassword.equals(hashedInput);
                } else if (storedPassword != null && storedPassword.equals(password)) {
                    userExists = true;
                    migrateLegacyPasswordHash(userId, hashedInput);
                }
            }
            cursor.close();
        }
        return userExists;
    }

    public boolean userExistsByEmail(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_NAME,
                new String[]{COL_ID},
                COL_EMAILADDRESS + " = ?",
                new String[]{normalizeEmail(email)},
                null,
                null,
                null
        );

        boolean exists = cursor != null && cursor.moveToFirst();
        if (cursor != null) {
            cursor.close();
        }
        return exists;
    }

    private void migrateLegacyPasswordHash(long userId, String hashedPassword) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_PASSWORD, hashedPassword);
        db.update(TABLE_NAME, values, COL_ID + " = ?", new String[]{String.valueOf(userId)});
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.US);
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return PASSWORD_HASH_PREFIX + hexString;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
