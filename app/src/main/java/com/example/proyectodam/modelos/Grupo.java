package com.example.proyectodam.modelos;

import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

public class Grupo {

    private int grupoID;

    private String nombre;
    private int letras_logo;
    private int imagen_grupo;
    private List<String> categoria;

    private LocalDate fecha_debut;

    private String agencia;

    public Grupo(String nombre, int letras_logo, List<String> categoria, int imagen_grupo) {
        this.nombre = nombre;
        this.letras_logo = letras_logo;
        this.categoria = (categoria != null) ? categoria : new ArrayList<>();
        this.imagen_grupo = imagen_grupo;
    }

    public Grupo(int grupoID, String nombre, int letras_logo, List<String> categoria, int imagen_grupo, LocalDate fecha_debut, String agencia) {
        this.grupoID = grupoID;
        this.nombre = nombre;
        this.letras_logo = letras_logo;
        this.categoria = categoria;
        this.imagen_grupo = imagen_grupo;
        this.fecha_debut = fecha_debut;
        this.agencia = agencia;
    }

    public int getGrupoID() {
        return grupoID;
    }

    public void setGrupoID(int grupoID) {
        this.grupoID = grupoID;
    }

    public String getAgencia() {
        return agencia;
    }

    public void setAgencia(String agencia) {
        this.agencia = agencia;
    }

    public LocalDate getFecha_debut() {
        return fecha_debut;
    }

    public void setFecha_debut(LocalDate fecha_debut) {
        this.fecha_debut = fecha_debut;
    }

    public List<String> getCategoria() {
        return categoria;
    }

    public void setCategoria(List<String> categoria) {
        this.categoria = categoria;
    }

    public int getImagen_grupo() {
        return imagen_grupo;
    }

    public void setImagen_grupo(int imagen_grupo) {
        this.imagen_grupo = imagen_grupo;
    }

    public int getLetras_logo() {
        return letras_logo;
    }

    public void setLetras_logo(int letras_logo) {
        this.letras_logo = letras_logo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    @Override
    public String toString() {
        return "Grupo{" +
                "grupoID=" + grupoID +
                ", nombre='" + nombre + '\'' +
                ", letras_logo=" + letras_logo +
                ", imagen_grupo=" + imagen_grupo +
                ", categoria=" + categoria +
                ", fecha_debut=" + fecha_debut +
                ", agencia='" + agencia + '\'' +
                '}';
    }
}
