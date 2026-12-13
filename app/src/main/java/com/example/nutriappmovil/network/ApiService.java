package com.example.nutriappmovil.network;

import com.example.nutriappmovil.model.AsignarRevisionRequest;
import com.example.nutriappmovil.model.ContactoRequest;
import com.example.nutriappmovil.model.CrearNutricionistaRequest;
import com.example.nutriappmovil.model.EditarUsuarioRequest;
import com.example.nutriappmovil.model.LoginRequest;
import com.example.nutriappmovil.model.LoginResponse;
import com.example.nutriappmovil.model.RegisterRequest;
import com.example.nutriappmovil.model.RevisionPerfilesResponse;
import com.example.nutriappmovil.model.Usuario;
import com.example.nutriappmovil.model.UsuariosResponse;
import com.google.gson.JsonElement;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface ApiService {

    @POST("contacto/")
    Call<Void> enviarContacto(@Body ContactoRequest request);

    @POST("login/")
    Call<LoginResponse> login(@Body LoginRequest request);

    @GET("me/")
    Call<Usuario> me();

    @POST("logout/")
    Call<Void> logout();

    @POST("register/")
    Call<Usuario> register(@Body RegisterRequest request);

    // Listar roles disponibles
    @GET("roles/")
    Call<JsonElement> listarRoles();

    // Listar usuarios
    @GET("usuarios/")
    Call<UsuariosResponse> listarUsuarios();

    // Crear cuenta con rol nutricionista (solo administrador)
    @POST("usuarios/crear-nutricionista/")
    Call<Usuario> crearNutricionista(@Body CrearNutricionistaRequest request);

    // Consultar un usuario por ID
    @GET("usuarios/{id}/")
    Call<Usuario> consultarUsuario(@Path("id") int id);

    // Editar un usuario
    @PUT("usuarios/{id}/")
    Call<Void> editarUsuario(
            @Path("id") int id,
            @Body EditarUsuarioRequest request
    );

    // Eliminar un usuario
    @DELETE("usuarios/{id}/")
    Call<Void> eliminarUsuario(@Path("id") int id);

    // Revisión profesional de perfiles (nutricionista / administrador)
    @GET("perfiles-revision/")
    Call<RevisionPerfilesResponse> listarPerfilesRevision();

    @POST("perfiles-revision/{usuarioId}/asignar/")
    Call<Void> asignarRevisionProfesional(
            @Path("usuarioId") int usuarioId,
            @Body AsignarRevisionRequest request
    );
}