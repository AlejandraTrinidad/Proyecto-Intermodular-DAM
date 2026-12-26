package com.example.proyectodam;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.net.Uri;
import android.util.Log;
import android.view.View;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GestorMultimediaEvento {
    private static final String TAG = "MEDIA_EVENTO";
    private static final String PREFS_NOMBRE = "recuerdos_eventos_kpop";
    private static final String CLAVE_FOTO = "foto_";
    private static final String CLAVE_VIDEO = "video_";
    private static final String CLAVE_META = "meta_";
    private static final String CLAVE_INDICE = "indice_recuerdos";
    private static final String CLAVE_CACHE_API = "cache_eventos_api_json";

    private final Context appContext;
    private final SharedPreferences prefs;

    public GestorMultimediaEvento(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NOMBRE, Context.MODE_PRIVATE);
    }

    public String construirClaveEvento(String idEvento, String titulo, String fecha) {
        String base = (idEvento != null && !idEvento.trim().isEmpty())
                ? idEvento.trim()
                : (titulo + "_" + fecha);
        return "evento_" + base.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
    }

    private File obtenerCarpetaEvento(String claveEvento) {
        File dir = new File(appContext.getFilesDir(), "recuerdos/" + claveEvento);
        if (!dir.exists() && !dir.mkdirs()) {
            Log.w(TAG, "No se pudo crear carpeta para " + claveEvento);
        }
        return dir;
    }

    public File obtenerArchivoFotoFinal(String claveEvento) {
        return new File(obtenerCarpetaEvento(claveEvento), "foto.jpg");
    }

    public File obtenerArchivoVideoFinal(String claveEvento) {
        return new File(obtenerCarpetaEvento(claveEvento), "video.mp4");
    }

    public Uri crearUriTemporalFoto(String claveEvento) {
        try {
            File cacheDir = new File(appContext.getCacheDir(), "multimedia");
            if (!cacheDir.exists() && !cacheDir.mkdirs()) {
                Log.w(TAG, "No se pudo crear cache multimedia");
            }
            File temporal = new File(cacheDir, claveEvento + "_temp.jpg");
            return FileProvider.getUriForFile(
                    appContext,
                    appContext.getPackageName() + ".fileprovider",
                    temporal
            );
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "Error generando FileProvider URI de foto", e);
            return null;
        }
    }

    public Uri crearUriTemporalVideo(String claveEvento) {
        try {
            File cacheDir = new File(appContext.getCacheDir(), "multimedia");
            if (!cacheDir.exists() && !cacheDir.mkdirs()) {
                Log.w(TAG, "No se pudo crear cache multimedia");
            }
            File temporal = new File(cacheDir, claveEvento + "_temp.mp4");
            return FileProvider.getUriForFile(
                    appContext,
                    appContext.getPackageName() + ".fileprovider",
                    temporal
            );
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "Error generando FileProvider URI de video", e);
            return null;
        }
    }

    public Uri obtenerUriParaReproducir(File archivo) {
        if (archivo == null || !archivo.exists()) {
            return null;
        }
        try {
            return FileProvider.getUriForFile(
                    appContext,
                    appContext.getPackageName() + ".fileprovider",
                    archivo
            );
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "Error creando URI de lectura", e);
            return null;
        }
    }

    public boolean procesarYGuardarFoto(String claveEvento, Uri uriOrigen, String etiquetaEvento) {
        if (uriOrigen == null) {
            return false;
        }

        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = appContext.getContentResolver().openInputStream(uriOrigen)) {
                if (is == null) {
                    return false;
                }
                BitmapFactory.decodeStream(is, null, bounds);
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = calcularInSampleSize(bounds, 1280, 1280);

            Bitmap original;
            try (InputStream is = appContext.getContentResolver().openInputStream(uriOrigen)) {
                if (is == null) {
                    return false;
                }
                original = BitmapFactory.decodeStream(is, null, opts);
            }

            if (original == null) {
                Log.e(TAG, "No se pudo decodificar el Bitmap");
                return false;
            }

            Bitmap procesada = aplicarEstiloKpop(original, etiquetaEvento);
            if (procesada != original) {
                original.recycle();
            }

            File destino = obtenerArchivoFotoFinal(claveEvento);
            try (FileOutputStream out = new FileOutputStream(destino)) {
                boolean ok = procesada.compress(Bitmap.CompressFormat.JPEG, 80, out);
                out.flush();
                if (ok) {
                    guardarRutaFoto(claveEvento, destino.getAbsolutePath());
                }
                return ok;
            } finally {
                procesada.recycle();
            }
        } catch (IOException | OutOfMemoryError e) {
            Log.e(TAG, "Error procesando foto para " + claveEvento, e);
            return false;
        }
    }

    private int calcularInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        int height = options.outHeight;
        int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            int halfHeight = height / 2;
            int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return Math.max(1, inSampleSize);
    }

    private Bitmap aplicarEstiloKpop(Bitmap base, String etiquetaEvento) {
        Bitmap salida = Bitmap.createBitmap(base.getWidth(), base.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(salida);

        ColorMatrix cm = new ColorMatrix(new float[]{
                1.05f, 0f,    0.08f, 0f, -6f,
                0f,    0.96f, 0.04f, 0f, -6f,
                0.10f, 0f,    1.10f, 0f,  4f,
                0f,    0f,    0f,    1f,  0f
        });
        Paint paintFiltro = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintFiltro.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(base, 0f, 0f, paintFiltro);

        if (etiquetaEvento != null && !etiquetaEvento.trim().isEmpty()) {
            Paint paintTexto = new Paint(Paint.ANTI_ALIAS_FLAG);
            paintTexto.setColor(Color.argb(190, 255, 255, 255));
            paintTexto.setTextSize(Math.max(28f, salida.getWidth() * 0.026f));
            paintTexto.setShadowLayer(6f, 0f, 2f, Color.BLACK);
            float margen = salida.getWidth() * 0.03f;
            canvas.drawText(etiquetaEvento.trim(), margen, salida.getHeight() - margen, paintTexto);
        }

        return salida;
    }

    public boolean guardarVideoDesdeUri(String claveEvento, Uri uriOrigen) {
        if (uriOrigen == null) {
            return false;
        }
        File destino = obtenerArchivoVideoFinal(claveEvento);
        try (InputStream in = appContext.getContentResolver().openInputStream(uriOrigen);
             FileOutputStream out = new FileOutputStream(destino)) {
            if (in == null) {
                return false;
            }
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = in.read(buffer)) != -1) {
                out.write(buffer, 0, leidos);
            }
            out.flush();
            guardarRutaVideo(claveEvento, destino.getAbsolutePath());
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Error guardando video para " + claveEvento, e);
            return false;
        }
    }

    public void guardarRutaFoto(String claveEvento, String ruta) {
        prefs.edit().putString(CLAVE_FOTO + claveEvento, ruta).apply();
    }

    public String obtenerRutaFoto(String claveEvento) {
        String ruta = prefs.getString(CLAVE_FOTO + claveEvento, null);
        if (ruta != null && new File(ruta).exists()) {
            return ruta;
        }
        return null;
    }

    public void guardarRutaVideo(String claveEvento, String ruta) {
        prefs.edit().putString(CLAVE_VIDEO + claveEvento, ruta).apply();
    }

    public String obtenerRutaVideo(String claveEvento) {
        String ruta = prefs.getString(CLAVE_VIDEO + claveEvento, null);
        if (ruta != null && new File(ruta).exists()) {
            return ruta;
        }
        return null;
    }

    public void animarPulsoBoton(View boton) {
        if (boton == null) {
            return;
        }
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(boton, View.SCALE_X, 1f, 1.12f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(boton, View.SCALE_Y, 1f, 1.12f, 1f);
        scaleX.setDuration(300);
        scaleY.setDuration(300);
        scaleX.start();
        scaleY.start();
    }

    public void guardarMetadatosEvento(String claveEvento, String id, String titulo, String grupo, String ciudad, String fecha) {
        try {
            String grupoFinal = (grupo != null && !grupo.trim().isEmpty())
                    ? grupo.trim()
                    : obtenerGrupoGuardado(claveEvento);
            JSONObject obj = new JSONObject();
            obj.put("clave", claveEvento);
            obj.put("id", id != null ? id : "");
            obj.put("titulo", titulo != null ? titulo : "Evento K-Pop");
            obj.put("grupo", grupo != null ? grupo : "");
            obj.put("ciudad", ciudad != null ? ciudad : "");
            obj.put("fecha", fecha != null ? fecha : "");

            Set<String> indice = new HashSet<>(
                    prefs.getStringSet(CLAVE_INDICE, new HashSet<>())
            );
            indice.add(claveEvento);

            prefs.edit()
                    .putString(CLAVE_META + claveEvento, obj.toString())
                    .putStringSet(CLAVE_INDICE, indice)
                    .apply();
        } catch (JSONException e) {
            Log.e(TAG, "Error guardando metadatos de " + claveEvento, e);
        }
    }

    public List<EventoKpop> obtenerEventosConRecuerdo() {
        List<EventoKpop> resultado = new ArrayList<>();
        Set<String> indice = prefs.getStringSet(CLAVE_INDICE, Collections.emptySet());

        for (String clave : indice) {
            String raw = prefs.getString(CLAVE_META + clave, null);
            if (raw == null) continue;

            boolean tieneFoto = obtenerRutaFoto(clave) != null;
            boolean tieneVideo = obtenerRutaVideo(clave) != null;
            if (!tieneFoto && !tieneVideo) continue;

            try {
                JSONObject obj = new JSONObject(raw);
                EventoKpop evento = new EventoKpop();
                String idStr = obj.optString("id", "");
                try {
                    evento.setId(Integer.parseInt(idStr));
                } catch (NumberFormatException ignored) {
                }
                evento.setTitulo(obj.optString("titulo", "Evento K-Pop"));
                evento.setGrupo(obj.optString("grupo", ""));
                evento.setCiudad(obj.optString("ciudad", ""));
                evento.setFecha(obj.optString("fecha", ""));
                resultado.add(evento);
            } catch (JSONException e) {
                Log.e(TAG, "Error leyendo metadatos de " + clave, e);
            }
        }
        return resultado;
    }

    public void guardarCacheEventosApi(List<EventoKpop> eventos) {
        if (eventos == null) return;
        JSONArray arr = new JSONArray();
        for (EventoKpop e : eventos) {
            if (e == null) continue;
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", String.valueOf(e.getId()));
                obj.put("titulo", e.getTitulo() != null ? e.getTitulo() : "");
                obj.put("grupo", e.getGrupo() != null ? e.getGrupo() : "");
                obj.put("ciudad", e.getCiudad() != null ? e.getCiudad() : "");
                obj.put("fecha", e.getFecha() != null ? e.getFecha() : "");
                obj.put("latitud", e.getLatitud());
                obj.put("longitud", e.getLongitud());
                arr.put(obj);
            } catch (JSONException ex) {
                Log.e(TAG, "Error serializando evento en caché", ex);
            }
        }
        prefs.edit().putString(CLAVE_CACHE_API, arr.toString()).apply();
    }

    public List<EventoKpop> obtenerCacheEventosApi() {
        List<EventoKpop> resultado = new ArrayList<>();
        String raw = prefs.getString(CLAVE_CACHE_API, null);
        if (raw == null || raw.isEmpty()) return resultado;

        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) continue;
                EventoKpop e = new EventoKpop();
                String idStr = obj.optString("id", "");
                try {
                    e.setId(Integer.parseInt(idStr));
                } catch (NumberFormatException ignored) {
                }
                e.setTitulo(obj.optString("titulo", ""));
                e.setGrupo(obj.optString("grupo", ""));
                e.setCiudad(obj.optString("ciudad", ""));
                e.setFecha(obj.optString("fecha", ""));
                e.setLatitud(obj.optDouble("latitud", 0.0));
                e.setLongitud(obj.optDouble("longitud", 0.0));
                resultado.add(e);
            }
        } catch (JSONException ex) {
            Log.e(TAG, "Error leyendo caché de eventos API", ex);
        }
        return resultado;
    }

    public String obtenerGrupoGuardado(String claveEvento) {
        if (claveEvento == null || claveEvento.trim().isEmpty()) {
            return "";
        }
        String raw = prefs.getString(CLAVE_META + claveEvento, null);
        if (raw == null) {
            return "";
        }
        try {
            return new JSONObject(raw).optString("grupo", "");
        } catch (JSONException e) {
            Log.e(TAG, "Error leyendo grupo de " + claveEvento, e);
            return "";
        }
    }

    public String buscarClavePorEvento(String idEvento, String titulo, String fecha) {
        String idLimpio = idEvento != null ? idEvento.trim() : "";
        String tituloLimpio = titulo != null ? titulo.trim() : "";
        String fechaLimpia = fecha != null ? fecha.trim() : "";

        Set<String> indice = prefs.getStringSet(CLAVE_INDICE, Collections.emptySet());

        if (!idLimpio.isEmpty() && !"0".equals(idLimpio)) {
            String candidataId = construirClaveEvento(idLimpio, tituloLimpio, fechaLimpia);
            if (prefs.contains(CLAVE_META + candidataId) || indice.contains(candidataId)) {
                return candidataId;
            }
        }

        for (String clave : indice) {
            String raw = prefs.getString(CLAVE_META + clave, null);
            if (raw == null) continue;
            try {
                JSONObject obj = new JSONObject(raw);
                String metaId = obj.optString("id", "").trim();
                if (!idLimpio.isEmpty() && !"0".equals(idLimpio) && idLimpio.equals(metaId)) {
                    return clave;
                }
            } catch (JSONException e) {
                Log.e(TAG, "Error leyendo meta por id en " + clave, e);
            }
        }
        
        if (!tituloLimpio.isEmpty()) {
            for (String clave : indice) {
                String raw = prefs.getString(CLAVE_META + clave, null);
                if (raw == null) continue;
                try {
                    JSONObject obj = new JSONObject(raw);
                    String metaTitulo = obj.optString("titulo", "").trim();
                    String metaFecha = obj.optString("fecha", "").trim();
                    if (metaTitulo.equalsIgnoreCase(tituloLimpio) && metaFecha.equals(fechaLimpia)) {
                        return clave;
                    }
                } catch (JSONException e) {
                    Log.e(TAG, "Error leyendo meta por titulo en " + clave, e);
                }
            }
        }

        return construirClaveEvento(idLimpio, tituloLimpio, fechaLimpia);
    }
}