package com.example.proyectodam;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.LinearLayout;

import com.example.proyectodam.modelos.Grupo;

import java.util.List;

public class GrupoAdapter extends RecyclerView.Adapter<GrupoAdapter.GrupoViewHolder>{
    List<Grupo> lista;

    public GrupoAdapter(List<Grupo> lista) {
        this.lista = lista;
    }

    @NonNull
    @Override
    public GrupoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_grupo_enciclopedia, parent, false);
        return new GrupoViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull GrupoViewHolder holder, int position) {
        Grupo grupo = lista.get(position);
        holder.nombreGrupo.setText(grupo.getNombre());
        holder.letrasGrupo.setImageResource(grupo.getLetras_logo());
        holder.imagenGrupo.setImageResource(grupo.getImagen_grupo());

        holder.categoriasGrupo.removeAllViews();
        List<String> categorias = grupo.getCategoria();

        if (categorias == null || categorias.isEmpty()) {
            holder.categoriasGrupo.setVisibility(View.GONE);
        } else {
            holder.categoriasGrupo.setVisibility(View.VISIBLE);
            LayoutInflater inflater = LayoutInflater.from(holder.itemView.getContext());
            int limite = Math.min(categorias.size(), 3);

            for (int i = 0; i < limite; i++) {
                TextView pill = (TextView) inflater.inflate(
                        R.layout.item_categoria_fondo,
                        holder.categoriasGrupo,
                        false
                );
                pill.setText(categorias.get(i));
                holder.categoriasGrupo.addView(pill);
            }
        }
    }

    @Override
    public int getItemCount() {
        return lista != null ? lista.size() : 0;
    }
    public static class GrupoViewHolder extends RecyclerView.ViewHolder {
        ImageView imagenGrupo;
        ImageView letrasGrupo;
        TextView nombreGrupo;

        LinearLayout categoriasGrupo;

        public GrupoViewHolder(@NonNull View itemView) {
            super(itemView);
            imagenGrupo = itemView.findViewById(R.id.imagenGrupo);
            letrasGrupo = itemView.findViewById(R.id.letrasGrupo);
            nombreGrupo = itemView.findViewById(R.id.nombreGrupo);
            categoriasGrupo = itemView.findViewById(R.id.categoriasGrupo);
        }
    }
}
