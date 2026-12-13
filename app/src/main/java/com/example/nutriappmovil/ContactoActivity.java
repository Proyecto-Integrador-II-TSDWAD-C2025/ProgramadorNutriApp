package com.example.nutriappmovil;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.nutriappmovil.model.ContactoRequest;
import com.example.nutriappmovil.model.Usuario;
import com.example.nutriappmovil.network.ApiClient;
import com.example.nutriappmovil.network.ApiService;

import org.json.JSONArray;
import org.json.JSONObject;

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
    private Call<Void> llamadaContacto;
    private boolean esSolicitudBaja;
    private boolean enviando;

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
        if (llamadaContacto != null) {
            llamadaContacto.cancel();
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
                // Si falla la carga previa, el usuario puede completar sus datos manualmente
            }
        });
    }

    private void validarYEnviar() {
        if (enviando) {
            return;
        }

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

        actualizarEstadoEnvio(true);

        ContactoRequest request = new ContactoRequest(nombre, email, asunto, mensaje);
        llamadaContacto = apiService.enviarContacto(request);
        llamadaContacto.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                actualizarEstadoEnvio(false);

                if (response.isSuccessful()) {
                    mostrarDialogoExito();
                } else if (response.code() == 401) {
                    volverAlLogin();
                } else if (response.code() == 400) {
                    procesarErroresValidacion(response);
                } else if (response.code() == 404 || response.code() == 405) {
                    new AlertDialog.Builder(ContactoActivity.this)
                            .setTitle("Servicio no disponible")
                            .setMessage("El endpoint de contacto aún no está habilitado en el servidor (error "
                                    + response.code() + "). Tu mensaje no pudo ser enviado.")
                            .setPositiveButton("Aceptar", null)
                            .show();
                } else {
                    Toast.makeText(
                            ContactoActivity.this,
                            "No se pudo enviar el mensaje (error " + response.code() + ").",
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                actualizarEstadoEnvio(false);
                Toast.makeText(
                        ContactoActivity.this,
                        "Error de conexión. Verificá tu internet e intentá nuevamente.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void actualizarEstadoEnvio(boolean enCurso) {
        enviando = enCurso;
        edtNombre.setEnabled(!enCurso);
        edtEmail.setEnabled(!enCurso);
        edtAsunto.setEnabled(!enCurso);
        edtMensaje.setEnabled(!enCurso);
        btnEnviar.setEnabled(!enCurso);

        if (enCurso) {
            btnEnviar.setText("Enviando mensaje…");
        } else if (esSolicitudBaja) {
            btnEnviar.setText("Enviar solicitud de baja");
        } else {
            btnEnviar.setText(R.string.boton_enviar);
        }
    }

    private void mostrarDialogoExito() {
        String titulo = esSolicitudBaja ? "Solicitud enviada" : "Mensaje enviado";
        String texto = esSolicitudBaja
                ? "Tu petición de baja fue registrada en el servidor. Un administrador revisará tu cuenta."
                : "Tu consulta fue enviada correctamente al equipo de NutriApp.";

        new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMessage(texto)
                .setPositiveButton("Volver al inicio", (dialog, which) -> finish())
                .setNegativeButton("Enviar otro", (dialog, which) -> {
                    edtAsunto.setText("");
                    edtMensaje.setText("");
                    esSolicitudBaja = false;
                    btnEnviar.setText(R.string.boton_enviar);
                })
                .show();
    }

    private void procesarErroresValidacion(Response<Void> response) {
        try {
            if (response.errorBody() != null) {
                String errorJson = response.errorBody().string();
                JSONObject errores = new JSONObject(errorJson);
                boolean mostradoEnCampo = false;

                if (errores.has("nombre")) {
                    mostrarErrorCampo(errores.get("nombre"), edtNombre);
                    mostradoEnCampo = true;
                }
                if (errores.has("email")) {
                    mostrarErrorCampo(errores.get("email"), edtEmail);
                    mostradoEnCampo = true;
                }
                if (errores.has("asunto")) {
                    mostrarErrorCampo(errores.get("asunto"), edtAsunto);
                    mostradoEnCampo = true;
                }
                if (errores.has("mensaje")) {
                    mostrarErrorCampo(errores.get("mensaje"), edtMensaje);
                    mostradoEnCampo = true;
                }

                if (!mostradoEnCampo) {
                    String detalle = errores.optString("detail", "Revisá los datos ingresados.");
                    Toast.makeText(this, detalle, Toast.LENGTH_LONG).show();
                }
                return;
            }
        } catch (Exception ignored) {
            // Caer al mensaje genérico si la respuesta no es JSON
        }

        Toast.makeText(this, "Revisá los datos ingresados (error 400).", Toast.LENGTH_LONG).show();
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