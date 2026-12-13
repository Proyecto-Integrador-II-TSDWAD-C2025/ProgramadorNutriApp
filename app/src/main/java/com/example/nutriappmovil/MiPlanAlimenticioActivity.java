package com.example.nutriappmovil;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nutriappmovil.adapter.ComidaPlanAdapter;
import com.example.nutriappmovil.adapter.MenuPlanAlimenticio;
import com.example.nutriappmovil.adapter.SolicitudesEnCurso;
import com.example.nutriappmovil.model.AsignacionPlan;
import com.example.nutriappmovil.model.CompletarComidaRequest;
import com.example.nutriappmovil.model.CompletarComidaResponse;
import com.example.nutriappmovil.model.MiPlanAlimenticioResponse;
import com.example.nutriappmovil.model.PlanComida;
import com.example.nutriappmovil.model.PlanDetalle;
import com.example.nutriappmovil.network.ApiClient;
import com.example.nutriappmovil.network.PlanAlimenticioApiService;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Activity "Mi Plan Alimenticio". Hija de DashboardActivity.
 * Muestra el plan real del usuario (GET /api/mi-plan-alimenticio/)
 * con sus comidas agrupadas por día, y permite marcar cada comida como
 * completada (POST /api/mi-plan-alimenticio/completar-comida/).
 */
public class MiPlanAlimenticioActivity extends BaseSessionActivity {

    private View layoutCargando;
    private View layoutEstado;
    private View layoutPlan;

    private TextView tvEstadoTitulo;
    private TextView tvEstadoMensaje;
    private Button btnEstadoAccion;

    private TextView tvNombrePlan;
    private TextView tvDescripcionPlan;
    private TextView tagCaloriasPlan;
    private TextView tagDuracionPlan;
    private TextView tagOrigenPlan;
    private TextView tvVigenciaPlan;
    private TextView tvMotivoPlan;
    private TextView tvMenuVacio;
    private RecyclerView recyclerComidas;

    private ComidaPlanAdapter adapter;
    private PlanAlimenticioApiService planApiService;
    private Call<MiPlanAlimenticioResponse> llamadaPlan;
    private Call<MiPlanAlimenticioResponse> llamadaSincronizar;

    private final SolicitudesEnCurso comidasEnCurso = new SolicitudesEnCurso();
    private final List<Call<CompletarComidaResponse>> llamadasCompletar = new ArrayList<>();

    private boolean recargarAlVolver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mi_plan_alimenticio);

        inicializarVistas();

        planApiService = ApiClient
                .getClient(this)
                .create(PlanAlimenticioApiService.class);

        adapter = new ComidaPlanAdapter(comidasEnCurso, this::completarComida);
        recyclerComidas.setLayoutManager(new LinearLayoutManager(this));
        recyclerComidas.setAdapter(adapter);

        findViewById(R.id.btnVolverPlanAlimenticio).setOnClickListener(v -> finish());

        cargarPlan();
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        if (recargarAlVolver) {
            recargarAlVolver = false;
            cargarPlan();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (llamadaPlan != null) {
            llamadaPlan.cancel();
        }
        if (llamadaSincronizar != null) {
            llamadaSincronizar.cancel();
        }
        for (Call<CompletarComidaResponse> llamada : llamadasCompletar) {
            llamada.cancel();
        }
        llamadasCompletar.clear();
        comidasEnCurso.limpiar();
    }

    private void inicializarVistas() {
        layoutCargando = findViewById(R.id.layoutCargandoPlan);
        layoutEstado = findViewById(R.id.layoutEstadoPlan);
        layoutPlan = findViewById(R.id.layoutPlan);

        tvEstadoTitulo = findViewById(R.id.tvEstadoTitulo);
        tvEstadoMensaje = findViewById(R.id.tvEstadoMensaje);
        btnEstadoAccion = findViewById(R.id.btnEstadoAccion);

        tvNombrePlan = findViewById(R.id.tvNombrePlan);
        tvDescripcionPlan = findViewById(R.id.tvDescripcionPlan);
        tagCaloriasPlan = findViewById(R.id.tagCaloriasPlan);
        tagDuracionPlan = findViewById(R.id.tagDuracionPlan);
        tagOrigenPlan = findViewById(R.id.tagOrigenPlan);
        tvVigenciaPlan = findViewById(R.id.tvVigenciaPlan);
        tvMotivoPlan = findViewById(R.id.tvMotivoPlan);
        tvMenuVacio = findViewById(R.id.tvMenuVacio);
        recyclerComidas = findViewById(R.id.recyclerComidas);

        ViewCompat.setAccessibilityHeading(findViewById(R.id.tvTituloPlanAlimenticio), true);
        ViewCompat.setAccessibilityHeading(tvEstadoTitulo, true);
        ViewCompat.setAccessibilityHeading(tvNombrePlan, true);
        ViewCompat.setAccessibilityHeading(findViewById(R.id.tvTituloMenu), true);
    }

    private void cargarPlan() {
        if (llamadaPlan != null) {
            llamadaPlan.cancel();
        }

        mostrarCargando();

        llamadaPlan = planApiService.getMiPlan();
        llamadaPlan.enqueue(new Callback<MiPlanAlimenticioResponse>() {
            @Override
            public void onResponse(
                    Call<MiPlanAlimenticioResponse> call,
                    Response<MiPlanAlimenticioResponse> response
            ) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.code() == 401) {
                    volverAlLogin();
                } else if (response.code() == 404) {
                    mostrarSinPerfil();
                } else if (!response.isSuccessful() || response.body() == null) {
                    mostrarError(getString(R.string.plan_alim_error_servidor, response.code()));
                } else {
                    mostrarRespuesta(response.body());
                }
            }

            @Override
            public void onFailure(Call<MiPlanAlimenticioResponse> call, Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                mostrarError(getString(
                        t instanceof IOException
                                ? R.string.plan_alim_error_red
                                : R.string.plan_alim_error_inesperado
                ));
            }
        });
    }

    private void mostrarRespuesta(MiPlanAlimenticioResponse respuesta) {
        AsignacionPlan asignacion = respuesta.getAsignacion();

        if (asignacion == null || asignacion.getPlan() == null) {
            String mensaje = respuesta.getMensaje();
            mostrarEstado(
                    R.string.plan_alim_revision_titulo,
                    estaVacio(mensaje) ? getString(R.string.plan_alim_revision_mensaje) : mensaje,
                    R.string.plan_alim_actualizar,
                    v -> cargarPlan()
            );
            return;
        }

        mostrarPlan(asignacion);
    }

    private void mostrarCargando() {
        layoutCargando.setVisibility(View.VISIBLE);
        layoutEstado.setVisibility(View.GONE);
        layoutPlan.setVisibility(View.GONE);
    }

    private void mostrarPlan(AsignacionPlan asignacion) {
        PlanDetalle plan = asignacion.getPlan();

        layoutCargando.setVisibility(View.GONE);
        layoutEstado.setVisibility(View.GONE);
        layoutPlan.setVisibility(View.VISIBLE);

        tvNombrePlan.setText(plan.getNombrePlan());
        mostrarOEsconder(tvDescripcionPlan, plan.getDescripcion());

        tagCaloriasPlan.setText(getString(
                R.string.plan_alim_calorias_dia,
                MenuPlanAlimenticio.formatearCantidad(plan.getCaloriasObjetivo())
        ));
        tagDuracionPlan.setText(getResources().getQuantityString(
                R.plurals.plan_alim_duracion_dias,
                plan.getDuracionDias(),
                plan.getDuracionDias()
        ));
        tagOrigenPlan.setText(
                "profesional".equals(asignacion.getOrigen())
                        ? R.string.plan_alim_origen_profesional
                        : R.string.plan_alim_origen_orientativo
        );

        mostrarOEsconder(
                tvVigenciaPlan,
                estaVacio(asignacion.getFechaInicio()) || estaVacio(asignacion.getFechaFin())
                        ? null
                        : getString(
                        R.string.plan_alim_vigencia,
                        MenuPlanAlimenticio.formatearFecha(asignacion.getFechaInicio()),
                        MenuPlanAlimenticio.formatearFecha(asignacion.getFechaFin())
                )
        );
        mostrarOEsconder(tvMotivoPlan, asignacion.getMotivo());

        List<Object> items = MenuPlanAlimenticio.agruparPorDia(plan.getComidasPlan());
        adapter.setItems(items);

        boolean sinComidas = items.isEmpty();
        tvMenuVacio.setVisibility(sinComidas ? View.VISIBLE : View.GONE);
        recyclerComidas.setVisibility(sinComidas ? View.GONE : View.VISIBLE);
    }

    private void mostrarSinPerfil() {
        mostrarEstado(
                R.string.plan_alim_sin_perfil_titulo,
                getString(R.string.plan_alim_sin_perfil_mensaje),
                R.string.plan_alim_ir_a_perfil,
                v -> {
                    recargarAlVolver = true;
                    startActivity(new Intent(this, PerfilActivity.class));
                }
        );
    }

    private void mostrarError(String mensaje) {
        mostrarEstado(
                R.string.plan_alim_error_titulo,
                mensaje,
                R.string.plan_alim_reintentar,
                v -> cargarPlan()
        );
    }

    private void mostrarEstado(
            int titulo,
            String mensaje,
            int textoBoton,
            View.OnClickListener accion
    ) {
        layoutCargando.setVisibility(View.GONE);
        layoutPlan.setVisibility(View.GONE);

        tvEstadoTitulo.setText(titulo);
        tvEstadoMensaje.setText(mensaje);
        btnEstadoAccion.setText(textoBoton);
        btnEstadoAccion.setOnClickListener(accion);

        layoutEstado.setVisibility(View.VISIBLE);
    }

    private void completarComida(PlanComida planComida) {
        int idPlanComida = planComida.getIdPlanComida();

        if (!comidasEnCurso.iniciar(idPlanComida)) {
            return;
        }

        boolean estadoAnterior = planComida.isCompletadaHoy();
        String nombre = ComidaPlanAdapter.nombreParaMensajes(
                planComida,
                ComidaPlanAdapter.etiquetaTipo(this, planComida.getTipoComida())
        );

        adapter.actualizarEstado(idPlanComida, !estadoAnterior);

        Call<CompletarComidaResponse> llamada = planApiService.completarComida(
                new CompletarComidaRequest(idPlanComida)
        );
        llamadasCompletar.add(llamada);

        llamada.enqueue(new Callback<CompletarComidaResponse>() {
            @Override
            public void onResponse(
                    Call<CompletarComidaResponse> call,
                    Response<CompletarComidaResponse> response
            ) {
                llamadasCompletar.remove(call);
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                comidasEnCurso.finalizar(idPlanComida);

                if (response.isSuccessful() && response.body() != null) {
                    boolean completada = response.body().isCompletadaHoy();
                    adapter.actualizarEstado(idPlanComida, completada);
                    avisar(getString(
                            completada
                                    ? R.string.plan_alim_confirmacion_marcada
                                    : R.string.plan_alim_confirmacion_desmarcada,
                            nombre
                    ));
                    return;
                }

                adapter.actualizarEstado(idPlanComida, estadoAnterior);

                if (response.code() == 401) {
                    volverAlLogin();
                } else if (response.code() == 400) {
                    avisar(getString(R.string.plan_alim_completar_no_pertenece));
                    cargarPlan();
                } else if (response.code() == 404) {
                    avisar(getString(R.string.plan_alim_completar_sin_plan));
                    cargarPlan();
                } else {
                    avisar(getString(R.string.plan_alim_completar_error_servidor, response.code()));
                    if (response.isSuccessful()) {
                        sincronizarPlan();
                    }
                }
            }

            @Override
            public void onFailure(Call<CompletarComidaResponse> call, Throwable t) {
                llamadasCompletar.remove(call);
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                comidasEnCurso.finalizar(idPlanComida);
                adapter.actualizarEstado(idPlanComida, estadoAnterior);
                avisar(getString(R.string.plan_alim_completar_error_red));

                sincronizarPlan();
            }
        });
    }

    private void sincronizarPlan() {
        if (llamadaSincronizar != null) {
            llamadaSincronizar.cancel();
        }

        llamadaSincronizar = planApiService.getMiPlan();
        llamadaSincronizar.enqueue(new Callback<MiPlanAlimenticioResponse>() {
            @Override
            public void onResponse(
                    Call<MiPlanAlimenticioResponse> call,
                    Response<MiPlanAlimenticioResponse> response
            ) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.code() == 401) {
                    volverAlLogin();
                } else if (response.isSuccessful() && response.body() != null) {
                    mostrarRespuesta(response.body());
                }
            }

            @Override
            public void onFailure(Call<MiPlanAlimenticioResponse> call, Throwable t) {
                // Sin conexión: la pantalla queda como estaba
            }
        });
    }

    private void avisar(String mensaje) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }

    private static void mostrarOEsconder(TextView vista, String texto) {
        if (estaVacio(texto)) {
            vista.setVisibility(View.GONE);
        } else {
            vista.setText(texto);
            vista.setVisibility(View.VISIBLE);
        }
    }

    private static boolean estaVacio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }
}