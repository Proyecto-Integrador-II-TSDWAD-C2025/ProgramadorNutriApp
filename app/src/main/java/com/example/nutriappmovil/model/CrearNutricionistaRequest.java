package com.example.nutriappmovil.model;

public class CrearNutricionistaRequest {

    private final String nombre;
    private final String apellido;
    private final String email;
    private final String contrasena;

    public CrearNutricionistaRequest(String nombre, String apellido, String email, String contrasena) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.contrasena = contrasena;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public String getEmail() {
        return email;
    }

    public String getContrasena() {
        return contrasena;
    }
}