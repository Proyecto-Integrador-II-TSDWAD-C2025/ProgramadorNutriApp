package com.example.nutriappmovil;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Window;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriappmovil.session.SessionManager;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;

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

    /**
     * Detecta toques, teclas y escritura en EditText dentro de un AlertDialog
     * para reiniciar el temporizador de inactividad de la sesión.
     */
    protected void monitorearActividadEnDialogo(Dialog dialog, EditText... campos) {
        if (dialog != null && dialog.getWindow() != null) {
            Window window = dialog.getWindow();
            Window.Callback original = window.getCallback();
            if (original != null) {
                Window.Callback proxy = (Window.Callback) Proxy.newProxyInstance(
                        Window.Callback.class.getClassLoader(),
                        new Class<?>[]{Window.Callback.class},
                        (p, method, args) -> {
                            String name = method.getName();
                            if ("dispatchTouchEvent".equals(name) || "dispatchKeyEvent".equals(name)) {
                                onUserInteraction();
                            }
                            try {
                                return method.invoke(original, args);
                            } catch (InvocationTargetException e) {
                                throw e.getTargetException();
                            }
                        }
                );
                window.setCallback(proxy);
            }
        }

        if (campos != null) {
            TextWatcher watcher = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    onUserInteraction();
                }

                @Override
                public void afterTextChanged(Editable s) { }
            };

            for (EditText campo : campos) {
                if (campo != null) {
                    campo.addTextChangedListener(watcher);
                }
            }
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