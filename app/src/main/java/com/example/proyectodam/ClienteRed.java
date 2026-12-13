package com.example.proyectodam;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ClienteRed {
    private static final String url = "https://alejandratrinidad.github.io/kpop-eventos-api/";
    private static Retrofit retrofit;

    public static Retrofit getInstancia() {
        if(retrofit == null) {
            retrofit = new Retrofit.Builder().baseUrl(url).addConverterFactory(GsonConverterFactory.create()).build();
        }
        return retrofit;
    }

}
