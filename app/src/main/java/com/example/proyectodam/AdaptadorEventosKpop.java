package com.example.proyectodam;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class AdaptadorEventosKpop extends RecyclerView.Adapter<AdaptadorEventosKpop.EventoViewHolder> {

    public interface OnEventoClickListener {
        void onCentrarEnMapaClick(EventoKpop evento);
    }

    private List<EventoKpop> lista;
    private final OnEventoClickListener listener;

    // CONSTRUCTOR CON LISTA VACÍA
    public AdaptadorEventosKpop(List<EventoKpop> lista, OnEventoClickListener listener) {
        this.lista = (lista != null) ? lista : new ArrayList<>();
        this.listener = listener;
    }

    // MÉTODO QUE SUSTITUYE LA LISTA ANTIGUA POR UNA NUEVA
    public void actualizarLista(List<EventoKpop> nuevaLista) {
        this.lista = (nuevaLista != null) ? nuevaLista : new ArrayList<>();
        notifyDataSetChanged();
    }

    // CREA LA VISTA XML DE ITEM_EVENTO_KPOP AL AÑADIR UN NUEVO EVENTO
    @NonNull
    @Override
    public EventoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_evento_kpop, parent, false);
        return new EventoViewHolder(vista);
    }

    // RELLENA LOS DATOS DE CADA NUEVO EVENTO
    @Override
    public void onBindViewHolder(@NonNull EventoViewHolder holder, int position) {
        EventoKpop evento = lista.get(position);
        holder.tituloEvento.setText(evento.getTitulo());
        holder.grupoEvento.setText(evento.getGrupo());
        holder.ciudadFechaEvento.setText(evento.getCiudad() + " · " + evento.getFecha());

        holder.btnIrMapaEvento.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCentrarEnMapaClick(evento);
            }
        });
    }

    // DEVUELVE CANTIDAD DE EVENTOS
    @Override
    public int getItemCount() {
        return lista != null ? lista.size() : 0;
    }

    // GUARDA LAS REFERENCIAS A CADA EVENTO PARA NO BUSCARLAS CONTINUAMENTE
    public static class EventoViewHolder extends RecyclerView.ViewHolder {
        TextView tituloEvento;
        TextView grupoEvento;
        TextView ciudadFechaEvento;
        ImageButton btnIrMapaEvento;

        public EventoViewHolder(@NonNull View itemView) {
            super(itemView);
            tituloEvento = itemView.findViewById(R.id.tvTituloEvento);
            grupoEvento = itemView.findViewById(R.id.tvGrupoEvento);
            ciudadFechaEvento = itemView.findViewById(R.id.tvCiudadFechaEvento);
            btnIrMapaEvento = itemView.findViewById(R.id.btnIrMapaEvento);
        }
    }
}
