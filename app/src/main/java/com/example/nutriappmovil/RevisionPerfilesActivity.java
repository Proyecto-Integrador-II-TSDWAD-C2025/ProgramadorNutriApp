package com.example.nutriappmovil;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.nutriappmovil.model.AsignarRevisionRequest;
import com.example.nutriappmovil.model.RevisionPerfilesResponse;
import com.example.nutriappmovil.model.RevisionPerfilesResponse.PerfilRevisionItem;
import com.example.nutriappmovil.model.RevisionPerfilesResponse.PlanOption;
import com.example.nutriappmovil.model.RevisionPerfilesResponse.RutinaOption;
import com.example.nutriappmovil.network.ApiClient;
import com.example.nutriappmovil.network.ApiService;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RevisionPerfilesActivity extends BaseSessionActivity {

    private ListView listaPerfiles;
    private ProgressBar progressRevision;
    private TextView tvMensajeRevision;

    private ArrayAdapter<String> adapter;
    private final List<String> textosPerfiles = new ArrayList<>();
    private final List<PerfilRevisionItem> perfilesCargados = new ArrayList<>();
    private final List<PlanOption> planesDisponibles = new ArrayList<>();
    private final List<RutinaOption> rutinasDisponibles = new ArrayList<>();

    private ApiService apiService;
    private Call<RevisionPerfilesResponse> llamadaListado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_revision_perfiles);

        listaPerfiles = findViewById(R.id.listaPerfilesRevision);
        progressRevision = findViewById(R.id.progressRevision);
        tvMensajeRevision = findViewById(R.id.tvMensajeRevision);

        findViewById(R.id.btnVolverRevision).setOnClickListener(v -> finish());

        apiService = ApiClient.getClient(this).create(ApiService.class);

        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                textosPerfiles
        );
        listaPerfiles.setAdapter(adapter);

        listaPerfiles.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < perfilesCargados.size()) {
                mostrarDialogoRevision(perfilesCargados.get(position));
            }
        });

        cargarPerfilesRevision();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (llamadaListado != null) {
            llamadaListado.cancel();
        }
    }

    private void cargarPerfilesRevision() {
        progressRevision.setVisibility(View.VISIBLE);
        tvMensajeRevision.setVisibility(View.GONE);

        llamadaListado = apiService.listarPerfilesRevision();
        llamadaListado.enqueue(new Callback<RevisionPerfilesResponse>() {
            @Override
            public void onResponse(
                    Call<RevisionPerfilesResponse> call,
                    Response<RevisionPerfilesResponse> response
            ) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }

                progressRevision.setVisibility(View.GONE);

                if (response.code() == 401) {
                    volverAlLogin();
                    return;
                }

                if (response.code() == 403) {
                    tvMensajeRevision.setText(
                            "No tenés permisos de nutricionista o administrador para revisar perfiles (error 403)."
                    );
                    tvMensajeRevision.setVisibility(View.VISIBLE);
                    return;
                }

                if (response.isSuccessful() && response.body() != null) {
                    RevisionPerfilesResponse data = response.body();

                    perfilesCargados.clear();
                    textosPerfiles.clear();
                    planesDisponibles.clear();
                    rutinasDisponibles.clear();

                    if (data.getPlanes() != null) {
                        planesDisponibles.addAll(data.getPlanes());
                    }
                    if (data.getRutinas() != null) {
                        rutinasDisponibles.addAll(data.getRutinas());
                    }

                    if (data.getPerfiles() != null) {
                        for (PerfilRevisionItem item : data.getPerfiles()) {
                            perfilesCargados.add(item);
                            textosPerfiles.add(formatearResumenItem(item));
                        }
                    }

                    adapter.notifyDataSetChanged();

                    if (perfilesCargados.isEmpty()) {
                        tvMensajeRevision.setText("No hay perfiles que requieran revisión profesional en este momento.");
                        tvMensajeRevision.setVisibility(View.VISIBLE);
                    }
                } else {
                    tvMensajeRevision.setText("No se pudieron cargar los perfiles (código " + response.code() + ").");
                    tvMensajeRevision.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onFailure(Call<RevisionPerfilesResponse> call, Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }
                progressRevision.setVisibility(View.GONE);
                tvMensajeRevision.setText("Error de conexión: " + t.getMessage());
                tvMensajeRevision.setVisibility(View.VISIBLE);
            }
        });
    }

    private String formatearResumenItem(PerfilRevisionItem item) {
        String estado = item.isPendiente() ? "[Pendiente]" : "[Revisado]";
        StringBuilder sb = new StringBuilder();
        sb.append(item.getNombreCompleto()).append(" ").append(estado).append("\n");
        sb.append(item.getEmail()).append(" • ").append(item.getEdad()).append(" años");

        List<String> motivos = new ArrayList<>();
        if (item.getEdad() < 18) {
            motivos.add("Menor de edad");
        }
        if (item.getLimitaciones() != null && !item.getLimitaciones().trim().isEmpty()) {
            motivos.add("Limitaciones físicas");
        }
        if (item.getConsideracionesAlimentarias() != null
                && !item.getConsideracionesAlimentarias().trim().isEmpty()) {
            motivos.add("Consideraciones alimentarias");
        }

        if (!motivos.isEmpty()) {
            sb.append("\nMotivo: ");
            for (int i = 0; i < motivos.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(motivos.get(i));
            }
        }
        return sb.toString();
    }

    private void mostrarDialogoRevision(PerfilRevisionItem item) {
        int margen = (int) (20 * getResources().getDisplayMetrics().density);

        LinearLayout contenedor = new LinearLayout(this);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        contenedor.setPadding(margen, margen / 2, margen, 0);

        StringBuilder detalle = new StringBuilder();
        detalle.append("Email: ").append(item.getEmail()).append("\n");
        detalle.append("Datos: ").append(item.getSexo())
                .append(", ").append(item.getEdad()).append(" años, ")
                .append(item.getAlturaCm()).append(" cm\n");
        detalle.append("Peso: ").append(item.getPesoActual())
                .append(" kg → Objetivo: ").append(item.getPesoObjetivo()).append(" kg\n");
        detalle.append("Objetivo: ").append(item.getObjetivo()).append("\n");
        detalle.append("Actividad: ").append(item.getActividad())
                .append(" (").append(item.getDiasEntrenamiento()).append(" días/sem)\n");
        detalle.append("Preferencia: ").append(item.getPreferencia()).append("\n");

        if (item.getLimitaciones() != null && !item.getLimitaciones().trim().isEmpty()) {
            detalle.append("\nLimitaciones físicas:\n").append(item.getLimitaciones().trim()).append("\n");
        }
        if (item.getConsideracionesAlimentarias() != null
                && !item.getConsideracionesAlimentarias().trim().isEmpty()) {
            detalle.append("\nConsideraciones alimentarias:\n")
                    .append(item.getConsideracionesAlimentarias().trim()).append("\n");
        }

        if (item.getPlanAsignadoNombre() != null || item.getRutinaAsignadaNombre() != null) {
            detalle.append("\nAsignación profesional actual:\n");
            if (item.getPlanAsignadoNombre() != null) {
                detalle.append("• Plan: ").append(item.getPlanAsignadoNombre()).append("\n");
            }
            if (item.getRutinaAsignadaNombre() != null) {
                detalle.append("• Rutina: ").append(item.getRutinaAsignadaNombre()).append("\n");
            }
        }

        TextView tvDetalle = new TextView(this);
        tvDetalle.setText(detalle.toString().trim());
        tvDetalle.setPadding(0, 0, 0, margen / 2);
        contenedor.addView(tvDetalle);

        // Selector de Plan alimenticio
        TextView tvLabelPlan = new TextView(this);
        tvLabelPlan.setText("Asignar Plan alimenticio:");
        tvLabelPlan.setPadding(0, margen / 3, 0, 4);
        contenedor.addView(tvLabelPlan);

        Spinner spinnerPlan = new Spinner(this);
        List<String> labelsPlan = new ArrayList<>();
        labelsPlan.add("— No cambiar / Sin asignar —");
        int selPlan = 0;
        for (int i = 0; i < planesDisponibles.size(); i++) {
            PlanOption p = planesDisponibles.get(i);
            labelsPlan.add(p.getNombrePlan() + " (" + p.getCaloriasObjetivo() + " kcal)");
            if (item.getPlanAsignadoId() != null && item.getPlanAsignadoId() == p.getIdPlan()) {
                selPlan = i + 1;
            }
        }
        ArrayAdapter<String> planAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                labelsPlan
        );
        planAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPlan.setAdapter(planAdapter);
        spinnerPlan.setSelection(selPlan);
        contenedor.addView(spinnerPlan);

        // Selector de Rutina
        TextView tvLabelRutina = new TextView(this);
        tvLabelRutina.setText("Asignar Rutina:");
        tvLabelRutina.setPadding(0, margen / 2, 0, 4);
        contenedor.addView(tvLabelRutina);

        Spinner spinnerRutina = new Spinner(this);
        List<String> labelsRutina = new ArrayList<>();
        labelsRutina.add("— No cambiar / Sin asignar —");
        int selRutina = 0;
        for (int i = 0; i < rutinasDisponibles.size(); i++) {
            RutinaOption r = rutinasDisponibles.get(i);
            labelsRutina.add(r.getNombre() + " (" + r.getNivel() + ", " + r.getDiasPorSemana() + "d)");
            if (item.getRutinaAsignadaId() != null && item.getRutinaAsignadaId() == r.getIdRutina()) {
                selRutina = i + 1;
            }
        }
        ArrayAdapter<String> rutinaAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                labelsRutina
        );
        rutinaAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRutina.setAdapter(rutinaAdapter);
        spinnerRutina.setSelection(selRutina);
        contenedor.addView(spinnerRutina);

        // Nota / motivo del profesional
        EditText inputMotivo = new EditText(this);
        inputMotivo.setHint("Observación del nutricionista (opcional)");
        inputMotivo.setPadding(0, margen / 2, 0, margen / 3);
        contenedor.addView(inputMotivo);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(contenedor);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Revisar: " + item.getNombreCompleto())
                .setView(scroll)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar asignación", null)
                .create();

        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    int posPlan = spinnerPlan.getSelectedItemPosition();
                    int posRutina = spinnerRutina.getSelectedItemPosition();

                    Integer idPlan = (posPlan > 0 && posPlan <= planesDisponibles.size())
                            ? planesDisponibles.get(posPlan - 1).getIdPlan()
                            : null;
                    Integer idRutina = (posRutina > 0 && posRutina <= rutinasDisponibles.size())
                            ? rutinasDisponibles.get(posRutina - 1).getIdRutina()
                            : null;

                    if (idPlan == null && idRutina == null) {
                        Toast.makeText(
                                RevisionPerfilesActivity.this,
                                "Seleccioná al menos un plan o una rutina para asignar.",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    String motivo = inputMotivo.getText().toString().trim();
                    AsignarRevisionRequest request = new AsignarRevisionRequest(idPlan, idRutina, motivo);

                    dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);

                    apiService.asignarRevisionProfesional(item.getIdUsuario(), request)
                            .enqueue(new Callback<Void>() {
                                @Override
                                public void onResponse(Call<Void> call, Response<Void> response) {
                                    if (isFinishing() || isDestroyed()) {
                                        return;
                                    }
                                    if (response.code() == 401) {
                                        dialogo.dismiss();
                                        volverAlLogin();
                                        return;
                                    }
                                    if (response.isSuccessful()) {
                                        Toast.makeText(
                                                RevisionPerfilesActivity.this,
                                                "Asignación profesional guardada",
                                                Toast.LENGTH_SHORT
                                        ).show();
                                        dialogo.dismiss();
                                        cargarPerfilesRevision();
                                    } else {
                                        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                        Toast.makeText(
                                                RevisionPerfilesActivity.this,
                                                "No se pudo guardar (código " + response.code() + ").",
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
                                            RevisionPerfilesActivity.this,
                                            "Error de conexión: " + t.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            });
                }));

        dialogo.show();
        monitorearActividadEnDialogo(dialogo, inputMotivo);
    }
}