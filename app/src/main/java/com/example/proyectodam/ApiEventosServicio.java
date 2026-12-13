package com.example.proyectodam;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;

public interface ApiEventosServicio {
    @GET("eventos.json")
    Call<List<EventoKpop>> obtenerEventos();
}
