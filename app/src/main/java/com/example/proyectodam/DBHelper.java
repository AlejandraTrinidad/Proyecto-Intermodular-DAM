package com.example.proyectodam;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.proyectodam.modelos.Grupo;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DBHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "kpop_hub.db";
    private static final int DB_VERSION = 1;
    private final Context context;

    public DBHelper(Context context) {
        super(context, "notas.db", null, DB_VERSION);
        this.context = context;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS usuario (\n" +
                "    usuario_id INTEGER PRIMARY KEY AUTOINCREMENT,\n" +
                "    nombre TEXT NOT NULL UNIQUE,\n" +
                "    contrasena TEXT NOT NULL,\n" +
                "    puntos INTEGER NOT NULL DEFAULT 0\n" +
                ");\n");
        db.execSQL("CREATE TABLE IF NOT EXISTS grupo (\n" +
                "    grupo_id INTEGER PRIMARY KEY AUTOINCREMENT,\n" +
                "    nombre TEXT NOT NULL,\n" +
                "    letras_logo TEXT,\n" +
                "    imagen_grupo TEXT,\n" +
                "    fecha_debut TEXT,\n" +
                "    agencia TEXT,\n" +
                "    categoria TEXT\n" +
                ");\n");
        db.execSQL("CREATE TABLE IF NOT EXISTS componente (\n" +
                "    componente_id INTEGER PRIMARY KEY AUTOINCREMENT,\n" +
                "    grupo_id INTEGER NOT NULL,\n" +
                "    nombre TEXT NOT NULL,\n" +
                "    rol TEXT,\n" +
                "    fecha_nacimiento TEXT,\n" +
                "    FOREIGN KEY (grupo_id) REFERENCES grupo(grupo_id) ON DELETE CASCADE\n" +
                ");\n");

        db.execSQL("CREATE TABLE IF NOT EXISTS carta (\n" +
                "    carta_id INTEGER PRIMARY KEY AUTOINCREMENT,\n" +
                "    componente_id INTEGER NOT NULL,\n" +
                "    rareza TEXT NOT NULL,\n" +
                "    imagen_carta TEXT,\n" +
                "    FOREIGN KEY (componente_id) REFERENCES componente(componente_id) ON DELETE CASCADE\n" +
                ");\n");
        db.execSQL("CREATE TABLE IF NOT EXISTS usuario_grupos_desbloqueados (\n" +
                "    usuario_id INTEGER NOT NULL,\n" +
                "    grupo_id INTEGER NOT NULL,\n" +
                "    PRIMARY KEY (usuario_id, grupo_id),\n" +
                "    FOREIGN KEY (usuario_id) REFERENCES usuario(usuario_id) ON DELETE CASCADE,\n" +
                "    FOREIGN KEY (grupo_id) REFERENCES grupo(grupo_id) ON DELETE CASCADE\n" +
                ");\n");
        db.execSQL("CREATE TABLE IF NOT EXISTS usuario_cartas_desbloqueadas (\n" +
                "    usuario_id INTEGER NOT NULL,\n" +
                "    carta_id INTEGER NOT NULL,\n" +
                "    cantidad INTEGER NOT NULL DEFAULT 1,\n" +
                "    PRIMARY KEY (usuario_id, carta_id),\n" +
                "    FOREIGN KEY (usuario_id) REFERENCES usuario(usuario_id) ON DELETE CASCADE,\n" +
                "    FOREIGN KEY (carta_id) REFERENCES carta(carta_id) ON DELETE CASCADE\n" +
                ");\n");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS usuario_cartas_desbloqueadas");
        db.execSQL("DROP TABLE IF EXISTS usuario_grupos_desbloqueados");
        db.execSQL("DROP TABLE IF EXISTS carta");
        db.execSQL("DROP TABLE IF EXISTS componente");
        db.execSQL("DROP TABLE IF EXISTS grupo");
        db.execSQL("DROP TABLE IF EXISTS usuario");
        onCreate(db);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    private String obtenerNombreDrawable(int resId) {
        if (resId == 0 || context == null) return null;
        try {
            return context.getResources().getResourceEntryName(resId);
        } catch (Exception e) {
            return null;
        }
    }

    public long insertarGrupo(Grupo grupo) {
        if(grupo == null) {
            return -1;
        }

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("nombre", grupo.getNombre());
        values.put("letras_logo", obtenerNombreDrawable(grupo.getLetras_logo()));
        values.put("imagen_grupo", obtenerNombreDrawable(grupo.getImagen_grupo()));
        String fechaDebutTexto = (grupo.getFecha_debut() != null) ? grupo.getFecha_debut().toString() : null;
        values.put("fecha_debut", fechaDebutTexto);
        values.put("agencia", grupo.getAgencia());
        List<String> categorias = grupo.getCategoria();
        String categoriasTexto = (categorias != null && !categorias.isEmpty()) ? String.join(",", categorias) : "";

        values.put("categoria", categoriasTexto);

        return db.insert("grupo", null, values);

    }

    public List<Grupo> listas() {
        List<Grupo> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM grupo", null);
        try {
            int idGrupoId = c.getColumnIndexOrThrow("grupo_id");
            int idNombre = c.getColumnIndexOrThrow("nombre");
            int idLetrasLogo = c.getColumnIndexOrThrow("letras_logo");
            int idImagenGrupo = c.getColumnIndexOrThrow("imagen_grupo");
            int idFechaDebut = c.getColumnIndexOrThrow("fecha_debut");
            int idAgencia = c.getColumnIndexOrThrow("agencia");
            int idCategoria = c.getColumnIndexOrThrow("categoria");

            while (c.moveToNext()) {
                int grupoId = c.getInt(idGrupoId);
                String nombre = c.getString(idNombre);
                int letrasLogo = obtenerIdDrawable(c.getString(idLetrasLogo));
                int imagenGrupo = obtenerIdDrawable(c.getString(idImagenGrupo));
                String fechaDebut = c.getString(idFechaDebut);
                String agencia = c.getString(idAgencia);

                String categoriaTexto = c.getString(idCategoria);
                List<String> categorias = new ArrayList<>();
                if (categoriaTexto != null && !categoriaTexto.trim().isEmpty()) {
                    categorias.addAll(Arrays.asList(categoriaTexto.split(",")));
                }

                LocalDate fechaDebutDate = null;
                if (fechaDebut != null && !fechaDebut.trim().isEmpty()) {
                    try {
                        fechaDebutDate = LocalDate.parse(fechaDebut.trim());
                    } catch (DateTimeParseException e) {
                        fechaDebutDate = null;
                    }
                }

                Grupo grupo = new Grupo(grupoId, nombre, letrasLogo, categorias, imagenGrupo, fechaDebutDate, agencia);
                lista.add(grupo);
            }
        } finally {
            c.close();
        }
        return lista;
    }

    private int obtenerIdDrawable(String nombreDrawable) {
        if (nombreDrawable == null || nombreDrawable.trim().isEmpty() || context == null) {
            return 0;
        }
        return context.getResources().getIdentifier(
                nombreDrawable.trim(),
                "drawable",
                context.getPackageName()
        );
    }
    public int actualizarGrupo(Grupo grupo) {
        if (grupo == null || grupo.getGrupoID() <= 0) {
            return 0;
        }

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("nombre", grupo.getNombre());
        values.put("letras_logo", obtenerNombreDrawable(grupo.getLetras_logo()));
        values.put("imagen_grupo", obtenerNombreDrawable(grupo.getImagen_grupo()));

        String fechaDebutTexto = (grupo.getFecha_debut() != null)
                ? grupo.getFecha_debut().toString()
                : null;
        values.put("fecha_debut", fechaDebutTexto);
        values.put("agencia", grupo.getAgencia());

        List<String> categorias = grupo.getCategoria();
        String categoriasTexto = (categorias != null && !categorias.isEmpty())
                ? String.join(",", categorias)
                : "";
        values.put("categoria", categoriasTexto);

        String whereClause = "grupo_id = ?";
        String[] whereArgs = { String.valueOf(grupo.getGrupoID()) };

        return db.update("grupo", values, whereClause, whereArgs);
    }

    public int eliminarGrupo(int grupoId) {
        if (grupoId <= 0) {
            return 0;
        }

        SQLiteDatabase db = this.getWritableDatabase();
        String whereClause = "grupo_id = ?";
        String[] whereArgs = { String.valueOf(grupoId) };

        return db.delete("grupo", whereClause, whereArgs);
    }


}
