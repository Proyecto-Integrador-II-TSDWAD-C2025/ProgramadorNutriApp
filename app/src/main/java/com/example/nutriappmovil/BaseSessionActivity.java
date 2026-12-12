package com.example.nutriappmovil;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriappmovil.session.SessionManager;

public abstract class BaseSessionActivity extends AppCompatActivity {

    protected SessionManager sessionManager;

    private final Handler sessionHandler = new Handler(Looper.getMainLooper());
    private final Runnable sessionTimeoutRunnable = () -> {
        if (!isFinishing() && !isDestroyed()) {
            volverAlLogin();
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sessionManager.isSessionExpired()) {
            volverAlLogin();
            return;
        }
        if (!sessionManager.isLoggedIn()) {
            cerrarSesionLocal();
            return;
        }
        programarExpiracionSesion();
    }

    @Override
    protected void onPause() {
        super.onPause();
        sessionHandler.removeCallbacks(sessionTimeoutRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        sessionHandler.removeCallbacks(sessionTimeoutRunnable);
    }

    @Override
    public void onUserInteraction() {
        super.onUserInteraction();
        if (sessionManager != null && !sessionManager.isSessionExpired()) {
            sessionManager.updateLastActivity();
            programarExpiracionSesion();
        }
    }

    protected void programarExpiracionSesion() {
        sessionHandler.removeCallbacks(sessionTimeoutRunnable);
        long remainingMs = sessionManager.getRemainingSessionTimeMs();
        if (remainingMs <= 0L) {
            volverAlLogin();
        } else {
            sessionHandler.postDelayed(sessionTimeoutRunnable, remainingMs);
        }
    }

    protected void cancelarTemporizadorSesion() {
        sessionHandler.removeCallbacks(sessionTimeoutRunnable);
    }

    protected void volverAlLogin() {
        cancelarTemporizadorSesion();
        sessionManager.clearSession();
        Toast.makeText(this, "Tu sesión expiró por inactividad. Iniciá sesión de nuevo.", Toast.LENGTH_LONG).show();

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    protected void cerrarSesionLocal() {
        cancelarTemporizadorSesion();
        sessionManager.clearSession();

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}