package com.example.nutriappmovil;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriappmovil.model.RegisterRequest;
import com.example.nutriappmovil.model.Usuario;
import com.example.nutriappmovil.network.ApiClient;
import com.example.nutriappmovil.network.ApiService;

import org.json.JSONArray;
import org.json.JSONObject;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    private Button btnRegisterSubmit;
    private Button btnBackToLogin;

    private EditText etNombre;
    private EditText etApellido;
    private EditText etEmail;
    private EditText etPassword;
    private EditText etPasswordRepeat;
    private CheckBox cbShowPassword;

    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        btnRegisterSubmit = findViewById(R.id.btnRegisterSubmit);
        btnBackToLogin = findViewById(R.id.btnBackToLogin);

        etNombre = findViewById(R.id.etRegisterName);
        etApellido = findViewById(R.id.etRegisterLastName);
        etEmail = findViewById(R.id.etRegisterEmail);
        etPassword = findViewById(R.id.etRegisterPassword);
        etPasswordRepeat = findViewById(R.id.etRegisterPasswordRepeat);
        cbShowPassword = findViewById(R.id.cbShowRegisterPassword);

        apiService = ApiClient.getClient(this)
                .create(ApiService.class);

        cbShowPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {

            int cursorPassword = etPassword.getSelectionEnd();
            int cursorRepeat = etPasswordRepeat.getSelectionEnd();

            if (isChecked) {

                etPassword.setTransformationMethod(
                        HideReturnsTransformationMethod.getInstance());

                etPasswordRepeat.setTransformationMethod(
                        HideReturnsTransformationMethod.getInstance());

            } else {

                etPassword.setTransformationMethod(
                        PasswordTransformationMethod.getInstance());

                etPasswordRepeat.setTransformationMethod(
                        PasswordTransformationMethod.getInstance());
            }

            if (cursorPassword >= 0) {
                etPassword.setSelection(cursorPassword);
            }

            if (cursorRepeat >= 0) {
                etPasswordRepeat.setSelection(cursorRepeat);
            }
        });

        btnBackToLogin.setOnClickListener(v -> finish());

        btnRegisterSubmit.setOnClickListener(v -> performRegister());
    }

    private void performRegister() {

        String nombre = etNombre.getText().toString().trim();
        String apellido = etApellido.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String passwordRepeat = etPasswordRepeat.getText().toString();

        etNombre.setError(null);
        etApellido.setError(null);
        etEmail.setError(null);
        etPassword.setError(null);
        etPasswordRepeat.setError(null);

        boolean hayErrores = false;

        if (nombre.isEmpty()) {
            etNombre.setError("Ingresá tu nombre");
            hayErrores = true;
        } else if (!LoginValidator.isNameValid(nombre)) {
            etNombre.setError("Ingresá un nombre válido (solo letras, mínimo 2 caracteres)");
            hayErrores = true;
        }

        if (apellido.isEmpty()) {
            etApellido.setError("Ingresá tu apellido");
            hayErrores = true;
        } else if (!LoginValidator.isNameValid(apellido)) {
            etApellido.setError("Ingresá un apellido válido (solo letras, mínimo 2 caracteres)");
            hayErrores = true;
        }

        if (email.isEmpty()) {
            etEmail.setError("Ingresá tu email");
            hayErrores = true;
        } else if (!LoginValidator.isEmailValid(email)) {
            etEmail.setError("Ingresá un email válido (ej. usuario@dominio.com)");
            hayErrores = true;
        }

        if (password.isEmpty()) {
            etPassword.setError("Ingresá tu contraseña");
            hayErrores = true;
        } else if (!LoginValidator.isPasswordValid(password)) {
            etPassword.setError("Mínimo 8 caracteres, con al menos una letra y un número");
            hayErrores = true;
        }
        if (passwordRepeat.isEmpty()) {

            etPasswordRepeat.setError("Repetí tu contraseña");
            hayErrores = true;

        } else if (!password.equals(passwordRepeat)) {

            etPasswordRepeat.setError("Las contraseñas no coinciden");
            hayErrores = true;
        }

        if (hayErrores) {
            return;
        }

        btnRegisterSubmit.setEnabled(false);

        RegisterRequest request =
                new RegisterRequest(email, password, nombre, apellido);

        apiService.register(request).enqueue(new Callback<Usuario>() {

            @Override
            public void onResponse(
                    Call<Usuario> call,
                    Response<Usuario> response
            ) {
                btnRegisterSubmit.setEnabled(true);

                if (response.isSuccessful()) {

                    Toast.makeText(
                            RegisterActivity.this,
                            "Cuenta creada. Ahora iniciá sesión.",
                            Toast.LENGTH_LONG
                    ).show();

                    Intent intent = new Intent(
                            RegisterActivity.this,
                            LoginActivity.class
                    );

                    intent.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK
                                    | Intent.FLAG_ACTIVITY_CLEAR_TASK
                    );

                    startActivity(intent);
                    finish();

                } else {

                    try {
                        if (response.errorBody() != null) {

                            String errorJson =
                                    response.errorBody().string();

                            JSONObject errores =
                                    new JSONObject(errorJson);

                            if (errores.has("nombre")) {
                                mostrarErrorCampo(errores.get("nombre"), etNombre);
                            } else if (errores.has("apellido")) {
                                mostrarErrorCampo(errores.get("apellido"), etApellido);
                            } else if (errores.has("email")) {
                                mostrarErrorCampo(errores.get("email"), etEmail);
                            } else if (errores.has("password")) {
                                mostrarErrorCampo(errores.get("password"), etPassword);
                            } else if (errores.has("contrasena")) {
                                mostrarErrorCampo(errores.get("contrasena"), etPassword);
                            } else {
                                Toast.makeText(
                                        RegisterActivity.this,
                                        errorJson,
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        }

                    } catch (Exception e) {
                        Toast.makeText(
                                RegisterActivity.this,
                                "No se pudo procesar el error del registro",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
            }

            @Override
            public void onFailure(
                    Call<Usuario> call,
                    Throwable t
            ) {
                btnRegisterSubmit.setEnabled(true);

                Toast.makeText(
                        RegisterActivity.this,
                        "Error de conexión",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private void mostrarErrorCampo(Object error, EditText campo) {
        if (error instanceof JSONArray) {
            JSONArray mensajes = (JSONArray) error;

            if (mensajes.length() > 0) {
                campo.setError(mensajes.optString(0));
            }
        } else {
            campo.setError(error.toString());
        }
    }
}