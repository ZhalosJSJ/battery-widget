package com.fotogasto.app.datos

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

/** SQLite local, en el almacenamiento privado de la app. */
class BaseDatos(context: Context) : SQLiteOpenHelper(context, "gastos.db", null, 2) {

    override fun onConfigure(db: SQLiteDatabase) = db.setForeignKeyConstraintsEnabled(true)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE tags (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL)")
        db.execSQL(
            """CREATE TABLE gastos (
                id INTEGER PRIMARY KEY,
                centavos INTEGER NOT NULL,
                dia INTEGER NOT NULL,
                tag_id INTEGER REFERENCES tags(id) ON DELETE SET NULL,
                nota TEXT NOT NULL,
                foto TEXT
            )""",
        )
        crearHojas(db)
    }

    private fun crearHojas(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE hojas (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL)")
        db.execSQL("ALTER TABLE gastos ADD COLUMN hoja_id INTEGER REFERENCES hojas(id) ON DELETE SET NULL")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) crearHojas(db)
    }

    fun tags(): List<Tag> = readableDatabase.rawQuery("SELECT id, nombre FROM tags", null)
        .leer { Tag(it.getLong(0), it.getString(1)) }

    fun hojas(): List<Hoja> = readableDatabase.rawQuery("SELECT id, nombre FROM hojas ORDER BY id DESC", null)
        .leer { Hoja(it.getLong(0), it.getString(1)) }

    /** Del más reciente al más antiguo. */
    fun gastos(): List<Gasto> = readableDatabase
        .rawQuery("SELECT id, centavos, dia, tag_id, nota, foto, hoja_id FROM gastos ORDER BY dia DESC, id DESC", null)
        .leer {
            Gasto(
                id = it.getLong(0),
                centavos = it.getLong(1),
                fecha = LocalDate.ofEpochDay(it.getLong(2)),
                tagId = if (it.isNull(3)) null else it.getLong(3),
                nota = it.getString(4),
                foto = it.getString(5),
                hojaId = if (it.isNull(6)) null else it.getLong(6),
            )
        }

    /** Inserta si el id es 0; si no, actualiza. */
    fun guardar(gasto: Gasto) {
        val valores = ContentValues().apply {
            put("centavos", gasto.centavos)
            put("dia", gasto.fecha.toEpochDay())
            put("tag_id", gasto.tagId)
            put("nota", gasto.nota)
            put("foto", gasto.foto)
            put("hoja_id", gasto.hojaId)
        }
        if (gasto.id == 0L) writableDatabase.insertOrThrow("gastos", null, valores)
        else writableDatabase.update("gastos", valores, "id = ?", arrayOf(gasto.id.toString()))
    }

    fun borrarGasto(id: Long) {
        writableDatabase.delete("gastos", "id = ?", arrayOf(id.toString()))
    }

    fun crearTag(nombre: String): Long = crear("tags", nombre)
    fun crearHoja(nombre: String): Long = crear("hojas", nombre)
    fun renombrarTag(id: Long, nombre: String) = renombrar("tags", id, nombre)
    fun renombrarHoja(id: Long, nombre: String) = renombrar("hojas", id, nombre)

    /** Los gastos del tag no se borran: quedan "Sin tag". */
    fun borrarTag(id: Long) {
        writableDatabase.delete("tags", "id = ?", arrayOf(id.toString()))
    }

    /** Los gastos de la hoja no se borran: vuelven a la hoja mensual. */
    fun borrarHoja(id: Long) {
        writableDatabase.delete("hojas", "id = ?", arrayOf(id.toString()))
    }

    private fun crear(tabla: String, nombre: String): Long =
        writableDatabase.insertOrThrow(tabla, null, ContentValues().apply { put("nombre", nombre) })

    private fun renombrar(tabla: String, id: Long, nombre: String) {
        writableDatabase.update(tabla, ContentValues().apply { put("nombre", nombre) }, "id = ?", arrayOf(id.toString()))
    }

    private fun <T> Cursor.leer(fila: (Cursor) -> T): List<T> = use {
        buildList { while (moveToNext()) add(fila(this@leer)) }
    }
}
