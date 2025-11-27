package aragon.unam.mx.sqlite

import android.content.ContentValues
import android.database.sqlite.SQLiteException
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast

class MainActivity : AppCompatActivity() {
    // Declaración de las variables para los componentes de la UI (campos de texto).
    // Se usan tipos nulables para mayor seguridad y evitar crashes si no se encuentran las vistas.
    private var etCodigo: EditText? = null
    private var etDescripcion: EditText? = null
    private var etPrecio: EditText? = null
    // Declaración del objeto que nos ayudará a crear y gestionar la base de datos.
    private lateinit var admin: AdminSQLiteOpenHelper

    // El método onCreate se ejecuta cuando la actividad es creada.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Se establece el layout (la interfaz gráfica) para esta actividad.
        setContentView(R.layout.activity_main)

        // Se inicializan las variables de la UI, enlazándolas con sus IDs del archivo XML.
        etCodigo = findViewById(R.id.et_codigo)
        etDescripcion = findViewById(R.id.et_descripcion)
        etPrecio = findViewById(R.id.et_precio)
        val btnAlta = findViewById<Button>(R.id.btn_alta)
        val btnConsultaPorCodigo = findViewById<Button>(R.id.btn_consulta_por_codigo)
        val btnBajaPorCodigo = findViewById<Button>(R.id.btn_baja_por_codigo)
        val btnModificacion = findViewById<Button>(R.id.btn_modificacion)

        // Se inicializa el helper de la base de datos.
        // La versión se cambia a 2 para forzar la actualización de la base de datos (se ejecuta onUpgrade).
        admin = AdminSQLiteOpenHelper(this, "administracion", null, 2)

        // ---- Lógica para el botón de ALTA ----
        btnAlta.setOnClickListener {
            // Se obtienen los textos de los EditText. El operador '?.' asegura que no se llame a .text si el EditText es nulo.
            val codigoStr = etCodigo?.text.toString()
            val descripcionStr = etDescripcion?.text.toString()
            val precioStr = etPrecio?.text.toString()

            // Se valida que ningún campo esté vacío.
            if (codigoStr.isEmpty() || descripcionStr.isEmpty() || precioStr.isEmpty()) {
                Toast.makeText(this, "Debe completar todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener // Termina la ejecución del listener si un campo está vacío.
            }

            try {
                // Se abre la base de datos en modo escritura.
                val bd = admin.writableDatabase
                // Se crea un objeto para agrupar los valores que se van a insertar.
                val registro = ContentValues().apply {
                    put("codigo", codigoStr.toInt()) // Se convierte el código a entero.
                    put("descripcion", descripcionStr)
                    put("precio", precioStr.toDouble()) // Se convierte el precio a doble.
                }
                // Se inserta el nuevo registro en la tabla "articulos".
                bd.insertOrThrow("articulos", null, registro)

                // Se limpian los campos de texto después de la inserción.
                etCodigo?.setText("")
                etDescripcion?.setText("")
                etPrecio?.setText("")
                // Se muestra un mensaje de confirmación.
                Toast.makeText(this, "Se cargaron los datos del artículo", Toast.LENGTH_SHORT).show()

            } catch (e: SQLiteException) {
                // Se captura cualquier error de la base de datos (ej: código duplicado).
                Toast.makeText(this, "Error al insertar: ${e.message}", Toast.LENGTH_SHORT).show()
            } catch (e: java.lang.NumberFormatException) {
                // Se captura el error si el usuario ingresa texto no numérico en código o precio.
                Toast.makeText(this, "El código y el precio deben ser numéricos", Toast.LENGTH_SHORT).show()
            }
        }

        // ---- Lógica para el botón de CONSULTA ----
        btnConsultaPorCodigo.setOnClickListener {
            val codigoStr = etCodigo?.text.toString()
            // Se valida que el campo de código no esté vacío.
            if (codigoStr.isEmpty()) {
                Toast.makeText(this, "Debe ingresar un código", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            try {
                // Se abre la base de datos en modo lectura.
                val bd = admin.readableDatabase
                // Se ejecuta una consulta SQL para buscar el artículo por código.
                // El '?' es un parámetro que se reemplaza de forma segura por el valor en arrayOf().
                bd.rawQuery("select descripcion,precio from articulos where codigo=?", arrayOf(codigoStr)).use { fila ->
                    // El bloque 'use' asegura que el cursor (fila) se cierre automáticamente.
                    if (fila.moveToFirst()) {
                        // Si se encuentra un resultado, se llenan los campos de descripción y precio.
                        etDescripcion?.setText(fila.getString(0)) // El índice 0 es la primera columna (descripcion).
                        etPrecio?.setText(fila.getString(1))      // El índice 1 es la segunda columna (precio).
                    } else {
                        // Si no se encuentra, se limpian los campos y se notifica al usuario.
                        etDescripcion?.setText("")
                        etPrecio?.setText("")
                        Toast.makeText(this, "No existe un artículo con dicho código", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: SQLiteException) {
                Toast.makeText(this, "Error al consultar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        // ---- Lógica para el botón de BAJA ----
        btnBajaPorCodigo.setOnClickListener {
            val codigoStr = etCodigo?.text.toString()
            if (codigoStr.isEmpty()) {
                Toast.makeText(this, "Debe ingresar un código", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            try {
                val bd = admin.writableDatabase
                // Se elimina el registro de la tabla "articulos" que coincida con el código.
                val cant = bd.delete("articulos", "codigo=?", arrayOf(codigoStr))

                // Se limpian los campos de texto.
                etCodigo?.setText("")
                etDescripcion?.setText("")
                etPrecio?.setText("")

                if (cant == 1) {
                    // Si 'cant' es 1, significa que se borró una fila.
                    Toast.makeText(this, "Se borró el artículo con dicho código", Toast.LENGTH_SHORT).show()
                } else {
                    // Si es 0, no se encontró el artículo.
                    Toast.makeText(this, "No existe un artículo con dicho código", Toast.LENGTH_SHORT).show()
                }
            } catch (e: SQLiteException) {
                Toast.makeText(this, "Error al borrar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        // ---- Lógica para el botón de MODIFICACIÓN ----
        btnModificacion.setOnClickListener {
            val codigoStr = etCodigo?.text.toString()
            val descripcionStr = etDescripcion?.text.toString()
            val precioStr = etPrecio?.text.toString()

            // Se valida que todos los campos estén llenos para poder modificar.
            if (codigoStr.isEmpty() || descripcionStr.isEmpty() || precioStr.isEmpty()) {
                Toast.makeText(this, "Debe completar todos los campos para modificar", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            try {
                val bd = admin.writableDatabase
                val registro = ContentValues().apply {
                    // Se preparan los nuevos valores para descripción y precio.
                    put("descripcion", descripcionStr)
                    put("precio", precioStr.toDouble())
                }
                // Se actualiza el registro en la tabla "articulos" que coincida con el código.
                val cant = bd.update("articulos", registro, "codigo=?", arrayOf(codigoStr))

                if (cant == 1) {
                    // Si 'cant' es 1, la modificación fue exitosa.
                    Toast.makeText(this, "Se modificaron los datos", Toast.LENGTH_SHORT).show()
                } else {
                    // Si es 0, no se encontró el artículo para modificar.
                    Toast.makeText(this, "No existe un artículo con el código ingresado", Toast.LENGTH_SHORT).show()
                }
            } catch (e: SQLiteException) {
                 Toast.makeText(this, "Error al modificar: ${e.message}", Toast.LENGTH_SHORT).show()
            } catch (e: java.lang.NumberFormatException) {
                // Se valida que el precio sea un número válido.
                Toast.makeText(this, "El precio debe ser numérico", Toast.LENGTH_SHORT).show()
            }
        }
    }


    override fun onDestroy() {
        // Se cierra la conexión a la base de datos para liberar recursos y evitar fugas de memoria.
        admin.close()
        super.onDestroy()
    }
}