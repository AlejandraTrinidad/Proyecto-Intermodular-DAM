package com.example.proyectodam;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.proyectodam.modelos.Grupo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link FragmentoBusqueda#newInstance} factory method to
 * create an instance of this fragment.
 */
public class FragmentoBusqueda extends Fragment {

    // TODO: Rename parameter arguments, choose names that match
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    private RecyclerView recyclerGrupos;
    private GrupoAdapter adapter;
    private DBHelper dbHelper;
    private List<Grupo> listaGrupos = new ArrayList<>();

    public FragmentoBusqueda() {

    }

    // TODO: Rename and change types and number of parameters
    public static FragmentoBusqueda newInstance(String param1, String param2) {
        FragmentoBusqueda fragment = new FragmentoBusqueda();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragmento_busqueda, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerGrupos = view.findViewById(R.id.vistaRecycler);
        recyclerGrupos.setLayoutManager(new LinearLayoutManager(requireContext()));

        dbHelper = new DBHelper(requireContext());
        listaGrupos = dbHelper.listas();

        if (listaGrupos.isEmpty()) {
            List<String> categoriasNewJeans = Arrays.asList("Girl Group", "5 integrantes");
            LocalDate fechaDebut = LocalDate.of(2022, 7, 22);

            for (int a = 1; a <= 5; a++) {
                Grupo grupoPrueba = new Grupo(0, "NewJeans ", R.drawable.letras_newjeans, categoriasNewJeans, R.drawable.grupo_newjeans, fechaDebut, "ADOR");
                dbHelper.insertarGrupo(grupoPrueba);
            }

            listaGrupos = dbHelper.listas();
        }

        adapter = new GrupoAdapter(listaGrupos);
        recyclerGrupos.setAdapter(adapter);
    }
}