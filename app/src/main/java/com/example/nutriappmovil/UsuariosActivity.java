package com.example.nutriappmovil;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.text.method.TransformationMethod;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.nutriappmovil.model.CrearNutricionistaRequest;
import com.example.nutriappmovil.model.EditarUsuarioRequest;
import com.example.nutriappmovil.model.Rol;
import com.example.nutriappmovil.model.Usuario;
import com.example.nutriappmovil.model.UsuariosResponse;
import com.example.nutriappmovil.network.ApiClient;
import com.example.nutriappmovil.network.ApiService;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UsuariosActivity extends BaseSessionActivity {

    private static final int ID_ROL_ADMIN = 1;

    private ListView listaUsuarios;
    private ProgressBar progressUsuarios;
    private TextView tvMensajeUsuarios;
    private View btnCrearNutricionista;
    private View btnReintentarUsuarios;
    private ArrayAdapter<String> adapter;

    private final List<String> nombresUsuarios = new ArrayList<>();
    private final List<Usuario> usuariosCargados = new ArrayList<>();
    private final List<Rol> rolesCargados = new ArrayList<>();
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_usuarios);

        listaUsuarios = findViewById(R.id.listaUsuarios);
        progressUsuarios = findViewById(R.id.progressUsuarios);
        tvMensajeUsuarios = findViewById(R.id.tvMensajeUsuarios);
        btnCrearNutricionista = findViewById(R.id.btnCrearNutricionista);
        btnReintentarUsuarios = findViewById(R.id.btnReintentarUsuarios);

        View btnVolver = findViewById(R.id.btnVolverUsuarios);
        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> finish());
        }

        if (btnCrearNutricionista != null) {
            btnCrearNutricionista.setOnClickListener(v -> mostrarDialogoCrearNutricionista());
        }

        if (btnReintentarUsuarios != null) {
            btnReintentarUsuarios.setOnClickListener(v -> {
                cargarRoles();
                cargarUsuarios();
            });
        }

        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                nombresUsuarios
        );

        listaUsuarios.setAdapter(adapter);

        // Mantener presionado un usuario para mostrar las opciones.
        listaUsuarios.setOnItemLongClickListener(
                (parent, view, position, id) -> {

                    if (position < 0 || position >= usuariosCargados.size()) {
                        return true;
                    }

                    Usuario usuario = usuariosCargados.get(position);
                    boolean esAdmin = esAdministrador(usuario);

                    // Si el usuario seleccionado es administrador, no se ofrece la opción Eliminar.
                    String[] opciones = esAdmin
                            ? new String[]{"Editar"}
                            : new String[]{"Editar", "Eliminar"};

                    String sufijoRol = obtenerEtiquetaRol(usuario);
                    String titulo = usuario.getNombre() + " " + usuario.getApellido()
                            + (sufijoRol.isEmpty() ? "" : " " + sufijoRol);

                    AlertDialog dialogoOpciones = new AlertDialog.Builder(UsuariosActivity.this)
                            .setTitle(titulo)
                            .setItems(opciones, (dialog, which) -> {
                                if (which == 0) {
                                    editarUsuario(usuario);
                                } else if (which == 1 && !esAdmin) {
                                    confirmarEliminacion(usuario);
                                }
                            })
                            .setNegativeButton("Cancelar", null)
                            .create();

                    dialogoOpciones.show();
                    monitorearActividadEnDialogo(dialogoOpciones);

                    return true;
                }
        );

        cargarRoles();
        cargarUsuarios();
    }

    private boolean esAdministrador(Usuario usuario) {
        if (usuario == null || usuario.getRol() == null) {
            return false;
        }
        String nombreRol = usuario.getRol().getNombreRol();
        return usuario.getRol().getIdRol() == ID_ROL_ADMIN
                || (nombreRol != null && (nombreRol.equalsIgnoreCase("administrador")
                || nombreRol.equalsIgnoreCase("admin")));
    }

    private boolean esNutricionista(Usuario usuario) {
        if (usuario == null || usuario.getRol() == null || usuario.getRol().getNombreRol() == null) {
            return false;
        }
        return usuario.getRol().getNombreRol().equalsIgnoreCase("nutricionista");
    }

    private String obtenerEtiquetaRol(Usuario usuario) {
        if (esAdministrador(usuario)) {
            return "[Admin]";
        }
        if (esNutricionista(usuario)) {
            return "[Nutricionista]";
        }
        return "";
    }

    private String formatearNombreRol(String nombreRol) {
        if (nombreRol == null || nombreRol.trim().isEmpty()) {
            return "Sin rol";
        }
        String limpio = nombreRol.trim().toLowerCase(Locale.getDefault());
        return limpio.substring(0, 1).toUpperCase(Locale.getDefault()) + limpio.substring(1);
    }

    // Cargar roles disponibles para el selector de edición.
    private void cargarRoles() {
        ApiService apiService = ApiClient.getClient(this).create(ApiService.class);

        apiService.listarRoles().enqueue(new Callback<JsonElement>() {
            @Override
            public void onResponse(Call<JsonElement> call, Response<JsonElement> response) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    return;
                }

                JsonElement body = response.body();
                JsonArray array = null;

                if (body.isJsonArray()) {
                    array = body.getAsJsonArray();
                } else if (body.isJsonObject()) {
                    JsonObject obj = body.getAsJsonObject();
                    if (obj.has("results") && obj.get("results").isJsonArray()) {
                        array = obj.getAsJsonArray("results");
                    }
                }

                if (array == null) {
                    return;
                }

                rolesCargados.clear();
                for (JsonElement element : array) {
                    Rol rol = gson.fromJson(element, Rol.class);
                    if (rol != null) {
                        rolesCargados.add(rol);
                    }
                }
            }

            @Override
            public void onFailure(Call<JsonElement> call, Throwable t) {
                // Si falla, el formulario de edición mantiene el rol actual del usuario.
            }
        });
    }

    // Cargar los usuarios desde la API.
    private void cargarUsuarios() {

        progressUsuarios.setVisibility(View.VISIBLE);
        tvMensajeUsuarios.setVisibility(View.GONE);
        if (btnReintentarUsuarios != null) {
            btnReintentarUsuarios.setVisibility(View.GONE);
        }

        ApiService apiService = ApiClient.getClient(this)
                .create(ApiService.class);

        apiService.listarUsuarios().enqueue(
                new Callback<UsuariosResponse>() {

                    @Override
                    public void onResponse(
                            Call<UsuariosResponse> call,
                            Response<UsuariosResponse> response
                    ) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        progressUsuarios.setVisibility(View.GONE);

                        if (response.code() == 401) {
                            SesionUtil.volverAlLoginPorSesionExpirada(UsuariosActivity.this);
                            return;
                        }

                        if (response.code() == 403) {
                            if (btnCrearNutricionista != null) {
                                btnCrearNutricionista.setVisibility(View.GONE);
                            }
                            listaUsuarios.setVisibility(View.GONE);
                            tvMensajeUsuarios.setText(
                                    "No tenés permisos de administrador para gestionar usuarios (error 403)."
                            );
                            tvMensajeUsuarios.setVisibility(View.VISIBLE);
                            return;
                        }

                        if (response.isSuccessful() && response.body() != null) {

                            nombresUsuarios.clear();
                            usuariosCargados.clear();

                            List<Usuario> usuarios = response.body().getResults();

                            if (usuarios != null) {

                                for (Usuario usuario : usuarios) {

                                    usuariosCargados.add(usuario);

                                    String nombre = usuario.getNombre() != null
                                            ? usuario.getNombre() : "";

                                    String apellido = usuario.getApellido() != null
                                            ? usuario.getApellido() : "";

                                    String email = usuario.getEmail() != null
                                            ? usuario.getEmail() : "";

                                    String etiqueta = obtenerEtiquetaRol(usuario);
                                    String sufijo = etiqueta.isEmpty() ? "" : " " + etiqueta;

                                    nombresUsuarios.add(
                                            nombre + " " + apellido + sufijo
                                                    + "\n" + email
                                    );
                                }
                            }

                            adapter.notifyDataSetChanged();

                            if (nombresUsuarios.isEmpty()) {
                                listaUsuarios.setVisibility(View.GONE);
                                tvMensajeUsuarios.setText("No hay usuarios para mostrar.");
                                tvMensajeUsuarios.setVisibility(View.VISIBLE);
                            } else {
                                listaUsuarios.setVisibility(View.VISIBLE);
                            }

                        } else {
                            listaUsuarios.setVisibility(View.GONE);
                            tvMensajeUsuarios.setText(
                                    "No se pudieron cargar los usuarios. Código: "
                                            + response.code()
                            );
                            tvMensajeUsuarios.setVisibility(View.VISIBLE);
                            if (btnReintentarUsuarios != null) {
                                btnReintentarUsuarios.setVisibility(View.VISIBLE);
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<UsuariosResponse> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        progressUsuarios.setVisibility(View.GONE);
                        listaUsuarios.setVisibility(View.GONE);
                        tvMensajeUsuarios.setText("Error de conexión: " + t.getMessage());
                        tvMensajeUsuarios.setVisibility(View.VISIBLE);
                        if (btnReintentarUsuarios != null) {
                            btnReintentarUsuarios.setVisibility(View.VISIBLE);
                        }
                    }
                }
        );
    }

    // Mostrar el formulario para dar de alta un nuevo nutricionista.
    private void mostrarDialogoCrearNutricionista() {
        EditText inputNombre = new EditText(this);
        inputNombre.setHint("Nombre");
        inputNombre.setSingleLine(true);
        inputNombre.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        EditText inputApellido = new EditText(this);
        inputApellido.setHint("Apellido");
        inputApellido.setSingleLine(true);
        inputApellido.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        EditText inputEmail = new EditText(this);
        inputEmail.setHint("Correo electrónico");
        inputEmail.setSingleLine(true);
        inputEmail.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        EditText inputPassword = new EditText(this);
        inputPassword.setHint("Contraseña (mín. 8 caracteres, letra y número)");
        inputPassword.setSingleLine(true);
        inputPassword.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        EditText inputConfirmPassword = new EditText(this);
        inputConfirmPassword.setHint("Repetir contraseña");
        inputConfirmPassword.setSingleLine(true);
        inputConfirmPassword.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        CheckBox cbMostrar = new CheckBox(this);
        cbMostrar.setText("Mostrar contraseñas");
        cbMostrar.setOnCheckedChangeListener((buttonView, isChecked) -> {
            TransformationMethod method = isChecked
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance();
            aplicarVisibilidadContrasena(inputPassword, method);
            aplicarVisibilidadContrasena(inputConfirmPassword, method);
        });

        LinearLayout formulario = new LinearLayout(this);
        formulario.setOrientation(LinearLayout.VERTICAL);

        int margen = (int) (20 * getResources().getDisplayMetrics().density);
        formulario.setPadding(margen, margen / 2, margen, 0);

        formulario.addView(inputNombre);
        formulario.addView(inputApellido);
        formulario.addView(inputEmail);
        formulario.addView(inputPassword);
        formulario.addView(inputConfirmPassword);
        formulario.addView(cbMostrar);

        ScrollView contenedor = new ScrollView(this);
        contenedor.addView(formulario);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Nuevo nutricionista")
                .setView(contenedor)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Crear", null)
                .create();

        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String nombre = inputNombre.getText().toString().trim();
                    String apellido = inputApellido.getText().toString().trim();
                    String email = inputEmail.getText().toString().trim();
                    String password = inputPassword.getText().toString();
                    String confirmPassword = inputConfirmPassword.getText().toString();

                    inputNombre.setError(null);
                    inputApellido.setError(null);
                    inputEmail.setError(null);
                    inputPassword.setError(null);
                    inputConfirmPassword.setError(null);

                    boolean hayErrores = false;

                    if (!LoginValidator.isNameValid(nombre)) {
                        inputNombre.setError("Ingresá un nombre válido (solo letras, mín. 2 caracteres)");
                        hayErrores = true;
                    }
                    if (!LoginValidator.isNameValid(apellido)) {
                        inputApellido.setError("Ingresá un apellido válido (solo letras, mín. 2 caracteres)");
                        hayErrores = true;
                    }
                    if (!LoginValidator.isEmailValid(email)) {
                        inputEmail.setError("Ingresá un correo electrónico válido");
                        hayErrores = true;
                    }
                    if (!LoginValidator.isPasswordValid(password)) {
                        inputPassword.setError("Mínimo 8 caracteres, con al menos una letra y un número");
                        hayErrores = true;
                    }
                    if (!LoginValidator.doPasswordsMatch(password, confirmPassword)) {
                        inputConfirmPassword.setError("Las contraseñas no coinciden");
                        hayErrores = true;
                    }

                    if (hayErrores) {
                        return;
                    }

                    CrearNutricionistaRequest request = new CrearNutricionistaRequest(
                            nombre,
                            apellido,
                            email,
                            password
                    );

                    ApiService apiService = ApiClient.getClient(UsuariosActivity.this)
                            .create(ApiService.class);

                    dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);

                    apiService.crearNutricionista(request).enqueue(new Callback<Usuario>() {
                        @Override
                        public void onResponse(Call<Usuario> call, Response<Usuario> response) {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            if (response.code() == 401) {
                                dialogo.dismiss();
                                SesionUtil.volverAlLoginPorSesionExpirada(UsuariosActivity.this);
                                return;
                            }

                            if (response.isSuccessful()) {
                                Toast.makeText(
                                        UsuariosActivity.this,
                                        "Nutricionista creado correctamente",
                                        Toast.LENGTH_SHORT
                                ).show();
                                dialogo.dismiss();
                                // Recargamos roles (por si el backend acaba de crear 'nutricionista') y usuarios.
                                cargarRoles();
                                cargarUsuarios();
                            } else if (response.code() == 403) {
                                dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                Toast.makeText(
                                        UsuariosActivity.this,
                                        "No tenés permisos de administrador para crear nutricionistas (403).",
                                        Toast.LENGTH_LONG
                                ).show();
                            } else {
                                dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                mostrarErroresCreacion(
                                        response,
                                        inputNombre,
                                        inputApellido,
                                        inputEmail,
                                        inputPassword
                                );
                            }
                        }

                        @Override
                        public void onFailure(Call<Usuario> call, Throwable t) {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                            Toast.makeText(
                                    UsuariosActivity.this,
                                    "Error de conexión: " + t.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });
                }));

        dialogo.show();
        monitorearActividadEnDialogo(
                dialogo,
                inputNombre,
                inputApellido,
                inputEmail,
                inputPassword,
                inputConfirmPassword
        );
    }

    private void aplicarVisibilidadContrasena(EditText campo, TransformationMethod method) {
        int cursor = campo.getSelectionEnd();
        campo.setTransformationMethod(method);
        if (cursor >= 0 && cursor <= campo.getText().length()) {
            campo.setSelection(cursor);
        }
    }

    private void mostrarErroresCreacion(
            Response<Usuario> response,
            EditText inputNombre,
            EditText inputApellido,
            EditText inputEmail,
            EditText inputPassword
    ) {
        try {
            if (response.errorBody() != null) {
                String errorJson = response.errorBody().string();
                JSONObject errores = new JSONObject(errorJson);
                boolean mostradoEnCampo = false;

                if (errores.has("nombre")) {
                    mostrarErrorCampo(errores.get("nombre"), inputNombre);
                    mostradoEnCampo = true;
                }
                if (errores.has("apellido")) {
                    mostrarErrorCampo(errores.get("apellido"), inputApellido);
                    mostradoEnCampo = true;
                }
                if (errores.has("email")) {
                    mostrarErrorCampo(errores.get("email"), inputEmail);
                    mostradoEnCampo = true;
                }
                if (errores.has("contrasena")) {
                    mostrarErrorCampo(errores.get("contrasena"), inputPassword);
                    mostradoEnCampo = true;
                }

                if (!mostradoEnCampo) {
                    Toast.makeText(
                            this,
                            "Error " + response.code() + ": " + errorJson,
                            Toast.LENGTH_LONG
                    ).show();
                }
                return;
            }
        } catch (Exception ignored) {
            // Caer al mensaje genérico si no es JSON válido.
        }

        Toast.makeText(
                this,
                "No se pudo crear el nutricionista (código " + response.code() + ").",
                Toast.LENGTH_LONG
        ).show();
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

    // Mostrar el formulario de edición (incluyendo cambio de rol).
    private void editarUsuario(Usuario usuario) {

        if (usuario.getRol() == null) {
            Toast.makeText(
                    this,
                    "No se puede editar este usuario porque no tiene un rol asignado.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        EditText inputNombre = new EditText(this);
        inputNombre.setHint("Nombre");
        inputNombre.setSingleLine(true);
        inputNombre.setText(usuario.getNombre());

        EditText inputApellido = new EditText(this);
        inputApellido.setHint("Apellido");
        inputApellido.setSingleLine(true);
        inputApellido.setText(usuario.getApellido());

        EditText inputEmail = new EditText(this);
        inputEmail.setHint("Correo electrónico");
        inputEmail.setSingleLine(true);
        inputEmail.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );
        inputEmail.setText(usuario.getEmail());

        LinearLayout formulario = new LinearLayout(this);
        formulario.setOrientation(LinearLayout.VERTICAL);

        int margen = (int) (20 * getResources().getDisplayMetrics().density);
        formulario.setPadding(margen, margen / 2, margen, 0);

        formulario.addView(inputNombre);
        formulario.addView(inputApellido);
        formulario.addView(inputEmail);

        // Selector de rol (si los roles fueron cargados desde GET /api/roles/)
        Spinner spinnerRol = null;
        final List<Rol> opcionesRol = new ArrayList<>();

        if (!rolesCargados.isEmpty()) {
            TextView tvLabelRol = new TextView(this);
            tvLabelRol.setText("Rol");
            tvLabelRol.setPadding(0, margen / 2, 0, 4);
            formulario.addView(tvLabelRol);

            spinnerRol = new Spinner(this);
            List<String> nombresRoles = new ArrayList<>();
            int indiceSeleccionado = 0;

            for (Rol rol : rolesCargados) {
                opcionesRol.add(rol);
                nombresRoles.add(formatearNombreRol(rol.getNombreRol()));
                if (rol.getIdRol() == usuario.getRol().getIdRol()) {
                    indiceSeleccionado = opcionesRol.size() - 1;
                }
            }

            ArrayAdapter<String> rolAdapter = new ArrayAdapter<>(
                    this,
                    android.R.layout.simple_spinner_item,
                    nombresRoles
            );
            rolAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerRol.setAdapter(rolAdapter);
            spinnerRol.setSelection(indiceSeleccionado);

            // Evitar bajarle el rol a una cuenta administrador desde la app.
            if (esAdministrador(usuario)) {
                spinnerRol.setEnabled(false);
            }

            formulario.addView(spinnerRol);
        }

        final Spinner spinnerRolFinal = spinnerRol;

        ScrollView contenedor = new ScrollView(this);
        contenedor.addView(formulario);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Editar usuario")
                .setView(contenedor)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();

        dialogo.setOnShowListener(d -> {
            dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String nombre = inputNombre.getText().toString().trim();
                        String apellido = inputApellido.getText().toString().trim();
                        String email = inputEmail.getText().toString().trim();

                        if (nombre.isEmpty() || apellido.isEmpty() || email.isEmpty()) {
                            Toast.makeText(
                                    UsuariosActivity.this,
                                    "Completá todos los campos",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        if (!LoginValidator.isEmailValid(email)) {
                            Toast.makeText(
                                    UsuariosActivity.this,
                                    "Ingresá un correo electrónico válido",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        int idRolSeleccionado = usuario.getRol().getIdRol();
                        if (spinnerRolFinal != null
                                && !esAdministrador(usuario)
                                && !opcionesRol.isEmpty()) {
                            int pos = spinnerRolFinal.getSelectedItemPosition();
                            if (pos >= 0 && pos < opcionesRol.size()) {
                                idRolSeleccionado = opcionesRol.get(pos).getIdRol();
                            }
                        }

                        EditarUsuarioRequest request = new EditarUsuarioRequest(
                                nombre,
                                apellido,
                                email,
                                idRolSeleccionado
                        );

                        ApiService apiService = ApiClient.getClient(UsuariosActivity.this)
                                .create(ApiService.class);

                        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);

                        apiService.editarUsuario(usuario.getIdUsuario(), request)
                                .enqueue(new Callback<Void>() {

                                    @Override
                                    public void onResponse(Call<Void> call, Response<Void> response) {
                                        if (isFinishing() || isDestroyed()) {
                                            return;
                                        }
                                        if (response.code() == 401) {
                                            dialogo.dismiss();
                                            SesionUtil.volverAlLoginPorSesionExpirada(UsuariosActivity.this);
                                            return;
                                        }

                                        if (response.isSuccessful()) {
                                            Toast.makeText(
                                                    UsuariosActivity.this,
                                                    "Usuario actualizado correctamente",
                                                    Toast.LENGTH_SHORT
                                            ).show();
                                            dialogo.dismiss();
                                            cargarUsuarios();
                                        } else if (response.code() == 403) {
                                            dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                            Toast.makeText(
                                                    UsuariosActivity.this,
                                                    "No tenés permisos para editar este usuario (403).",
                                                    Toast.LENGTH_LONG
                                            ).show();
                                        } else {
                                            String detalle = "El servidor no informó el motivo.";
                                            try {
                                                if (response.errorBody() != null) {
                                                    detalle = response.errorBody().string();
                                                }
                                            } catch (Exception e) {
                                                detalle = e.getMessage();
                                            }

                                            dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                            Toast.makeText(
                                                    UsuariosActivity.this,
                                                    "Error " + response.code() + ": " + detalle,
                                                    Toast.LENGTH_LONG
                                            ).show();
                                        }
                                    }

                                    @Override
                                    public void onFailure(Call<Void> call, Throwable t) {
                                        if (isFinishing() || isDestroyed()) {
                                            return;
                                        }
                                        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                        Toast.makeText(
                                                UsuariosActivity.this,
                                                "Error de conexión: " + t.getMessage(),
                                                Toast.LENGTH_LONG
                                        ).show();
                                    }
                                });
                    });
        });

        dialogo.show();
        monitorearActividadEnDialogo(
                dialogo,
                inputNombre,
                inputApellido,
                inputEmail
        );
    }

    // Pedir confirmación antes de eliminar.
    private void confirmarEliminacion(Usuario usuario) {
        if (esAdministrador(usuario)) {
            Toast.makeText(
                    this,
                    "No se puede eliminar una cuenta con rol de administrador.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        AlertDialog dialogoConfirmacion = new AlertDialog.Builder(this)
                .setTitle("Eliminar usuario")
                .setMessage(
                        "¿Querés eliminar a "
                                + usuario.getNombre() + " "
                                + usuario.getApellido() + "?"
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialog, which) -> eliminarUsuario(usuario))
                .create();

        dialogoConfirmacion.show();
        monitorearActividadEnDialogo(dialogoConfirmacion);
    }

    // Enviar la solicitud de eliminación a la API.
    private void eliminarUsuario(Usuario usuario) {
        if (esAdministrador(usuario)) {
            Toast.makeText(
                    this,
                    "No se puede eliminar una cuenta con rol de administrador.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        ApiService apiService = ApiClient.getClient(this).create(ApiService.class);

        apiService.eliminarUsuario(usuario.getIdUsuario())
                .enqueue(new Callback<Void>() {

                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (response.code() == 401) {
                            SesionUtil.volverAlLoginPorSesionExpirada(UsuariosActivity.this);
                            return;
                        }

                        if (response.isSuccessful()) {
                            Toast.makeText(
                                    UsuariosActivity.this,
                                    "Usuario eliminado correctamente",
                                    Toast.LENGTH_SHORT
                            ).show();
                            cargarUsuarios();
                        } else if (response.code() == 403) {
                            Toast.makeText(
                                    UsuariosActivity.this,
                                    "Acción bloqueada: no tenés permisos o no se puede eliminar un administrador (403).",
                                    Toast.LENGTH_LONG
                            ).show();
                        } else {
                            Toast.makeText(
                                    UsuariosActivity.this,
                                    "No se pudo eliminar. Código: " + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        Toast.makeText(
                                UsuariosActivity.this,
                                "Error de conexión: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}