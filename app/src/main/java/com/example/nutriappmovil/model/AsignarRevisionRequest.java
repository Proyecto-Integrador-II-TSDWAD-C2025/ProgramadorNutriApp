package com.example.nutriappmovil.model;

public class AsignarRevisionRequest {

    private final Integer id_plan;
    private final Integer id_rutina;
    private final String motivo;

    public AsignarRevisionRequest(Integer idPlan, Integer idRutina, String motivo) {
        this.id_plan = idPlan;
        this.id_rutina = idRutina;
        this.motivo = motivo;
    }

    public Integer getIdPlan() {
        return id_plan;
    }

    public Integer getIdRutina() {
        return id_rutina;
    }

    public String getMotivo() {
        return motivo;
    }
}