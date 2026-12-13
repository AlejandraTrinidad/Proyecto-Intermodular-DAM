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
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FragmentoEvento extends Fragment implements GestorConectividad.ListenerRed, AdaptadorEventosKpop.OnEventoClickListener {
    private RecyclerView rvEventosKpop;
    private AdaptadorEventosKpop adaptadorEventos;
    private GestorConectividad gestor;
    private MapView mapaEventosKpop;

    private Location ultimaUbicacion;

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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // CREA EL DISEÑO XML DEL FRAGMENTO
        View view = inflater.inflate(R.layout.fragmento_eventos, container, false);

        // BUSCA EL RECYCLER VIEW Y LE ASIGNA EL ADAPTER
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
        if(gestor != null) {
            gestor.detenerObservacion();
        }
    }

    // CARGAMOS LOS EVENTOS DESDE LA API HACIENDO UNA PETICIÓN HTTPS Y ACTUALIZAMOS EL RECYCLER VIEW
    public void cargarEventosDesdeApi() {
        ApiEventosServicio api = ClienteRed.getInstancia().create(ApiEventosServicio.class);
        Call<List<EventoKpop>> llamada = api.obtenerEventos();

        // EJECUTAMOS LLAMADA EN SEGUNDAO PLANO
        llamada.enqueue(new Callback<List<EventoKpop>>() {
            @Override
            public void onResponse(Call<List<EventoKpop>> call, Response<List<EventoKpop>> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    List<EventoKpop> eventosTotales = response.body();
                    String provinciaUsuario = obtenerProvinciaUsuario();
                    List<EventoKpop> eventosFiltrados = filtrarEventosPorZona(eventosTotales, provinciaUsuario);
                    // SI ES CORRECTO ACTUALIZAMOS EVENTOS DEL USUARIO
                    adaptadorEventos.actualizarLista(eventosFiltrados);
                    // CENTRAMOS EL MAPA EN LA PROVINCIA DEL USUARIO Y CARGAMOS MARCADORES
                    mostrarMarcadoresEnMapa(eventosFiltrados);
                    centrarMapaProvinciaUsuario(eventosFiltrados);
                } else {
                    Toast.makeText(requireContext(), "Error al cargar eventos (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            // SI FALLA PUES LANZAMOS AVISO DE QUE NO SE HA PODIDO CARGAR LOS EVENTOS
            @Override
            public void onFailure(Call<List<EventoKpop>> call, Throwable t) {
                if (!isAdded()) {
                    return;
                }
                Toast.makeText(requireContext(), "No se pudieron cargar los eventos", Toast.LENGTH_SHORT).show();
            }
        });
    }
    // OBTIENE LOS EVENTOS DE LA PROVINCIA DEL USUARIO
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


    // METODO PARA MOVER LA CÁMARA Y NO REPETIR CÓDIGO
    private void moverCamaraA(GeoPoint punto, double zoom) {
        if (mapaEventosKpop == null || punto == null) {
            return;
        }
        IMapController controlador = mapaEventosKpop.getController();
        controlador.setZoom(zoom);
        controlador.animateTo(punto);
    }

    // METODO QUE COMPRUEBA SI LAS COORDENADAS SON VÁLIDAS
    private boolean tieneCoordenadasValidas(EventoKpop evento) {
        return evento != null && (evento.getLatitud() != 0.0 || evento.getLongitud() != 0.0);
    }

    // METODO QUE COMPRUEBA SI TENEMOS PERMISOS DE LA UBICACIÓN
    private boolean tienePermisoUbicacion() {
        Context context = requireContext();
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    // CENTRAR MAPA AL PULSAR EN UN EVENTO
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

        // MOSTRAR LOS DETALLES DEL EVENTO AL USUARIO
        Marker marcador = marcadoresPorEvento.get(evento);
        if (marcador != null) {
            marcador.showInfoWindow();
        }
    }

    private void centrarMapaProvinciaUsuario(List<EventoKpop> eventosFiltrados) {
        if (mapaEventosKpop == null) {
            return;
        }

        // SI EL USUARIO NOS CONCEDE SU PERMISO NOS CENTRAMOS EN SU UBICACIÓN
        if (ultimaUbicacion != null) {
            moverCamaraA(new GeoPoint(ultimaUbicacion.getLatitude(), ultimaUbicacion.getLongitude()), 10.5);
            return;
        }

        // SI NO HAY UBICACIÓN PERO SÍ EVENTOS NOS CENTRAMOS EN EL PRIMERO
        if (eventosFiltrados != null) {
            for (EventoKpop evento : eventosFiltrados) {
                if (tieneCoordenadasValidas(evento)) {
                    moverCamaraA(new GeoPoint(evento.getLatitud(), evento.getLongitud()), 11.5);
                    return;
                }
            }
        }

        // DEFAULT BARCELONA
        moverCamaraA(centro_barcelona, 11.5);
    }
    private void mostrarMarcadoresEnMapa(List<EventoKpop> eventos) {
        if (mapaEventosKpop == null || eventos == null) {
            return;
        }

        // ELIMINAMOS MARCADORES ANTIGUOS Y SU REFERENCIA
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
        if (!tienePermisoUbicacion()) {
            return provincia_default;
        }

        LocationManager locationManager = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) {
            return provincia_default;
        }

        Location loc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (loc == null) {
            loc = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        }
        if (loc == null) {
            return provincia_default;
        }

        ultimaUbicacion = loc;

        try {
            Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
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
    // RESUME LA PANTALLA DE NUEVO
    @Override
    public void onResume() {
        super.onResume();
        if (mapaEventosKpop != null) {
            mapaEventosKpop.onResume();
        }
    }

    // PAUSAMOS MAPA SI ESTÁ EN SEGUNDO PLANO
    @Override
    public void onPause() {
        super.onPause();
        if (mapaEventosKpop != null) {
            mapaEventosKpop.onPause();
        }
    }
}
