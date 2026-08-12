package com.chuong.dragonaistudy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.model.User;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import java.security.SecureRandom;
import java.util.concurrent.Executor;

public class LoginActivity extends BaseActivity {

    private static final String TAG = "LoginActivity";
    private static final String WEB_CLIENT_ID = "592922612039-1hrke7t53kheopllej4195sigfv1jk8n.apps.googleusercontent.com";

    private CredentialManager credentialManager;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        MaterialButton btnGoogleLogin = findViewById(R.id.btnGoogleLogin);
        credentialManager = CredentialManager.create(this);
        db = new DatabaseHelper(this);

        btnGoogleLogin.setOnClickListener(v -> handleGoogleLogin());
    }

    private void handleGoogleLogin() {
        logCurrentSha1();
        Log.d(TAG, "Starting Google sign-in. Client ID: " + WEB_CLIENT_ID);

        GetSignInWithGoogleOption googleOption =
                new GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID)
                        .setNonce(generateNonce())
                        .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build();

        Executor mainExecutor = ContextCompat.getMainExecutor(this);
        credentialManager.getCredentialAsync(this, request, new CancellationSignal(), mainExecutor,
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse result) {
                        Toast.makeText(LoginActivity.this, "Da xac thuc, dang dang nhap...", Toast.LENGTH_SHORT).show();
                        handleSignIn(result.getCredential());
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        Log.e(TAG, "Google sign-in failed: " + e.getClass().getSimpleName() + " - " + e.getMessage());
                        Toast.makeText(LoginActivity.this, buildCredentialErrorMessage(e), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void handleSignIn(Credential credential) {
        try {
            GoogleIdTokenCredential tokenCredential = GoogleIdTokenCredential.createFrom(credential.getData());
            String idToken = tokenCredential.getIdToken();
            if (idToken == null || idToken.isEmpty()) {
                throw new IllegalStateException("Google did not return an ID token.");
            }

            AuthCredential firebaseCredential = GoogleAuthProvider.getCredential(idToken, null);
            FirebaseAuth.getInstance().signInWithCredential(firebaseCredential)
                    .addOnSuccessListener(authResult -> handleFirebaseUser(authResult.getUser(), tokenCredential))
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Firebase sign-in failed", e);
                        Toast.makeText(this, "Dang nhap Firebase that bai: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } catch (Exception e) {
            Log.e(TAG, "Failed to parse Google credential", e);
            Toast.makeText(this, "Loi xac thuc du lieu: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void handleFirebaseUser(FirebaseUser firebaseUser, GoogleIdTokenCredential tokenCredential) {
        if (firebaseUser == null) {
            Toast.makeText(this, "Khong lay duoc thong tin Firebase user.", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = firebaseUser.getUid();
        String email = firebaseUser.getEmail() != null ? firebaseUser.getEmail() : tokenCredential.getId();
        String name = firebaseUser.getDisplayName() != null ? firebaseUser.getDisplayName() : tokenCredential.getDisplayName();

        User existingUser = db.getUser(userId);
        if (existingUser == null && email != null && !email.isEmpty()) {
            User legacyUser = db.getUser(email);
            if (legacyUser != null) {
                db.migrateUserId(email, userId);
                legacyUser.setId(userId);
                existingUser = legacyUser;
            }
        }

        if (existingUser == null) {
            Intent intent = new Intent(this, SetupProfileActivity.class);
            intent.putExtra("google_id", userId);
            intent.putExtra("email", email);
            intent.putExtra("name", name);
            startActivity(intent);
        } else {
            saveUserSession(existingUser);
            startActivity(new Intent(this, LobbyActivity.class));
        }
        finish();
    }

    private String buildCredentialErrorMessage(GetCredentialException e) {
        String errorClass = e.getClass().getSimpleName();
        String errorMsg = e.getMessage();
        if (errorClass.contains("Cancellation")) {
            return "Dang nhap bi huy. Hay kiem tra Google Cloud Consent Screen va Support Email.";
        }
        if (errorMsg != null && errorMsg.contains("no credentials available")) {
            return "Khong tim thay tai khoan Google phu hop hoac SHA-1 chua khop.";
        }
        return "Dang nhap that bai: " + (errorMsg != null ? errorMsg : errorClass);
    }

    private void saveUserSession(User user) {
        getSharedPreferences(com.chuong.dragonaistudy.utils.Constants.PREF_NAME, MODE_PRIVATE).edit()
                .putString(com.chuong.dragonaistudy.utils.Constants.KEY_USER_ID, user.getId())
                .putString(com.chuong.dragonaistudy.utils.Constants.KEY_LEVEL, user.getLevel())
                .putString(com.chuong.dragonaistudy.utils.Constants.KEY_STYLE, user.getStyle())
                .apply();
    }

    private void logCurrentSha1() {
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(
                    getPackageName(),
                    android.content.pm.PackageManager.GET_SIGNATURES);
            for (android.content.pm.Signature signature : info.signatures) {
                java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
                byte[] digest = md.digest(signature.toByteArray());
                StringBuilder sb = new StringBuilder();
                for (byte b : digest) {
                    sb.append(String.format("%02X:", b));
                }
                Log.d(TAG, "Current app SHA-1: " + sb);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to read SHA-1", e);
        }
    }

    private String generateNonce() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
