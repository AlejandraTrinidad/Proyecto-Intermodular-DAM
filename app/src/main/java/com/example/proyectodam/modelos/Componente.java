package com.example.proyectodam.modelos;

import java.time.LocalDate;

public class Componente {
    private int componente_id;
    private int grupo_id;
    private String nombre;
    private String rol;
    private LocalDate fecha_nacimiento;

    public Componente(int componente_id, LocalDate fecha_nacimiento, String rol, String nombre, int grupo_id) {
        this.componente_id = componente_id;
        this.fecha_nacimiento = fecha_nacimiento;
        this.rol = rol;
        this.nombre = nombre;
        this.grupo_id = grupo_id;
    }

    public int getComponente_id() {
        return componente_id;
    }

    public void setComponente_id(int componente_id) {
        this.componente_id = componente_id;
    }

    public LocalDate getFecha_nacimiento() {
        return fecha_nacimiento;
    }

    public void setFecha_nacimiento(LocalDate fecha_nacimiento) {
        this.fecha_nacimiento = fecha_nacimiento;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getGrupo_id() {
        return grupo_id;
    }

    public void setGrupo_id(int grupo_id) {
        this.grupo_id = grupo_id;
    }

    @Override
    public String toString() {
        return "Componente{" +
                "componente_id=" + componente_id +
                ", grupo_id=" + grupo_id +
                ", nombre='" + nombre + '\'' +
                ", rol='" + rol + '\'' +
                ", fecha_nacimiento=" + fecha_nacimiento +
                '}';
    }
}
