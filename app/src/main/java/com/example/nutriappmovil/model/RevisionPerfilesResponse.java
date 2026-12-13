package com.example.nutriappmovil.model;

import java.util.List;

public class RevisionPerfilesResponse {

    private List<PerfilRevisionItem> perfiles;
    private List<PlanOption> planes;
    private List<RutinaOption> rutinas;

    public List<PerfilRevisionItem> getPerfiles() {
        return perfiles;
    }

    public List<PlanOption> getPlanes() {
        return planes;
    }

    public List<RutinaOption> getRutinas() {
        return rutinas;
    }

    public static class PerfilRevisionItem {
        private int id_usuario;
        private String nombre_completo;
        private String email;
        private int edad;
        private String sexo;
        private String peso_actual;
        private String peso_objetivo;
        private int altura_cm;
        private String objetivo;
        private String actividad;
        private String preferencia;
        private int dias_entrenamiento;
        private String limitaciones;
        private String consideraciones_alimentarias;
        private boolean requiere_revision_rutina;
        private String mensaje_revision_rutina;
        private boolean requiere_revision_plan;
        private String mensaje_revision_plan;
        private Integer plan_asignado_id;
        private String plan_asignado_nombre;
        private Integer rutina_asignada_id;
        private String rutina_asignada_nombre;
        private boolean pendiente;

        public int getIdUsuario() { return id_usuario; }
        public String getNombreCompleto() { return nombre_completo; }
        public String getEmail() { return email; }
        public int getEdad() { return edad; }
        public String getSexo() { return sexo; }
        public String getPesoActual() { return peso_actual; }
        public String getPesoObjetivo() { return peso_objetivo; }
        public int getAlturaCm() { return altura_cm; }
        public String getObjetivo() { return objetivo; }
        public String getActividad() { return actividad; }
        public String getPreferencia() { return preferencia; }
        public int getDiasEntrenamiento() { return dias_entrenamiento; }
        public String getLimitaciones() { return limitaciones; }
        public String getConsideracionesAlimentarias() { return consideraciones_alimentarias; }
        public boolean isRequiereRevisionRutina() { return requiere_revision_rutina; }
        public String getMensajeRevisionRutina() { return mensaje_revision_rutina; }
        public boolean isRequiereRevisionPlan() { return requiere_revision_plan; }
        public String getMensajeRevisionPlan() { return mensaje_revision_plan; }
        public Integer getPlanAsignadoId() { return plan_asignado_id; }
        public String getPlanAsignadoNombre() { return plan_asignado_nombre; }
        public Integer getRutinaAsignadaId() { return rutina_asignada_id; }
        public String getRutinaAsignadaNombre() { return rutina_asignada_nombre; }
        public boolean isPendiente() { return pendiente; }
    }

    public static class PlanOption {
        private int id_plan;
        private String nombre_plan;
        private String calorias_objetivo;
        private int duracion_dias;

        public int getIdPlan() { return id_plan; }
        public String getNombrePlan() { return nombre_plan; }
        public String getCaloriasObjetivo() { return calorias_objetivo; }
        public int getDuracionDias() { return duracion_dias; }
    }

    public static class RutinaOption {
        private int id_rutina;
        private String nombre;
        private String nivel;
        private int dias_por_semana;

        public int getIdRutina() { return id_rutina; }
        public String getNombre() { return nombre; }
        public String getNivel() { return nivel; }
        public int getDiasPorSemana() { return dias_por_semana; }
    }
}