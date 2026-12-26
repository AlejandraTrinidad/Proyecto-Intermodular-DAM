package com.example.proyectodam;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.os.BundleCompat;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.io.File;

public class BottomSheetRecuerdoEvento extends BottomSheetDialogFragment {

    private static final String TAG = "MEDIA_EVENTO";

    private static final String ARG_ID = "arg_id";
    private static final String ARG_TITULO = "arg_titulo";
    private static final String ARG_CIUDAD = "arg_ciudad";
    private static final String ARG_FECHA = "arg_fecha";

    private static final String STATE_URI_FOTO = "state_uri_foto";
    private static final String STATE_URI_VIDEO = "state_uri_video";

    private GestorMultimediaEvento gestor;
    private String idEvento;
    private String claveEvento;
    private String tituloEvento;
    private String ciudadEvento;
    private String fechaEvento;
    private String etiquetaEvento;
    private Uri uriFotoTemporal;
    private Uri uriVideoTemporal;

    private ImageView ivFotoRecuerdo;
    private VideoView vvVideoRecuerdo;
    private MediaController mediaController;
    private TextView tvSinVideo;
    private TextView tvEstadoRecuerdo;
    private Button btnCapturarFoto;
    private Button btnCapturarVideo;
    private Button btnPlayPauseVideo;

    private boolean videoListo = false;

    // VARIABLES ANIMACIÓN
    private final Handler handlerProgreso = new Handler(Looper.getMainLooper());
    private ClipDrawable drawableProgreso;

    public static BottomSheetRecuerdoEvento nuevaInstancia(String id, String titulo, String ciudad, String fecha) {
        BottomSheetRecuerdoEvento fragment = new BottomSheetRecuerdoEvento();
        Bundle args = new Bundle();
        args.putString(ARG_ID, id);
        args.putString(ARG_TITULO, titulo);
        args.putString(ARG_CIUDAD, ciudad);
        args.putString(ARG_FECHA, fecha);
        fragment.setArguments(args);
        return fragment;
    }

    // LAUNCHER DE FOTO CON FILEPROVIDER
    private final ActivityResultLauncher<Uri> launcherFoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> {
                if (!isAdded()) return;
                if (ok && uriFotoTemporal != null) {
                    boolean procesada = gestor.procesarYGuardarFoto(claveEvento, uriFotoTemporal, etiquetaEvento);
                    if (procesada) {
                        persistirMetadatosActuales();
                        cargarFotoGuardada();
                        Toast.makeText(requireContext(), "Foto guardada en tu recuerdo", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "No se pudo procesar la foto", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Log.w(TAG, "Captura de foto cancelada o fallida");
                }
            });

    // LAUNCHER DE VIDEO CON AUDIO
    private final ActivityResultLauncher<Uri> launcherVideo =
            registerForActivityResult(new ActivityResultContracts.CaptureVideo(), ok -> {
                if (!isAdded()) return;
                if (ok && uriVideoTemporal != null) {
                    boolean guardado = gestor.guardarVideoDesdeUri(claveEvento, uriVideoTemporal);
                    if (guardado) {
                        persistirMetadatosActuales();
                        prepararVideoGuardado();
                        Toast.makeText(requireContext(), "Vídeo guardado en tu recuerdo", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "No se pudo guardar el vídeo", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Log.w(TAG, "Captura de vídeo cancelada o fallida");
                }
            });

    // PERMISOS EN TIEMPO DE EJECUCION PARA CAMARA Y AUDIO DEL VIDEO
    private final ActivityResultLauncher<String[]> launcherPermisos =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), resultado -> {
                if (!isAdded()) return;
                boolean camaraOk = Boolean.TRUE.equals(resultado.get(Manifest.permission.CAMERA));
                if (camaraOk) {
                    Toast.makeText(requireContext(), "Permisos concedidos, pulsa de nuevo", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), "Necesitas permiso de cámara para el recuerdo", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_recuerdo_evento, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        gestor = new GestorMultimediaEvento(requireContext());

        Bundle args = getArguments();
        idEvento = args != null ? args.getString(ARG_ID, "") : "";
        tituloEvento = args != null ? args.getString(ARG_TITULO, "Evento K-Pop") : "Evento K-Pop";
        ciudadEvento = args != null ? args.getString(ARG_CIUDAD, "") : "";
        fechaEvento = args != null ? args.getString(ARG_FECHA, "") : "";

        if (savedInstanceState != null) {
            uriFotoTemporal = BundleCompat.getParcelable(savedInstanceState, STATE_URI_FOTO, Uri.class);
            uriVideoTemporal = BundleCompat.getParcelable(savedInstanceState, STATE_URI_VIDEO, Uri.class);
        }

        claveEvento = gestor.buscarClavePorEvento(idEvento, tituloEvento, fechaEvento);
        etiquetaEvento = (tituloEvento + (ciudadEvento.isEmpty() ? "" : " · " + ciudadEvento)).trim();

        TextView tvTitulo = view.findViewById(R.id.tvTituloRecuerdoEvento);
        tvEstadoRecuerdo = view.findViewById(R.id.tvEstadoRecuerdo);
        ivFotoRecuerdo = view.findViewById(R.id.ivFotoRecuerdo);
        vvVideoRecuerdo = view.findViewById(R.id.vvVideoRecuerdo);
        tvSinVideo = view.findViewById(R.id.tvSinVideo);
        btnCapturarFoto = view.findViewById(R.id.btnCapturarFoto);
        btnCapturarVideo = view.findViewById(R.id.btnCapturarVideo);
        btnPlayPauseVideo = view.findViewById(R.id.btnPlayPauseVideo);

        tvTitulo.setText(tituloEvento);

        configurarReproductorVideo();
        cargarFotoGuardada();
        prepararVideoGuardado();
        configurarProgresoBotonVideo();

        btnCapturarFoto.setOnClickListener(v -> {
            gestor.animarPulsoBoton(v);
            if (!asegurarPermisosCaptura()) return;
            uriFotoTemporal = gestor.crearUriTemporalFoto(claveEvento);
            if (uriFotoTemporal != null) {
                launcherFoto.launch(uriFotoTemporal);
            }
        });

        btnCapturarVideo.setOnClickListener(v -> {
            gestor.animarPulsoBoton(v);
            if (!asegurarPermisosCaptura()) return;
            uriVideoTemporal = gestor.crearUriTemporalVideo(claveEvento);
            if (uriVideoTemporal != null) {
                launcherVideo.launch(uriVideoTemporal);
            } else {
                Toast.makeText(requireContext(), "No se pudo preparar el archivo de vídeo", Toast.LENGTH_SHORT).show();
            }
        });

        btnPlayPauseVideo.setOnClickListener(v -> {
            gestor.animarPulsoBoton(v);
            if (!videoListo || vvVideoRecuerdo == null) {
                Toast.makeText(requireContext(), "El vídeo aún se está preparando", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                if (vvVideoRecuerdo.isPlaying()) {
                    vvVideoRecuerdo.pause();
                    detenerSeguimientoProgreso(false);
                    btnPlayPauseVideo.setText("Reproducir vídeo");
                } else {
                    vvVideoRecuerdo.start();
                    iniciarSeguimientoProgreso();
                    btnPlayPauseVideo.setText("Pausar vídeo");
                }
            } catch (IllegalStateException e) {
                Log.e(TAG, "Error de estado al controlar VideoView", e);
                Toast.makeText(requireContext(), "No se pudo reproducir el vídeo", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void persistirMetadatosActuales() {
        if (gestor == null || claveEvento == null) return;
        String grupoGuardado = gestor.obtenerGrupoGuardado(claveEvento);
        gestor.guardarMetadatosEvento(
                claveEvento,
                idEvento,
                tituloEvento,
                grupoGuardado,
                ciudadEvento,
                fechaEvento
        );
    }

    private boolean asegurarPermisosCaptura() {
        boolean camara = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
        boolean audio = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        if (camara && audio) {
            return true;
        }
        launcherPermisos.launch(new String[]{
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO
        });
        return false;
    }

    private void cargarFotoGuardada() {
        String rutaFoto = gestor.obtenerRutaFoto(claveEvento);
        if (rutaFoto != null && ivFotoRecuerdo != null) {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(rutaFoto, bounds);

            int req = 1080;
            int sample = 1;
            while ((bounds.outHeight / sample) > req && (bounds.outWidth / sample) > req) {
                sample *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = Math.max(1, sample);
            Bitmap bmp = BitmapFactory.decodeFile(rutaFoto, opts);
            if (bmp != null) {
                ivFotoRecuerdo.setImageBitmap(bmp);
                tvEstadoRecuerdo.setText("Recuerdo guardado en almacenamiento privado");
            }
        }
    }

    private void configurarReproductorVideo() {
        if (vvVideoRecuerdo == null) return;
        mediaController = new MediaController(requireContext());
        mediaController.setAnchorView(vvVideoRecuerdo);
        vvVideoRecuerdo.setMediaController(mediaController);

        vvVideoRecuerdo.setOnPreparedListener(mp -> {
            videoListo = true;
            if (btnPlayPauseVideo != null) {
                btnPlayPauseVideo.setEnabled(true);
            }
            mp.setOnInfoListener((mediaPlayer, what, extra) -> {
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && tvSinVideo != null) {
                    tvSinVideo.setVisibility(View.GONE);
                }
                return false;
            });
        });

        vvVideoRecuerdo.setOnCompletionListener(mp -> {
            detenerSeguimientoProgreso(true);
            if (btnPlayPauseVideo != null) {
                btnPlayPauseVideo.setText("Reproducir vídeo");
            }
            if (vvVideoRecuerdo != null) {
                vvVideoRecuerdo.seekTo(0);
            }
        });

        vvVideoRecuerdo.setOnErrorListener((mp, what, extra) -> {
            Log.e(TAG, "Error reproduciendo vídeo. what=" + what + " extra=" + extra);
            videoListo = false;
            detenerSeguimientoProgreso(true);
            if (btnPlayPauseVideo != null) {
                btnPlayPauseVideo.setEnabled(false);
            }
            if (isAdded()) {
                Toast.makeText(requireContext(), "Error al reproducir el vídeo", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
    }

    private void prepararVideoGuardado() {
        String rutaVideo = gestor.obtenerRutaVideo(claveEvento);
        if (rutaVideo != null && vvVideoRecuerdo != null) {
            videoListo = false;
            if (tvSinVideo != null) tvSinVideo.setVisibility(View.GONE);
            vvVideoRecuerdo.setVideoURI(Uri.fromFile(new File(rutaVideo)));
            if (btnPlayPauseVideo != null) {
                btnPlayPauseVideo.setEnabled(false);
                btnPlayPauseVideo.setText("Reproducir vídeo");
            }
        } else {
            videoListo = false;
            if (tvSinVideo != null) tvSinVideo.setVisibility(View.VISIBLE);
            if (btnPlayPauseVideo != null) {
                btnPlayPauseVideo.setEnabled(false);
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (uriFotoTemporal != null) outState.putParcelable(STATE_URI_FOTO, uriFotoTemporal);
        if (uriVideoTemporal != null) outState.putParcelable(STATE_URI_VIDEO, uriVideoTemporal);
    }

    @Override
    public void onPause() {
        super.onPause();
        if (vvVideoRecuerdo != null && vvVideoRecuerdo.isPlaying()) {
            vvVideoRecuerdo.pause();
            detenerSeguimientoProgreso(false);
            if (btnPlayPauseVideo != null) {
                btnPlayPauseVideo.setText("Reproducir vídeo");
            }
        } else {
            detenerSeguimientoProgreso(false);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        detenerSeguimientoProgreso(true);
        if (mediaController != null) {
            mediaController.hide();
            mediaController.setAnchorView(null);
            mediaController = null;
        }
        if (vvVideoRecuerdo != null) {
            vvVideoRecuerdo.stopPlayback();
            vvVideoRecuerdo.setMediaController(null);
            vvVideoRecuerdo.setVideoURI(null);
            vvVideoRecuerdo = null;
        }
        ivFotoRecuerdo = null;
        tvSinVideo = null;
        tvEstadoRecuerdo = null;
        btnCapturarFoto = null;
        btnCapturarVideo = null;
        btnPlayPauseVideo = null;
        drawableProgreso = null;
    }

    private void configurarProgresoBotonVideo() {
        if (btnPlayPauseVideo == null) return;
        Drawable bg = btnPlayPauseVideo.getBackground();
        if (bg instanceof LayerDrawable) {
            Drawable item = ((LayerDrawable) bg).findDrawableByLayerId(android.R.id.progress);
            if (item instanceof ClipDrawable) {
                drawableProgreso = (ClipDrawable) item;
                drawableProgreso.setLevel(0);
            }
        }
    }

    private void actualizarNivelProgresoBoton(int nivel) {
        if (drawableProgreso != null) {
            drawableProgreso.setLevel(nivel);
        }
    }

    private void iniciarSeguimientoProgreso() {
        handlerProgreso.removeCallbacks(runnableProgreso);
        handlerProgreso.post(runnableProgreso);
    }

    private void detenerSeguimientoProgreso(boolean resetear) {
        handlerProgreso.removeCallbacks(runnableProgreso);
        if (resetear) {
            actualizarNivelProgresoBoton(0);
        }
    }

    private final Runnable runnableProgreso = new Runnable() {
        @Override
        public void run() {
            if (!isAdded() || vvVideoRecuerdo == null || btnPlayPauseVideo == null) return;

            if (videoListo && vvVideoRecuerdo.isPlaying()) {
                int duracion = vvVideoRecuerdo.getDuration();
                int actual = vvVideoRecuerdo.getCurrentPosition();
                if (duracion > 0) {
                    int nivel = Math.max(0, Math.min(10000, (int) ((actual * 10000L) / duracion)));
                    actualizarNivelProgresoBoton(nivel);
                }
                handlerProgreso.postDelayed(this, 60L);
            }
        }
    };
}