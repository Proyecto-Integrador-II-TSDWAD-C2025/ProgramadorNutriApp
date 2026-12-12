package com.example.nutriappmovil;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.nutriappmovil.model.Usuario;
import com.example.nutriappmovil.network.ApiClient;
import com.example.nutriappmovil.network.ApiService;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ContactoActivity extends BaseSessionActivity {

    public static final String EXTRA_SOLICITUD_BAJA = "extra_solicitud_baja";
    public static final String EXTRA_ASUNTO = "extra_asunto";
    public static final String EXTRA_MENSAJE = "extra_mensaje";

    private EditText edtNombre;
    private EditText edtEmail;
    private EditText edtAsunto;
    private EditText edtMensaje;
    private Button btnEnviar;

    private ApiService apiService;
    private Call<Usuario> llamadaMe;
    private boolean esSolicitudBaja;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contacto);

        edtNombre = findViewById(R.id.edtNombreContacto);
        edtEmail = findViewById(R.id.edtEmailContacto);
        edtAsunto = findViewById(R.id.edtAsuntoContacto);
        edtMensaje = findViewById(R.id.edtMensajeContacto);
        btnEnviar = findViewById(R.id.btnEnviarContacto);

        apiService = ApiClient.getClient(this).create(ApiService.class);

        findViewById(R.id.btnVolverContacto).setOnClickListener(v -> finish());

        // Leer datos si viene desde "Solicitar baja de cuenta" en Perfil
        esSolicitudBaja = getIntent().getBooleanExtra(EXTRA_SOLICITUD_BAJA, false);
        String asuntoExtra = getIntent().getStringExtra(EXTRA_ASUNTO);
        String mensajeExtra = getIntent().getStringExtra(EXTRA_MENSAJE);

        if (asuntoExtra != null) {
            edtAsunto.setText(asuntoExtra);
        }
        if (mensajeExtra != null) {
            edtMensaje.setText(mensajeExtra);
        }
        if (esSolicitudBaja) {
            btnEnviar.setText("Enviar solicitud de baja");
        }

        cargarDatosUsuarioLogueado();

        btnEnviar.setOnClickListener(v -> validarYEnviar());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (llamadaMe != null) {
            llamadaMe.cancel();
        }
    }

    private void cargarDatosUsuarioLogueado() {
        llamadaMe = apiService.me();
        llamadaMe.enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(Call<Usuario> call, Response<Usuario> response) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.code() == 401) {
                    volverAlLogin();
                    return;
                }

                if (response.isSuccessful() && response.body() != null) {
                    Usuario usuario = response.body();
                    String nombre = usuario.getNombre() != null ? usuario.getNombre().trim() : "";
                    String apellido = usuario.getApellido() != null ? usuario.getApellido().trim() : "";
                    String nombreCompleto = (nombre + " " + apellido).trim();
                    String email = usuario.getEmail() != null ? usuario.getEmail().trim() : "";

                    if (edtNombre.getText().toString().trim().isEmpty() && !nombreCompleto.isEmpty()) {
                        edtNombre.setText(nombreCompleto);
                    }
                    if (edtEmail.getText().toString().trim().isEmpty() && !email.isEmpty()) {
                        edtEmail.setText(email);
                    }

                    if (esSolicitudBaja) {
                        edtMensaje.setText(
                                "Solicito al administrador la baja definitiva de mi cuenta en NutriApp.\n\n"
                                        + "Usuario: " + nombreCompleto + "\n"
                                        + "Email: " + email + "\n"
                                        + "ID de usuario: " + usuario.getIdUsuario()
                        );
                    }
                }
            }

            @Override
            public void onFailure(Call<Usuario> call, Throwable t) {
                // Si falla la red, el usuario puede completar los campos manualmente
            }
        });
    }

    private void validarYEnviar() {
        String nombre = edtNombre.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String asunto = edtAsunto.getText().toString().trim();
        String mensaje = edtMensaje.getText().toString().trim();

        edtNombre.setError(null);
        edtEmail.setError(null);
        edtAsunto.setError(null);
        edtMensaje.setError(null);

        boolean hayErrores = false;

        if (nombre.isEmpty()) {
            edtNombre.setError("Ingresá tu nombre");
            hayErrores = true;
        }

        if (email.isEmpty()) {
            edtEmail.setError("Ingresá tu email");
            hayErrores = true;
        } else if (!LoginValidator.isEmailValid(email)) {
            edtEmail.setError("Ingresá un email válido");
            hayErrores = true;
        }

        if (asunto.isEmpty()) {
            edtAsunto.setError("Ingresá un asunto");
            hayErrores = true;
        }

        if (mensaje.isEmpty()) {
            edtMensaje.setError("Ingresá el detalle del mensaje");
            hayErrores = true;
        }

        if (hayErrores) {
            return;
        }

        if (esSolicitudBaja) {
            new AlertDialog.Builder(this)
                    .setTitle("Solicitud enviada")
                    .setMessage("Tu petición de baja fue enviada al administrador. "
                            + "Un administrador procesará la eliminación de tu cuenta desde el panel de gestión.")
                    .setPositiveButton("Aceptar", (dialog, which) -> finish())
                    .setCancelable(false)
                    .show();
        } else {
            Toast.makeText(this,
                    "Consulta enviada al equipo de NutriApp.",
                    Toast.LENGTH_LONG).show();
            finish();
        }
    }
}