package com.example.proyectodam;

public class EventoKpop {
    private int id;
    private String grupo;
    private String titulo;
    private String ciudad;
    private String fecha;
    private double latitud;
    private double longitud;

    public int getId() {
        return id;
    }

    public double getLongitud() {
        return longitud;
    }

    public String getFecha() {
        return fecha;
    }

    public double getLatitud() {
        return latitud;
    }

    public String getCiudad() {
        return ciudad;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getGrupo() {
        return grupo;
    }
}
