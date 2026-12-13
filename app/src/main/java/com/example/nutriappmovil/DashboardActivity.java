package com.example.nutriappmovil;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.example.nutriappmovil.model.Usuario;
import com.example.nutriappmovil.network.ApiClient;
import com.example.nutriappmovil.network.ApiService;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DashboardActivity extends BaseSessionActivity {

    private TextView tvSaludo;
    private TextView tvRol;
    private View cardRevisionPerfiles;
    private View cardAdministrarUsuarios;
    private TextView tvErrorDashboard;
    private ProgressBar progressDashboard;
    private View layoutErrorDashboard;

    private ApiService apiService;
    private Call<Usuario> llamadaMe;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        tvSaludo = findViewById(R.id.tvSaludo);
        tvRol = findViewById(R.id.tvRol);
        cardRevisionPerfiles = findViewById(R.id.cardRevisionPerfiles);
        cardRevisionPerfiles.setVisibility(View.GONE);
        cardAdministrarUsuarios = findViewById(R.id.cardAdministrarUsuarios);
        cardAdministrarUsuarios.setVisibility(View.GONE);
        tvErrorDashboard = findViewById(R.id.tvErrorDashboard);
        progressDashboard = findViewById(R.id.progressDashboard);
        layoutErrorDashboard = findViewById(R.id.layoutErrorDashboard);

        apiService = ApiClient.getClient(this).create(ApiService.class);

        ConstraintLayout cardMiPlanAlimenticio = findViewById(R.id.cardMiPlanAlimenticio);
        ConstraintLayout cardMultimedia = findViewById(R.id.cardMultimedia);
        ConstraintLayout cardMiRutina = findViewById(R.id.cardMiRutina);
        ConstraintLayout cardPlanes = findViewById(R.id.cardPlanes);
        ConstraintLayout cardPerfil = findViewById(R.id.cardPerfil);
        ConstraintLayout cardContacto = findViewById(R.id.cardContacto);
        View btnLogoutTop = findViewById(R.id.btnLogoutTop);
        View btnLogout = findViewById(R.id.btnLogout);
        View btnReintentar = findViewById(R.id.btnReintentar);

        cardMiPlanAlimenticio.setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, MiPlanAlimenticioActivity.class)));

        cardMultimedia.setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, MultimediaActivity.class)));

        cardMiRutina.setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, MiRutinaActivity.class)));

        cardPlanes.setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, PlanesActivity.class)));

        cardPerfil.setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, PerfilActivity.class)));

        cardContacto.setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, ContactoActivity.class)));

        cardRevisionPerfiles.setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, RevisionPerfilesActivity.class)));

        cardAdministrarUsuarios.setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, UsuariosActivity.class)));

        btnReintentar.setOnClickListener(v -> cargarUsuario());

        View.OnClickListener logoutListener = v -> mostrarDialogoCerrarSesion();
        if (btnLogoutTop != null) {
            btnLogoutTop.setOnClickListener(logoutListener);
        }
        if (btnLogout != null) {
            btnLogout.setOnClickListener(logoutListener);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sessionManager.isLoggedIn()) {
            cargarUsuario();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (llamadaMe != null) {
            llamadaMe.cancel();
        }
    }

    private void mostrarDialogoCerrarSesion() {
        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Cerrar sesión")
                .setMessage("¿Estás seguro de que querés salir de tu cuenta?")
                .setPositiveButton("Sí, salir", (dialog, which) -> realizarLogout())
                .setNegativeButton("Cancelar", null)
                .create();
        dialogo.show();
        monitorearActividadEnDialogo(dialogo);
    }

    private void realizarLogout() {
        cancelarTemporizadorSesion();
        progressDashboard.setVisibility(View.VISIBLE);
        apiService.logout().enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                cerrarSesionLocal();
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                cerrarSesionLocal();
            }
        });
    }

    private void cargarUsuario() {
        if (tvRol.getText().toString().isEmpty() || tvRol.getText().toString().equals("Cargando tu perfil…")) {
            mostrarCargando();
        }

        llamadaMe = apiService.me();
        llamadaMe.enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(Call<Usuario> call, Response<Usuario> response) {
                if (isFinishing() || isDestroyed()) return;

                if (response.code() == 401 || (response.code() == 403 && !sessionManager.isLoggedIn())) {
                    volverAlLogin();
                } else if (!response.isSuccessful() || response.body() == null) {
                    mostrarError("No pudimos cargar tus datos (código " + response.code() + ").");
                } else {
                    mostrarUsuario(response.body());
                }
            }

            @Override
            public void onFailure(Call<Usuario> call, Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                mostrarError("No hay conexión con el servidor. Revisá tu internet e intentá de nuevo.");
            }
        });
    }

    private void mostrarCargando() {
        progressDashboard.setVisibility(View.VISIBLE);
        layoutErrorDashboard.setVisibility(View.GONE);
        tvRol.setText("Cargando tu perfil…");
    }

    private void mostrarUsuario(Usuario usuario) {
        progressDashboard.setVisibility(View.GONE);
        layoutErrorDashboard.setVisibility(View.GONE);

        String nombre = usuario.getNombre();
        tvSaludo.setText(nombre == null || nombre.isEmpty() ? "Hola 👋" : "Hola, " + nombre + " 👋");

        String rol = usuario.getRol() != null ? usuario.getRol().getNombreRol() : null;
        tvRol.setText("Rol: " + etiquetaRol(rol));

        boolean esAdmin = rol != null
                && (rol.equalsIgnoreCase("admin") || rol.equalsIgnoreCase("administrador"));
        boolean esNutricionista = rol != null && rol.equalsIgnoreCase("nutricionista");

        cardAdministrarUsuarios.setVisibility(esAdmin ? View.VISIBLE : View.GONE);
        cardRevisionPerfiles.setVisibility((esAdmin || esNutricionista) ? View.VISIBLE : View.GONE);
    }

    private void mostrarError(String mensaje) {
        progressDashboard.setVisibility(View.GONE);
        tvRol.setText("Perfil no disponible");
        tvErrorDashboard.setText(mensaje);
        layoutErrorDashboard.setVisibility(View.VISIBLE);
    }

    private String etiquetaRol(String rol) {
        if (rol == null || rol.isEmpty()) return "sin rol";
        return rol.substring(0, 1).toUpperCase(Locale.getDefault()) + rol.substring(1);
    }
}