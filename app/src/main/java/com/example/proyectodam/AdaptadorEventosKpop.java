package com.example.proyectodam;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class AdaptadorEventosKpop extends RecyclerView.Adapter<AdaptadorEventosKpop.EventoViewHolder> {

    public interface OnEventoClickListener {
        void onCentrarEnMapaClick(EventoKpop evento);
        void onRecuerdoClick(EventoKpop evento);
    }

    private List<EventoKpop> lista;
    private final OnEventoClickListener listener;
    private final boolean modoSelector;

    public AdaptadorEventosKpop(List<EventoKpop> lista, OnEventoClickListener listener) {
        this(lista, listener, false);
    }

    public AdaptadorEventosKpop(List<EventoKpop> lista, OnEventoClickListener listener, boolean modoSelector) {
        this.lista = (lista != null) ? lista : new ArrayList<>();
        this.listener = listener;
        this.modoSelector = modoSelector;
    }

    public void actualizarLista(List<EventoKpop> nuevaLista) {
        this.lista = (nuevaLista != null) ? nuevaLista : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_evento_kpop, parent, false);
        return new EventoViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull EventoViewHolder holder, int position) {
        EventoKpop evento = lista.get(position);
        if (evento == null) {
            return;
        }

        String titulo = evento.getTitulo() != null ? evento.getTitulo() : "Evento K-Pop";
        String grupo = evento.getGrupo() != null ? evento.getGrupo() : "";
        String ciudad = evento.getCiudad() != null ? evento.getCiudad() : "";
        String fecha = evento.getFecha() != null ? evento.getFecha() : "";

        holder.tituloEvento.setText(titulo);
        holder.grupoEvento.setText(grupo);
        holder.grupoEvento.setVisibility(grupo.isEmpty() ? View.GONE : View.VISIBLE);

        String separador = (!ciudad.isEmpty() && !fecha.isEmpty()) ? " · " : "";
        holder.ciudadFechaEvento.setText(ciudad + separador + fecha);

        if (modoSelector) {
            holder.btnIrMapaEvento.setVisibility(View.GONE);
            holder.btnIrMapaEvento.setOnClickListener(null);
            holder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onRecuerdoClick(evento);
                }
            });
        } else {
            holder.btnIrMapaEvento.setVisibility(View.VISIBLE);
            holder.itemView.setOnClickListener(null);
            holder.btnIrMapaEvento.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCentrarEnMapaClick(evento);
                }
            });
        }

        holder.btnRecuerdoEvento.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRecuerdoClick(evento);
            }
        });
    }

    @Override
    public int getItemCount() {
        return lista != null ? lista.size() : 0;
    }

    public static class EventoViewHolder extends RecyclerView.ViewHolder {
        TextView tituloEvento;
        TextView grupoEvento;
        TextView ciudadFechaEvento;
        ImageButton btnIrMapaEvento;
        ImageButton btnRecuerdoEvento;

        public EventoViewHolder(@NonNull View itemView) {
            super(itemView);
            tituloEvento = itemView.findViewById(R.id.tvTituloEvento);
            grupoEvento = itemView.findViewById(R.id.tvGrupoEvento);
            ciudadFechaEvento = itemView.findViewById(R.id.tvCiudadFechaEvento);
            btnIrMapaEvento = itemView.findViewById(R.id.btnIrMapaEvento);
            btnRecuerdoEvento = itemView.findViewById(R.id.btnRecuerdoEvento);
        }
    }
}