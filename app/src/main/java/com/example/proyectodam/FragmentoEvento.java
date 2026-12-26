package com.example.proyectodam;

import org.osmdroid.config.Configuration;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.osmdroid.api.IMapController;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FragmentoEvento extends Fragment implements GestorConectividad.ListenerRed, AdaptadorEventosKpop.OnEventoClickListener {

    private enum ModoVista { CERCA, TODOS, MIS_RECUERDOS }

    private RecyclerView rvEventosKpop;
    private AdaptadorEventosKpop adaptadorEventos;
    private GestorConectividad gestor;
    private MapView mapaEventosKpop;

    private Button btnModoCerca;
    private Button btnModoTodos;
    private Button btnModoRecuerdos;

    private Location ultimaUbicacion;
    private final List<EventoKpop> eventosTotales = new ArrayList<>();
    private ModoVista modoActual = ModoVista.CERCA;

    // UBICACIÓN DEFAULT EN CASO DE NO DAR PERMISO PARA MOSTRAR LA UBICACIÓN
    private static final String provincia_default = "Barcelona";
    private static final GeoPoint centro_barcelona = new GeoPoint(41.3874, 2.1686);
    private final Map<EventoKpop, Marker> marcadoresPorEvento = new HashMap<>();

    @Override
    public void onRedDisponible() {
        if (!isAdded()) {
            return;
        }
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).ocultarAvisoArriba();
        }
        cargarEventosDesdeApi();
    }

    @Override
    public void onRedNoDisponible() {
        if (!isAdded()) {
            return;
        }
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).mostrarAvisoDesdeArriba();
        }
    }

    @Override
    public void onRecuerdoClick(EventoKpop evento) {
        if (evento == null || !isAdded()) {
            return;
        }
        String idEvento = String.valueOf(evento.getId());
        BottomSheetRecuerdoEvento sheet = BottomSheetRecuerdoEvento.nuevaInstancia(
                idEvento,
                evento.getTitulo(),
                evento.getCiudad(),
                evento.getFecha()
        );
        sheet.show(getChildFragmentManager(), "recuerdo_evento");
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragmento_eventos, container, false);

        rvEventosKpop = view.findViewById(R.id.rvEventosKpop);
        rvEventosKpop.setLayoutManager(new LinearLayoutManager(requireContext()));
        adaptadorEventos = new AdaptadorEventosKpop(new ArrayList<>(), this);
        rvEventosKpop.setAdapter(adaptadorEventos);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Context ctx = requireContext().getApplicationContext();
        Configuration.getInstance().load(
                ctx,
                ctx.getSharedPreferences(ctx.getPackageName() + "_preferences", Context.MODE_PRIVATE)
        );
        Configuration.getInstance().setUserAgentValue(
                requireContext().getPackageName() + "/1.0 (ProyectoDAM K-Pop App)"
        );

        String geoapifyApiKey = "4a6b2eea3e8e4270bf77f05f4fc6d741";
        String[] geoapifyUrls = new String[]{
                "https://maps.geoapify.com/v1/tile/osm-bright/"
        };

        org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase geoapifySource =
                new org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase(
                        "GeoapifyOsmBright",
                        0,
                        20,
                        256,
                        ".png",
                        geoapifyUrls
                ) {
                    @Override
                    public String getTileURLString(long pMapTileIndex) {
                        return getBaseUrl()
                                + org.osmdroid.util.MapTileIndex.getZoom(pMapTileIndex) + "/"
                                + org.osmdroid.util.MapTileIndex.getX(pMapTileIndex) + "/"
                                + org.osmdroid.util.MapTileIndex.getY(pMapTileIndex)
                                + mImageFilenameEnding
                                + "?apiKey=" + geoapifyApiKey;
                    }
                };

        mapaEventosKpop = view.findViewById(R.id.mapaEventosKpop);
        if (mapaEventosKpop != null) {
            mapaEventosKpop.setTileSource(geoapifySource);
            mapaEventosKpop.setMultiTouchControls(true);
            moverCamaraA(centro_barcelona, 11.00);
        }

        btnModoCerca = view.findViewById(R.id.btnModoCerca);
        btnModoTodos = view.findViewById(R.id.btnModoTodos);
        btnModoRecuerdos = view.findViewById(R.id.btnModoRecuerdos);
        Button btnNuevoRecuerdoRapido = view.findViewById(R.id.btnNuevoRecuerdoRapido);

        if (btnModoCerca != null) {
            btnModoCerca.setOnClickListener(v -> {
                modoActual = ModoVista.CERCA;
                aplicarModoVista();
            });
        }
        if (btnModoTodos != null) {
            btnModoTodos.setOnClickListener(v -> {
                modoActual = ModoVista.TODOS;
                aplicarModoVista();
            });
        }
        if (btnModoRecuerdos != null) {
            btnModoRecuerdos.setOnClickListener(v -> {
                modoActual = ModoVista.MIS_RECUERDOS;
                aplicarModoVista();
            });
        }
        if (btnNuevoRecuerdoRapido != null) {
            btnNuevoRecuerdoRapido.setOnClickListener(v -> mostrarSelectorEventoParaRecuerdo());
        }

        actualizarEstadoBotonesModo();

        if (getActivity() instanceof MainActivity) {
            MainActivity actividad = (MainActivity) getActivity();
            actividad.pedirUbicacionPrimeraVezEnEventos();
            actividad.comprobarWifiYMostrarAviso();
        }
        gestor = new GestorConectividad(requireContext(), this);
        gestor.iniciarObservacion();
        cargarEventosDesdeApi();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (gestor != null) {
            gestor.detenerObservacion();
        }
    }

    public void cargarEventosDesdeApi() {
        ApiEventosServicio api = ClienteRed.getInstancia().create(ApiEventosServicio.class);
        Call<List<EventoKpop>> llamada = api.obtenerEventos();

        llamada.enqueue(new Callback<List<EventoKpop>>() {
            @Override
            public void onResponse(Call<List<EventoKpop>> call, Response<List<EventoKpop>> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    eventosTotales.clear();
                    eventosTotales.addAll(response.body());
                    new GestorMultimediaEvento(requireContext()).guardarCacheEventosApi(eventosTotales);
                    aplicarModoVista();
                } else {
                    Toast.makeText(requireContext(), "Error al cargar eventos (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                    aplicarModoVista();
                }
            }

            @Override
            public void onFailure(Call<List<EventoKpop>> call, Throwable t) {
                if (!isAdded()) {
                    return;
                }
                Toast.makeText(requireContext(), "No se pudieron cargar los eventos", Toast.LENGTH_SHORT).show();
                aplicarModoVista();
            }
        });
    }

    private void actualizarEstadoBotonesModo() {
        if (btnModoCerca != null) btnModoCerca.setAlpha(modoActual == ModoVista.CERCA ? 1f : 0.6f);
        if (btnModoTodos != null) btnModoTodos.setAlpha(modoActual == ModoVista.TODOS ? 1f : 0.6f);
        if (btnModoRecuerdos != null) btnModoRecuerdos.setAlpha(modoActual == ModoVista.MIS_RECUERDOS ? 1f : 0.6f);
    }

    private void aplicarModoVista() {
        if (!isAdded() || adaptadorEventos == null) {
            return;
        }

        actualizarEstadoBotonesModo();

        GestorMultimediaEvento gestorMedia = new GestorMultimediaEvento(requireContext());
        List<EventoKpop> fuenteCatalogo = eventosTotales.isEmpty()
                ? gestorMedia.obtenerCacheEventosApi()
                : eventosTotales;

        List<EventoKpop> listaMostrar;
        if (modoActual == ModoVista.TODOS) {
            listaMostrar = new ArrayList<>(fuenteCatalogo);
        } else if (modoActual == ModoVista.MIS_RECUERDOS) {
            listaMostrar = gestorMedia.obtenerEventosConRecuerdo();
        } else {
            String provinciaUsuario = obtenerProvinciaUsuario();
            listaMostrar = filtrarEventosPorZona(fuenteCatalogo, provinciaUsuario);
        }

        adaptadorEventos.actualizarLista(listaMostrar);
        if (modoActual != ModoVista.MIS_RECUERDOS) {
            mostrarMarcadoresEnMapa(listaMostrar);
            centrarMapaProvinciaUsuario(listaMostrar);
        } else if (mapaEventosKpop != null) {
            mapaEventosKpop.getOverlays().removeIf(overlay -> overlay instanceof Marker);
            marcadoresPorEvento.clear();
            mapaEventosKpop.invalidate();
        }
    }

    private List<EventoKpop> filtrarEventosPorZona(List<EventoKpop> eventos, String zonaObjetivo) {
        List<EventoKpop> filtrados = new ArrayList<>();
        if (eventos == null) {
            return filtrados;
        }
        if (zonaObjetivo == null || zonaObjetivo.trim().isEmpty()) {
            return new ArrayList<>(eventos);
        }

        String objetivoLimpio = zonaObjetivo.trim().toLowerCase(Locale.getDefault());

        for (EventoKpop evento : eventos) {
            if (evento == null || evento.getCiudad() == null) {
                continue;
            }
            String ciudadEvento = evento.getCiudad().trim().toLowerCase(Locale.getDefault());
            if (ciudadEvento.contains(objetivoLimpio)) {
                filtrados.add(evento);
            }
        }
        return filtrados;
    }

    private void mostrarSelectorEventoParaRecuerdo() {
        if (!isAdded()) {
            return;
        }

        Context context = requireContext();
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density);

        LinearLayout contenedor = new LinearLayout(context);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        contenedor.setPadding(pad, pad, pad, pad);

        EditText etFiltro = new EditText(context);
        etFiltro.setHint("Filtrar por grupo o ciudad (ej. TWICE, Barcelona)");
        contenedor.addView(etFiltro);

        RecyclerView rvSelector = new RecyclerView(context);
        rvSelector.setLayoutManager(new LinearLayoutManager(context));
        LinearLayout.LayoutParams lpRv = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (320 * density)
        );
        lpRv.topMargin = (int) (10 * density);
        rvSelector.setLayoutParams(lpRv);
        contenedor.addView(rvSelector);

        List<EventoKpop> catalogo = construirCatalogoParaSelector();

        AlertDialog[] dialogRef = new AlertDialog[1];
        AdaptadorEventosKpop adaptadorSelector = new AdaptadorEventosKpop(
                catalogo,
                new AdaptadorEventosKpop.OnEventoClickListener() {
                    @Override
                    public void onRecuerdoClick(EventoKpop evento) {
                        if (dialogRef[0] != null) {
                            dialogRef[0].dismiss();
                        }
                        FragmentoEvento.this.onRecuerdoClick(evento);
                    }

                    @Override
                    public void onCentrarEnMapaClick(EventoKpop evento) {
                        if (dialogRef[0] != null) {
                            dialogRef[0].dismiss();
                        }
                        FragmentoEvento.this.onCentrarEnMapaClick(evento);
                    }
                },
                true
        );
        rvSelector.setAdapter(adaptadorSelector);

        etFiltro.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String consulta = s.toString().trim().toLowerCase(Locale.getDefault());
                if (consulta.isEmpty()) {
                    adaptadorSelector.actualizarLista(new ArrayList<>(catalogo));
                    return;
                }
                List<EventoKpop> filtrados = new ArrayList<>();
                for (EventoKpop evento : catalogo) {
                    if (evento == null) {
                        continue;
                    }
                    String combinado = (safeText(evento.getTitulo()) + " "
                            + safeText(evento.getGrupo()) + " "
                            + safeText(evento.getCiudad()) + " "
                            + safeText(evento.getFecha())).toLowerCase(Locale.getDefault());
                    if (combinado.contains(consulta)) {
                        filtrados.add(evento);
                    }
                }
                adaptadorSelector.actualizarLista(filtrados);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Elige el evento")
                .setView(contenedor)
                .setNeutralButton("No está en la lista", (d, w) -> mostrarDialogoRecuerdoRapido())
                .setNegativeButton("Cerrar", null)
                .create();

        dialogRef[0] = dialog;
        dialog.show();
    }

    private List<EventoKpop> construirCatalogoParaSelector() {
        GestorMultimediaEvento gestorMedia = new GestorMultimediaEvento(requireContext());
        List<EventoKpop> resultado = eventosTotales.isEmpty()
                ? gestorMedia.obtenerCacheEventosApi()
                : new ArrayList<>(eventosTotales);
        List<EventoKpop> locales = gestorMedia.obtenerEventosConRecuerdo();

        for (EventoKpop local : locales) {
            if (local == null) {
                continue;
            }
            boolean yaExiste = false;
            for (EventoKpop apiEvento : resultado) {
                if (apiEvento == null) {
                    continue;
                }
                boolean mismoId = apiEvento.getId() != 0 && apiEvento.getId() == local.getId();
                boolean mismoTituloFecha = safeText(apiEvento.getTitulo()).equalsIgnoreCase(safeText(local.getTitulo()))
                        && safeText(apiEvento.getFecha()).equals(safeText(local.getFecha()));
                if (mismoId || mismoTituloFecha) {
                    yaExiste = true;
                    break;
                }
            }
            if (!yaExiste) {
                resultado.add(local);
            }
        }
        return resultado;
    }

    private String safeText(String valor) {
        return valor == null ? "" : valor;
    }

    private void mostrarDialogoRecuerdoRapido() {
        Context context = requireContext();
        LinearLayout contenedor = new LinearLayout(context);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        contenedor.setPadding(pad, pad, pad, pad);

        EditText etTitulo = new EditText(context);
        etTitulo.setHint("Título del evento (ej. Stray Kids World Tour)");
        EditText etGrupo = new EditText(context);
        etGrupo.setHint("Grupo / artista");
        EditText etCiudad = new EditText(context);
        etCiudad.setHint("Ciudad");
        EditText etFecha = new EditText(context);
        etFecha.setHint("Fecha (ej. 2026-12-25)");

        contenedor.addView(etTitulo);
        contenedor.addView(etGrupo);
        contenedor.addView(etCiudad);
        contenedor.addView(etFecha);

        new AlertDialog.Builder(context)
                .setTitle("Nuevo recuerdo")
                .setView(contenedor)
                .setPositiveButton("Continuar", (d, w) -> {
                    String titulo = etTitulo.getText().toString().trim();
                    if (titulo.isEmpty()) {
                        Toast.makeText(context, "Pon al menos un título", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String grupo = etGrupo.getText().toString().trim();
                    String ciudad = etCiudad.getText().toString().trim();
                    String fecha = etFecha.getText().toString().trim();
                    String idManual = "manual_" + System.currentTimeMillis();

                    GestorMultimediaEvento gestorMedia = new GestorMultimediaEvento(context);
                    String clave = gestorMedia.construirClaveEvento(idManual, titulo, fecha);
                    gestorMedia.guardarMetadatosEvento(clave, idManual, titulo, grupo, ciudad, fecha);

                    BottomSheetRecuerdoEvento sheet = BottomSheetRecuerdoEvento.nuevaInstancia(
                            idManual, titulo, ciudad, fecha
                    );
                    sheet.show(getChildFragmentManager(), "recuerdo_evento");
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void moverCamaraA(GeoPoint punto, double zoom) {
        if (mapaEventosKpop == null || punto == null) {
            return;
        }
        IMapController controlador = mapaEventosKpop.getController();
        controlador.setZoom(zoom);
        controlador.animateTo(punto);
    }

    private boolean tieneCoordenadasValidas(EventoKpop evento) {
        return evento != null && (evento.getLatitud() != 0.0 || evento.getLongitud() != 0.0);
    }

    private boolean tienePermisoUbicacion() {
        Context context = requireContext();
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onCentrarEnMapaClick(EventoKpop evento) {
        if (mapaEventosKpop == null || evento == null) {
            return;
        }
        if (!tieneCoordenadasValidas(evento)) {
            Toast.makeText(requireContext(), "Este evento no tiene coordenadas", Toast.LENGTH_SHORT).show();
            return;
        }

        moverCamaraA(new GeoPoint(evento.getLatitud(), evento.getLongitud()), 14.0);

        Marker marcador = marcadoresPorEvento.get(evento);
        if (marcador != null) {
            marcador.showInfoWindow();
        }
    }

    private void centrarMapaProvinciaUsuario(List<EventoKpop> eventosFiltrados) {
        if (mapaEventosKpop == null) {
            return;
        }

        if (ultimaUbicacion != null) {
            moverCamaraA(new GeoPoint(ultimaUbicacion.getLatitude(), ultimaUbicacion.getLongitude()), 10.5);
            return;
        }

        if (eventosFiltrados != null) {
            for (EventoKpop evento : eventosFiltrados) {
                if (tieneCoordenadasValidas(evento)) {
                    moverCamaraA(new GeoPoint(evento.getLatitud(), evento.getLongitud()), 11.5);
                    return;
                }
            }
        }

        moverCamaraA(centro_barcelona, 11.5);
    }

    private void mostrarMarcadoresEnMapa(List<EventoKpop> eventos) {
        if (mapaEventosKpop == null || eventos == null) {
            return;
        }

        mapaEventosKpop.getOverlays().removeIf(overlay -> overlay instanceof Marker);
        marcadoresPorEvento.clear();

        for (EventoKpop evento : eventos) {
            if (!tieneCoordenadasValidas(evento)) {
                continue;
            }

            GeoPoint punto = new GeoPoint(evento.getLatitud(), evento.getLongitud());

            Marker marcador = new Marker(mapaEventosKpop);
            marcador.setPosition(punto);
            marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marcador.setTitle(evento.getTitulo());
            marcador.setSnippet(evento.getGrupo() + " · " + evento.getCiudad() + " · " + evento.getFecha());

            mapaEventosKpop.getOverlays().add(marcador);
            marcadoresPorEvento.put(evento, marcador);
        }

        mapaEventosKpop.invalidate();
    }

    private String obtenerProvinciaUsuario() {
        ultimaUbicacion = null;
        Context context = requireContext();
        boolean fineOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarseOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!fineOk && !coarseOk) {
            return provincia_default;
        }

        LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) {
            return provincia_default;
        }

        Location loc = null;
        try {
            loc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (loc == null) {
                loc = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
        } catch (SecurityException e) {
            android.util.Log.w("FragmentoEvento", "Sin permiso efectivo para leer ubicación", e);
            return provincia_default;
        }

        if (loc == null) {
            return provincia_default;
        }

        ultimaUbicacion = loc;

        try {
            Geocoder geocoder = new Geocoder(context, Locale.getDefault());
            List<Address> direcciones = geocoder.getFromLocation(loc.getLatitude(), loc.getLongitude(), 1);
            if (direcciones != null && !direcciones.isEmpty()) {
                String provincia = direcciones.get(0).getSubAdminArea();
                if (provincia == null || provincia.trim().isEmpty()) {
                    provincia = direcciones.get(0).getAdminArea();
                }
                if (provincia != null && !provincia.trim().isEmpty()) {
                    return provincia;
                }
            }
        } catch (IOException e) {
            android.util.Log.w("FragmentoEvento", "No se pudo resolver la provincia con Geocoder", e);
        }

        return provincia_default;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapaEventosKpop != null) {
            mapaEventosKpop.onResume();
        }
        if (modoActual == ModoVista.MIS_RECUERDOS) {
            aplicarModoVista();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapaEventosKpop != null) {
            mapaEventosKpop.onPause();
        }
    }
}