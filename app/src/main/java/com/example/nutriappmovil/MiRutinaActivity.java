package com.example.nutriappmovil;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nutriappmovil.adapter.EjercicioAdapter;
import com.example.nutriappmovil.model.Asignacion;
import com.example.nutriappmovil.model.CompletarEjercicioRequest;
import com.example.nutriappmovil.model.CompletarEjercicioResponse;
import com.example.nutriappmovil.model.Ejercicio;
import com.example.nutriappmovil.model.MiRutinaResponse;
import com.example.nutriappmovil.model.Rutina;
import com.example.nutriappmovil.network.ApiClient;
import com.example.nutriappmovil.network.RutinaApiService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Activity "Mi Rutina".
 * Conecta con el backend via RutinaApiService.
 * Maneja estados: carga, sin perfil (404), sin asignacion, revision, error.
 * Optimistic UI al completar ejercicios con rollback si falla la API.
 */
public class MiRutinaActivity extends BaseSessionActivity {

    private View bannerRevision;
    private TextView tvBannerRevision;
    private View layoutInfoRutina;
    private View layoutEmpty;
    private TextView tvEmptyTitle;
    private TextView tvEmptySubtitle;
    private Button btnCompletarPerfil;
    private TextView tvNombreRutina;
    private TextView tvDescripcionRutina;
    private TextView tagNivel;
    private TextView tagObjetivo;
    private TextView tagDuracion;
    private RecyclerView recyclerEjercicios;
    private EjercicioAdapter adapter;
    private Button btnVolver;
    private View layoutLoading;

    private RutinaApiService rutinaApiService;
    private Call<MiRutinaResponse> llamadaRutina;
    private boolean recargarAlVolver;
    private final Set<Integer> completandoIds = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mi_rutina);

        rutinaApiService = ApiClient.getClient(this).create(RutinaApiService.class);

        initViews();
        setupRecyclerView();
        setupListeners();
        setupAccessibilityIds();

        cargarRutina();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (recargarAlVolver && !isFinishing() && !isDestroyed()) {
            recargarAlVolver = false;
            cargarRutina();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (llamadaRutina != null) {
            llamadaRutina.cancel();
        }
    }

    private void initViews() {
        bannerRevision = findViewById(R.id.bannerRevision);
        tvBannerRevision = findViewById(R.id.tvBannerRevision);
        layoutInfoRutina = findViewById(R.id.layoutInfoRutina);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle);
        tvEmptySubtitle = findViewById(R.id.tvEmptySubtitle);
        btnCompletarPerfil = findViewById(R.id.btnCompletarPerfilRutina);
        tvNombreRutina = findViewById(R.id.tvNombreRutina);
        tvDescripcionRutina = findViewById(R.id.tvDescripcionRutina);
        tagNivel = findViewById(R.id.tagNivel);
        tagObjetivo = findViewById(R.id.tagObjetivo);
        tagDuracion = findViewById(R.id.tagDuracion);
        recyclerEjercicios = findViewById(R.id.recyclerEjercicios);
        btnVolver = findViewById(R.id.btnVolver);
        layoutLoading = findViewById(R.id.layoutLoading);
    }

    private void setupRecyclerView() {
        recyclerEjercicios.setLayoutManager(new LinearLayoutManager(this));
        adapter = new EjercicioAdapter();
        adapter.setOnEjercicioClickListener((ejercicio, position) -> {
            onEjercicioClicked(ejercicio, position);
        });
        recyclerEjercicios.setAdapter(adapter);
    }

    private void setupListeners() {
        btnVolver.setOnClickListener(v -> finish());
    }

    private void setupAccessibilityIds() {
        bannerRevision.setContentDescription("bannerRevision");
        layoutEmpty.setContentDescription("layoutEmpty");
        btnVolver.setContentDescription("btnVolver");
    }

    private void cargarRutina() {
        mostrarCargando(true);

        if (llamadaRutina != null) {
            llamadaRutina.cancel();
        }

        llamadaRutina = rutinaApiService.getMiRutina();
        llamadaRutina.enqueue(new Callback<MiRutinaResponse>() {
            @Override
            public void onResponse(Call<MiRutinaResponse> call, Response<MiRutinaResponse> response) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                mostrarCargando(false);
                if (response.code() == 401) {
                    volverAlLogin();
                } else if (response.code() == 404) {
                    mostrarSinPerfil();
                } else if (response.isSuccessful() && response.body() != null) {
                    renderizarEstado(response.body());
                } else {
                    mostrarEstadoError(
                            "No se pudo cargar tu rutina",
                            "Hubo un problema al consultar el servidor. Intentá nuevamente."
                    );
                }
            }

            @Override
            public void onFailure(Call<MiRutinaResponse> call, Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                mostrarCargando(false);
                mostrarEstadoError(
                        "Error de conexión",
                        "Verificá tu conexión a internet e intentá nuevamente."
                );
            }
        });
    }

    private void mostrarCargando(boolean cargando) {
        if (layoutLoading != null) {
            layoutLoading.setVisibility(cargando ? View.VISIBLE : View.GONE);
        }
        if (cargando) {
            layoutInfoRutina.setVisibility(View.GONE);
            recyclerEjercicios.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.GONE);
            bannerRevision.setVisibility(View.GONE);
        }
    }

    private void renderizarEstado(MiRutinaResponse response) {
        if (response == null) {
            mostrarVacio(false);
            return;
        }

        boolean requiereRevision = response.isRequiereRevision();
        if (requiereRevision) {
            bannerRevision.setVisibility(View.VISIBLE);
            tvBannerRevision.setText(response.getMensaje() != null
                    ? response.getMensaje()
                    : "Tu rutina está en revisión");
        } else {
            bannerRevision.setVisibility(View.GONE);
        }

        Asignacion asignacion = response.getAsignacion();
        if (asignacion == null || asignacion.getRutina() == null) {
            mostrarVacio(requiereRevision);
            return;
        }

        mostrarRutina(asignacion.getRutina());
    }

    private void mostrarSinPerfil() {
        layoutInfoRutina.setVisibility(View.GONE);
        recyclerEjercicios.setVisibility(View.GONE);
        bannerRevision.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.VISIBLE);

        tvEmptyTitle.setText("Primero completá tu perfil");
        tvEmptySubtitle.setText("Necesitamos tus datos y tu objetivo para sugerirte una rutina de entrenamiento.");
        btnCompletarPerfil.setText("Completar mi perfil");
        btnCompletarPerfil.setVisibility(View.VISIBLE);
        btnCompletarPerfil.setOnClickListener(v -> {
            recargarAlVolver = true;
            startActivity(new Intent(MiRutinaActivity.this, PerfilActivity.class));
        });
    }

    private void mostrarEstadoError(String titulo, String mensaje) {
        layoutInfoRutina.setVisibility(View.GONE);
        recyclerEjercicios.setVisibility(View.GONE);
        bannerRevision.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.VISIBLE);

        tvEmptyTitle.setText(titulo);
        tvEmptySubtitle.setText(mensaje);
        btnCompletarPerfil.setText("Reintentar");
        btnCompletarPerfil.setVisibility(View.VISIBLE);
        btnCompletarPerfil.setOnClickListener(v -> cargarRutina());
    }

    private void mostrarVacio(boolean mantenerBannerRevision) {
        layoutInfoRutina.setVisibility(View.GONE);
        recyclerEjercicios.setVisibility(View.GONE);
        if (!mantenerBannerRevision) {
            bannerRevision.setVisibility(View.GONE);
        }
        layoutEmpty.setVisibility(View.VISIBLE);

        tvEmptyTitle.setText("Todavía no tenés una rutina asignada");
        tvEmptySubtitle.setText("Cuando el equipo nutricional te asigne una rutina, la vas a ver acá.");
        btnCompletarPerfil.setVisibility(View.GONE);
    }

    private void mostrarRutina(Rutina rutina) {
        layoutEmpty.setVisibility(View.GONE);
        layoutInfoRutina.setVisibility(View.VISIBLE);
        recyclerEjercicios.setVisibility(View.VISIBLE);

        tvNombreRutina.setText(rutina.getNombre());
        tvDescripcionRutina.setText(rutina.getDescripcion());
        tagNivel.setText(capitalize(rutina.getNivel()));
        tagObjetivo.setText(formatearObjetivo(rutina.getObjetivo()));
        tagDuracion.setText(rutina.getDuracionSemanas() + " semanas");

        List<Object> itemsPlanos = construirListaPlana(rutina.getEjercicios());
        adapter.setItems(itemsPlanos);
    }

    private void onEjercicioClicked(Ejercicio ejercicio, int position) {
        if (completandoIds.contains(ejercicio.getIdEjercicio())) {
            return;
        }

        completandoIds.add(ejercicio.getIdEjercicio());

        boolean estadoPrevio = ejercicio.isCompletadoHoy();
        ejercicio.setCompletadoHoy(!estadoPrevio);
        adapter.updateItem(position, ejercicio);

        rutinaApiService.completarEjercicio(
                new CompletarEjercicioRequest(ejercicio.getIdEjercicio())
        ).enqueue(new Callback<CompletarEjercicioResponse>() {
            @Override
            public void onResponse(Call<CompletarEjercicioResponse> call,
                                   Response<CompletarEjercicioResponse> response) {
                completandoIds.remove(ejercicio.getIdEjercicio());
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (response.code() == 401) {
                    volverAlLogin();
                } else if (response.isSuccessful() && response.body() != null) {
                    ejercicio.setCompletadoHoy(response.body().isCompletadoHoy());
                    adapter.updateItem(position, ejercicio);
                } else {
                    revertirEstado(ejercicio, position, estadoPrevio);
                    mostrarError("No se pudo guardar el ejercicio. Intentá de nuevo.");
                }
            }

            @Override
            public void onFailure(Call<CompletarEjercicioResponse> call, Throwable t) {
                completandoIds.remove(ejercicio.getIdEjercicio());
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                revertirEstado(ejercicio, position, estadoPrevio);
                mostrarError("Error de conexión. Se revirtió el cambio.");
            }
        });
    }

    private void revertirEstado(Ejercicio ejercicio, int position, boolean estadoPrevio) {
        ejercicio.setCompletadoHoy(estadoPrevio);
        adapter.updateItem(position, ejercicio);
    }

    private void mostrarError(String mensaje) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }

    private List<Object> construirListaPlana(List<Ejercicio> ejercicios) {
        List<Object> plana = new ArrayList<>();
        if (ejercicios == null || ejercicios.isEmpty()) {
            return plana;
        }

        List<Ejercicio> ordenados = new ArrayList<>(ejercicios);
        Collections.sort(ordenados, new Comparator<Ejercicio>() {
            @Override
            public int compare(Ejercicio e1, Ejercicio e2) {
                if (e1.getDia() != e2.getDia()) {
                    return Integer.compare(e1.getDia(), e2.getDia());
                }
                return Integer.compare(e1.getOrden(), e2.getOrden());
            }
        });

        Map<Integer, List<Ejercicio>> porDia = new LinkedHashMap<>();
        for (Ejercicio e : ordenados) {
            if (!porDia.containsKey(e.getDia())) {
                porDia.put(e.getDia(), new ArrayList<>());
            }
            porDia.get(e.getDia()).add(e);
        }

        for (Map.Entry<Integer, List<Ejercicio>> entry : porDia.entrySet()) {
            plana.add("Día " + entry.getKey());
            plana.addAll(entry.getValue());
        }

        return plana;
    }

    private String capitalize(String texto) {
        if (texto == null || texto.isEmpty()) return texto;
        return texto.substring(0, 1).toUpperCase() + texto.substring(1);
    }

    private String formatearObjetivo(String objetivo) {
        if (objetivo == null) return "";
        switch (objetivo) {
            case "aumentar_masa":
                return "Aumentar masa";
            case "bajar_grasa":
            case "perder_grasa":
                return "Bajar grasa";
            case "mantener_peso":
            case "mantener":
                return "Mantener peso";
            case "mejorar_habitos":
                return "Mejorar hábitos";
            default:
                return capitalize(objetivo.replace("_", " "));
        }
    }
}