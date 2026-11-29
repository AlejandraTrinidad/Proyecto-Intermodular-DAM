package com.example.proyectodam.modelos;

public class Usuario {
    private int usuario_id;
    private String nombre;
    private String contrasena;
    private int puntos;

    public Usuario() {
    }

    public Usuario(int usuario_id, String nombre, String contrasena, int puntos) {
        this.usuario_id = usuario_id;
        this.nombre = nombre;
        this.contrasena = contrasena;
        this.puntos = puntos;
    }

    public int getUsuario_id() {
        return usuario_id;
    }

    public void setUsuario_id(int usuario_id) {
        this.usuario_id = usuario_id;
    }

    public int getPuntos() {
        return puntos;
    }

    public void setPuntos(int puntos) {
        this.puntos = puntos;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    @Override
    public String toString() {
        return "usuario{" +
                "usuario_id=" + usuario_id +
                ", nombre='" + nombre + '\'' +
                ", contrasena='" + contrasena + '\'' +
                ", puntos=" + puntos +
                '}';
    }
}
