package com.example.proyectodam.modelos;

public class Carta {
    private int carta_id;
    private int componente_id;
    private String rareza;
    private String imagen_carta;

    public Carta(int carta_id, String imagen_carta, String rareza, int componente_id) {
        this.carta_id = carta_id;
        this.imagen_carta = imagen_carta;
        this.rareza = rareza;
        this.componente_id = componente_id;
    }

    public String getImagen_carta() {
        return imagen_carta;
    }

    public void setImagen_carta(String imagen_carta) {
        this.imagen_carta = imagen_carta;
    }

    public String getRareza() {
        return rareza;
    }

    public void setRareza(String rareza) {
        this.rareza = rareza;
    }

    public int getComponente_id() {
        return componente_id;
    }

    public void setComponente_id(int componente_id) {
        this.componente_id = componente_id;
    }

    public int getCarta_id() {
        return carta_id;
    }

    public void setCarta_id(int carta_id) {
        this.carta_id = carta_id;
    }

    @Override
    public String toString() {
        return "Carta{" +
                "carta_id=" + carta_id +
                ", componente_id=" + componente_id +
                ", rareza='" + rareza + '\'' +
                ", imagen_carta='" + imagen_carta + '\'' +
                '}';
    }
}
