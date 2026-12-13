package com.example.proyectodam;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import androidx.fragment.app.FragmentTransaction;

public class MainActivity extends AppCompatActivity {

    private TextView avisoSinWifi;

    private static final String preferencias_permisos = "prefs_permisos";
    private static final String notificacion_primera_vez = "notificaciones_solicitadas_primera_vez";
    private static final String ubicacion_primera_vez = "ubicacion_solicitada_primera_vez";

    private ActivityResultLauncher<String> notificationsPermissionLauncher;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    // NOTIS DE SIN WIFI
    private final android.os.Handler avisoHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable ocultarAvisoRunnable = this::ocultarAvisoArriba;
    private static final long DURACION_AVISO_MS = 5000L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        // PERMISO DE NOTIFICACIONES
        notificationsPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        onNotificacionesPermitidas();
                    } else {
                        Toast.makeText(this, "Notificaciones desactivadas: podrás ver los eventos dentro de la app", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        // PERMISO DE UBICACIÓN
        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    Boolean fineGranted = result.get(Manifest.permission.ACCESS_FINE_LOCATION);
                    Boolean coarseGranted = result.get(Manifest.permission.ACCESS_COARSE_LOCATION);

                    boolean concedido = (fineGranted != null && fineGranted) || (coarseGranted != null && coarseGranted);

                    if (concedido) {
                        onUbicacionPermitida();
                    } else {
                        onUbicacionDenegada();
                    }
                }
        );

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);

        avisoSinWifi = findViewById(R.id.avisoSinWifi);
        comprobarWifiYMostrarAviso();


        // DETECTAR APARTADO DEL MENU
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_gacha) {
                // CARGAR PESTAÑA GACHA
                cargarPestaña(new FragmentoGacha());

                return true;
            } else if (itemId == R.id.nav_album) {
                // CARGAR PANTALLA ALBUM
                cargarPestaña(new FragmentoAlbum());

                return true;
            } else if (itemId == R.id.nav_busqueda) {
                // CARGAR PANTALLA PERFIL
                cargarPestaña(new FragmentoBusqueda());

                return true;
            } else if(itemId == R.id.nav_eventos) {
                comprobarWifiYMostrarAviso();
                cargarPestaña(new FragmentoEvento());
                return true;
            }
            return false;
        });

        // DEFAULT PESTAÑA GACHA
        bottomNavigationView.setSelectedItemId(R.id.nav_gacha);

        // LA PRIMERA VEZ QUE EL USUARIO ABRA LA APP LE PREGUNTAMOS SI NOS DA PERMISOS PARA ENVIARLE NOTIFICACIONES
        pedirNotificacionesPrimeraVez();
    }

    protected void cargarPestaña(Fragment fragment) {
        FragmentManager fragmentoApoyo = getSupportFragmentManager();
        FragmentTransaction transaccion = fragmentoApoyo.beginTransaction();
        transaccion.replace(R.id.nav_host_fragment, fragment);
        transaccion.commit();
    }

    private void pedirNotificacionesPrimeraVez() {
        SharedPreferences prefs = getSharedPreferences(preferencias_permisos, MODE_PRIVATE);
        boolean yaSolicitado = prefs.getBoolean(notificacion_primera_vez, false);

        if (!yaSolicitado) {
            prefs.edit().putBoolean(notificacion_primera_vez, true).apply();
            solicitarPermisoNotificaciones();
        }
    }

    public void pedirUbicacionPrimeraVezEnEventos() {
        SharedPreferences prefs = getSharedPreferences(preferencias_permisos, MODE_PRIVATE);
        boolean yaSolicitado = prefs.getBoolean(ubicacion_primera_vez, false);

        if (!yaSolicitado) {
            prefs.edit().putBoolean(ubicacion_primera_vez, true).apply();
            solicitarPermisoUbicacion();
        } else if (tienePermisoUbicacion()) {
            onUbicacionPermitida();
        } else {
            onUbicacionDenegada();
        }
    }

    public boolean tienePermisoUbicacion() {
        boolean fineGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarseGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        return fineGranted || coarseGranted;
    }


    public void solicitarPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED) {
                onNotificacionesPermitidas();
            } else {
                notificationsPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        } else {
            onNotificacionesPermitidas();
        }
    }

    private void onNotificacionesPermitidas() {
        Toast.makeText(this, "Avisos de eventos activados", Toast.LENGTH_SHORT).show();
    }

    public void solicitarPermisoUbicacion() {
        boolean fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (fineGranted || coarseGranted) {
            onUbicacionPermitida();
        } else {
            locationPermissionLauncher.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    private void onUbicacionPermitida() {
        Toast.makeText(this, "Ubicación concedida para el mapa", Toast.LENGTH_SHORT).show();
        // FusedLocationProviderClient PARA MOSTRAR EL MAPA Y CENTRARLO
    }

    private void onUbicacionDenegada() {
        Toast.makeText(this,"Sin ubicación: el mapa mostrará los eventos sin centrarse en tu posición",Toast.LENGTH_SHORT).show();
        // MARCADORES DE EVENTOS
    }
    private void mostrarDialogoAjustes(String tituloPermiso, String mensaje) {
        new AlertDialog.Builder(this).setTitle(tituloPermiso + " desactivado").setMessage(mensaje + "\n\nPuedes activarlo manualmente en los ajustes de la aplicación.").setPositiveButton("Abrir ajustes", (dialog, which) -> {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            Uri uri = Uri.fromParts("package", getPackageName(), null);
                intent.setData(uri);
                startActivity(intent);
            }).setNegativeButton("Cerrar", null).show();
    }

    public void comprobarWifiYMostrarAviso() {
        if (hayConexion()) {
            ocultarAvisoArriba();
        } else {
            mostrarAvisoDesdeArriba();
        }
    }

    private boolean hayConexion() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        Network redActiva = cm.getActiveNetwork();
        if(redActiva == null) {
            return false;
        }
        NetworkCapabilities capacidad = cm.getNetworkCapabilities(redActiva);
        if(capacidad == null) {
            return false;
        }
        boolean esWifi = capacidad.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        boolean tieneInternet = capacidad.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        boolean estaValidada = capacidad.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);

        return tieneInternet && estaValidada;
    }

    public void mostrarAvisoDesdeArriba() {
        if (avisoSinWifi == null) {
            return;
        }

        // REINICIA TEMPORIZADOR 5S
        avisoHandler.removeCallbacks(ocultarAvisoRunnable);

        if (avisoSinWifi.getVisibility() != View.VISIBLE) {
            avisoSinWifi.setVisibility(View.VISIBLE);
            avisoSinWifi.setAlpha(0f);
            avisoSinWifi.setTranslationY(-120f);
            avisoSinWifi.animate().translationY(0f).alpha(1f).setDuration(300).start();
        }

        avisoHandler.postDelayed(ocultarAvisoRunnable, DURACION_AVISO_MS);
    }

    public void ocultarAvisoArriba() {
        avisoHandler.removeCallbacks(ocultarAvisoRunnable);

        if (avisoSinWifi == null || avisoSinWifi.getVisibility() != View.VISIBLE) {
            return;
        }
        avisoSinWifi.animate().cancel();
        avisoSinWifi.animate().translationY(-120f).alpha(0f).setDuration(250).withEndAction(() -> {
            avisoSinWifi.setVisibility(View.GONE);
            avisoSinWifi.setTranslationY(0f);
            avisoSinWifi.setAlpha(1f);
        }).start();
    }

    @Override
    protected void onDestroy() {
        avisoHandler.removeCallbacks(ocultarAvisoRunnable);
        super.onDestroy();
    }
}