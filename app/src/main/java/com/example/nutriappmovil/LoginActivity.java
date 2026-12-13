package com.example.nutriappmovil;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriappmovil.model.LoginRequest;
import com.example.nutriappmovil.model.LoginResponse;
import com.example.nutriappmovil.model.Usuario;
import com.example.nutriappmovil.network.ApiClient;
import com.example.nutriappmovil.network.ApiService;
import com.example.nutriappmovil.session.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail;
    private EditText etPassword;
    private Button btnLogin;
    private Button btnGoToRegister;
    private CheckBox cbShowPassword;
    private ProgressBar progressBarLogin;

    private ApiService apiService;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoToRegister = findViewById(R.id.btnGoToRegister);
        cbShowPassword = findViewById(R.id.cbShowPassword);
        progressBarLogin = findViewById(R.id.progressBarLogin);

        sessionManager = new SessionManager(this);
        apiService = ApiClient.getClient(this).create(ApiService.class);

        cbShowPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int cursorPosition = etPassword.getSelectionEnd();

            if (isChecked) {
                etPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            } else {
                etPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            }

            if (cursorPosition >= 0) {
                etPassword.setSelection(cursorPosition);
            }
        });

        btnLogin.setOnClickListener(v -> performLogin());

        btnGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

        checkExistingSession();
    }

    private void checkExistingSession() {
        if (sessionManager.isSessionExpired()) {
            sessionManager.clearSession();
            Toast.makeText(this, "Tu sesión expiró. Iniciá sesión de nuevo.", Toast.LENGTH_LONG).show();
            return;
        }

        String token = sessionManager.getToken();
        if (token != null && !token.isEmpty()) {
            Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }

    private void performLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        etEmail.setError(null);
        etPassword.setError(null);

        boolean hayErrores = false;

        if (email.isEmpty()) {
            etEmail.setError("Ingresá tu email");
            etEmail.requestFocus();
            hayErrores = true;
        } else if (!LoginValidator.isEmailValid(email)) {
            etEmail.setError("Ingresá un email válido (ej. usuario@dominio.com)");
            etEmail.requestFocus();
            hayErrores = true;
        }

        if (password.isEmpty()) {
            etPassword.setError("Ingresá tu contraseña");
            if (!hayErrores) etPassword.requestFocus();
            hayErrores = true;
        } else if (!LoginValidator.isPasswordValid(password)) {
            etPassword.setError("Mínimo 8 caracteres, con al menos una letra y un número");
            if (!hayErrores) etPassword.requestFocus();
            hayErrores = true;
        }

        if (hayErrores) {
            return;
        }

        mostrarCarga(true);

        LoginRequest request = new LoginRequest(email, password);
        apiService.login(request).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String token = response.body().getToken();
                    sessionManager.saveToken(token);
                    validarSesionNavegar();
                } else {
                    mostrarCarga(false);
                    Toast.makeText(LoginActivity.this, "Credenciales inválidas", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<LoginResponse> call, Throwable t) {
                mostrarCarga(false);
                Toast.makeText(LoginActivity.this, "Error de conexión", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void validarSesionNavegar() {
        apiService.me().enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(Call<Usuario> call, Response<Usuario> response) {
                mostrarCarga(false);
                if (response.isSuccessful() && response.body() != null) {
                    Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                } else {
                    sessionManager.clearSession();
                    Toast.makeText(LoginActivity.this, "Error al obtener perfil", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Usuario> call, Throwable t) {
                mostrarCarga(false);
                Toast.makeText(LoginActivity.this, "Error de conexión", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void mostrarCarga(boolean isLoading) {
        if (progressBarLogin != null) {
            progressBarLogin.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        btnLogin.setEnabled(!isLoading);
        etEmail.setEnabled(!isLoading);
        etPassword.setEnabled(!isLoading);
        cbShowPassword.setEnabled(!isLoading);
    }
}