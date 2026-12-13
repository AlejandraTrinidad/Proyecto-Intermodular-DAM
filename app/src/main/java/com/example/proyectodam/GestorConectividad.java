package com.example.proyectodam;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

public class GestorConectividad {

    public interface ListenerRed {
        void onRedDisponible();
        void onRedNoDisponible();
    }

    private ConnectivityManager connectivityManager;
    private ListenerRed listener;
    private ConnectivityManager.NetworkCallback networkCallback;

    private Handler mHandler;



    public GestorConectividad(Context context, ListenerRed listener) {
        this.listener = listener;
        this.connectivityManager = (ConnectivityManager) context.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
        this.mHandler = new Handler(Looper.getMainLooper());
    }

    public void iniciarObservacion() {
        if(connectivityManager != null && networkCallback == null) {
            networkCallback = new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(@NonNull Network network) {
                    super.onAvailable(network);
                    mHandler.post(() -> {
                        if(listener != null) {
                            listener.onRedDisponible();
                        }
                    });
                }

                @Override
                public void onLost(@NonNull Network network) {
                    super.onLost(network);
                    mHandler.post(() -> {
                        if(listener != null) {
                            listener.onRedNoDisponible();
                        }
                    });
                }

                @Override
                public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities networkCapabilities) {
                    super.onCapabilitiesChanged(network, networkCapabilities);
                    boolean tieneInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)  && networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
                    mHandler.post( () -> {
                        if (listener != null) {
                            if (tieneInternet) {
                                listener.onRedDisponible();
                            } else {
                                listener.onRedNoDisponible();
                            }
                        }
                    });
                }
            };
            connectivityManager.registerDefaultNetworkCallback(networkCallback);
        } else {
            return;
        }
    }
    public void detenerObservacion() {
        if(connectivityManager != null && networkCallback != null) {
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback);
            } catch(Exception ignored) {

            }
            networkCallback = null;
        }
    }
}
