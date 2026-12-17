package com.irontrack.app.domain

import java.util.Locale

/** App language, chosen in Settings. */
enum class Language(val code: String, val label: String, val locale: Locale) {
    ES("es", "Español", Locale.forLanguageTag("es-ES")),
    EN("en", "English", Locale.forLanguageTag("en-GB")),
    ;

    companion object {
        fun of(raw: String?): Language? = entries.firstOrNull { it.name == raw }

        /** English when the device is in English, Spanish otherwise. */
        fun fromDevice(locale: Locale = Locale.getDefault()): Language = if (locale.language == "en") EN else ES
    }
}

/**
 * Translations. The UI is written in Spanish and every user-visible text goes through [tr],
 * which looks up the English version when the app is in English. Texts with values use
 * `%s` placeholders. I18nTest checks that every `tr("…")` in the source has an English entry.
 *
 * Muscle group names are stored in the database in Spanish; they are translated when shown.
 */
object I18n {
    @Volatile
    var language: Language = Language.ES

    val locale: Locale get() = language.locale

    fun tr(es: String, vararg args: Any?): String {
        val pattern = if (language == Language.EN) EN[es] ?: es else es
        return if (args.isEmpty()) pattern else String.format(locale, pattern, *args)
    }

    val EN: Map<String, String> = mapOf(
        // Common
        "Volver" to "Back",
        "Editar" to "Edit",
        "Eliminar" to "Delete",
        "GUARDAR" to "SAVE",
        "CANCELAR" to "CANCEL",
        "ELIMINAR" to "DELETE",
        "CERRAR" to "CLOSE",
        "ENTENDIDO" to "GOT IT",
        "IMPORTAR" to "IMPORT",
        "Sin comparar" to "No comparison",
        "Hoy" to "Today",
        "Ayer" to "Yesterday",
        "Esta semana" to "This week",
        "Semana pasada" to "Last week",
        "Sem. del %s" to "Week of %s",
        "serie" to "set",
        "series" to "sets",
        "día" to "day",
        "días" to "days",
        "sesión" to "session",
        "sesiones" to "sessions",
        "ejercicio" to "exercise",
        "ejercicios" to "exercises",
        "nivel %s" to "level %s",

        // Muscle groups (stored in Spanish)
        "Pecho" to "Chest",
        "Espalda" to "Back",
        "Pierna anterior" to "Front leg",
        "Pierna posterior" to "Back leg",
        "Piernas" to "Legs",
        "Hombros" to "Shoulders",
        "Bíceps" to "Biceps",
        "Tríceps" to "Triceps",
        "Core" to "Core",
        "Cardio" to "Cardio",
        "Otros" to "Other",

        // Exercise types, equipment and cardio fields
        "Peso" to "Weight",
        "Peso corporal" to "Body weight",
        "Tiempo" to "Time",
        "Barra" to "Barbell",
        "Mancuernas" to "Dumbbells",
        "Máquina" to "Machine",
        "Polea" to "Cable",
        "Otro" to "Other",
        "Cinta" to "Treadmill",
        "Elíptica" to "Elliptical",
        "Remo" to "Rower",
        "Bicicleta" to "Bike",
        "Escaladora" to "Stair climber",
        "Otra" to "Other",
        "NIVEL" to "LEVEL",
        "SEG" to "SEC",

        // Metrics, comparisons and records
        "Peso máx." to "Max weight",
        "Lastre máx." to "Max added weight",
        "1RM estimado" to "Estimated 1RM",
        "Volumen" to "Volume",
        "Tiempo total" to "Total time",
        "Reps totales" to "Total reps",
        "Mejor tiempo" to "Best time",
        "Mejor serie" to "Best set",
        "Distancia" to "Distance",
        "Semana anterior" to "Previous week",
        "Hace 4 semanas" to "4 weeks ago",
        "Primera semana" to "First week",
        "Peso máximo" to "Max weight",
        "Lastre máximo" to "Max added weight",
        "Volumen en una sesión" to "Volume in one session",
        "Reps en una serie" to "Reps in one set",
        "Sesión más larga" to "Longest session",
        "Distancia en una sesión" to "Distance in one session",

        // Home screen
        "Más opciones" to "More options",
        "Exportar datos" to "Export data",
        "Importar datos" to "Import data",
        "Ajustes" to "Settings",
        "EJERCICIO" to "EXERCISE",
        "TODOS" to "ALL",
        "Aún no hay ejercicios" to "No exercises yet",
        "Pulsa «+ EJERCICIO» para añadir tu primer ejercicio y asignarlo a los días de tu rutina." to
            "Tap “+ EXERCISE” to add your first exercise and assign it to your routine days.",
        "Día sin ejercicios" to "No exercises yet",
        "No hay ejercicios asignados al %s." to "No exercises assigned to %s.",
        "AÑADIR EJERCICIOS A ESTE DÍA" to "ADD EXERCISES TO THIS DAY",
        "¿Importar copia de seguridad?" to "Import backup?",
        "La copia contiene %s y %s." to "The backup contains %s and %s.",
        "Sustituirá TODOS tus datos actuales. Si quieres conservarlos, expórtalos antes." to
            "It will replace ALL your current data. Export it first if you want to keep it.",
        "¿Eliminar %s?" to "Delete %s?",
        "Se borrará también todo su historial de series." to "All its set history will be deleted too.",
        "Todos los ejercicios" to "All exercises",
        "Hoy · %s" to "Today · %s",
        "Día %s" to "Day %s",
        "DÍAS DE ENTRENAMIENTO" to "TRAINING DAYS",
        "Días que entrenas a la semana, sin contar los de descanso. La pantalla principal muestra una pestaña por día." to
            "Days you train per week, rest days not counted. The home screen shows one tab per day.",
        "Los ejercicios de los días que quites no se borran: siguen en TODOS." to
            "Exercises on days you remove are not deleted: they stay in ALL.",
        "ORDENAR" to "REORDER",
        "ORGANIZAR" to "ORGANIZE",
        "Sin día" to "No day",
        "Último: %s" to "Last: %s",
        "Sin registros" to "No logs",
        "✓ HECHO" to "✓ DONE",
        "%s MÁX" to "%s MAX",
        "MEJOR SERIE" to "BEST SET",
        "MEJOR TIEMPO" to "BEST TIME",
        "TIEMPO" to "TIME",
        "Ejercicios del %s" to "%s exercises",
        "CREAR EJERCICIO NUEVO" to "CREATE NEW EXERCISE",
        "Nuevo ejercicio" to "New exercise",
        "Editar ejercicio" to "Edit exercise",
        "Nombre (p. ej. Press banca)" to "Name (e.g. Bench press)",
        "SE MIDE POR" to "MEASURED BY",
        "MÁQUINA" to "MACHINE",
        "MATERIAL" to "EQUIPMENT",
        "GRUPO MUSCULAR" to "MUSCLE GROUP",
        "DÍAS DE LA RUTINA" to "ROUTINE DAYS",
        "ESTA SEMANA" to "THIS WEEK",
        "= que la sem. pasada" to "= same as last week",
        "%s vs. sem. pasada" to "%s vs. last week",
        "Ocultar detalle" to "Hide details",
        "Ver detalle" to "Show details",
        "GRUPO" to "GROUP",
        "ESTA" to "THIS",
        "PASADA" to "LAST",
        "Volumen (ejercicios con peso): %s esta semana · %s la pasada" to
            "Volume (weight exercises): %s this week · %s last week",
        "Orden del %s" to "%s order",
        "Subir %s" to "Move %s up",
        "Bajar %s" to "Move %s down",
        "Copia de seguridad guardada" to "Backup saved",
        "No se pudo guardar la copia" to "Could not save the backup",
        "No se pudo leer el archivo" to "Could not read the file",
        "Datos importados: %s" to "Data imported: %s",
        "No se pudieron importar los datos" to "Could not import the data",

        // Backup errors
        "El archivo es demasiado grande." to "The file is too large.",
        "No es una copia de IronTrack." to "This is not an IronTrack backup.",
        "Esta copia es de una versión más nueva de IronTrack. Actualiza la app." to
            "This backup comes from a newer version of IronTrack. Update the app.",
        "La copia tiene demasiados ejercicios." to "The backup has too many exercises.",
        "La copia tiene demasiados registros de peso." to "The backup has too many body weight entries.",
        "El archivo está dañado o no es una copia de IronTrack." to "The file is damaged or is not an IronTrack backup.",
        "La copia contiene una fecha no válida." to "The backup contains an invalid date.",
        "La copia tiene demasiadas sesiones en «%s»." to "The backup has too many sessions in “%s”.",
        "La copia tiene demasiadas series en «%s»." to "The backup has too many sets in “%s”.",

        // Exercise detail
        "ENTRENO" to "WORKOUT",
        "PROGRESO" to "PROGRESS",
        "HISTORIAL" to "HISTORY",
        "Ejercicio no encontrado" to "Exercise not found",
        "REPETIR SESIÓN ANTERIOR (%s)" to "REPEAT PREVIOUS SESSION (%s)",
        "No hay series registradas este día. Pulsa «+ SERIE» para empezar y toca el número de cada serie al completarla." to
            "No sets logged on this day. Tap “+ SET” to start, and tap each set's number when you finish it.",
        "− SERIE" to "− SET",
        "SERIE" to "SET",
        "🏆 ¡NUEVO RÉCORD!" to "🏆 NEW RECORD!",
        "Notas del día" to "Day notes",
        "Ej.: agarre estrecho, molestia en el hombro…" to "E.g. narrow grip, shoulder discomfort…",
        "Día anterior" to "Previous day",
        "Día siguiente" to "Next day",
        "SESIÓN ANTERIOR · %s" to "PREVIOUS SESSION · %s",
        "Serie %s" to "Set %s",
        "Hecha" to "Done",
        "Pendiente" to "Pending",
        "Quitar serie" to "Remove set",
        "⚙ CONFIGURACIÓN DE LA MÁQUINA" to "⚙ MACHINE SETUP",
        "Toca para apuntar la altura del asiento, el respaldo…" to "Tap to note the seat height, backrest…",
        "Editar configuración" to "Edit setup",
        "Configuración de la máquina" to "Machine setup",
        "Ej.: Asiento 4 · Respaldo 2 · Agarre medio" to "E.g. Seat 4 · Backrest 2 · Medium grip",
        "HECHAS" to "DONE",
        "MÁX" to "MAX",
        "1RM EST." to "EST. 1RM",
        "VOLUMEN" to "VOLUME",
        "LASTRE MÁX" to "MAX ADDED",
        "MEJOR" to "BEST",
        "DISTANCIA" to "DISTANCE",
        "Todavía no hay sesiones registradas." to "No sessions logged yet.",
        "máx %s" to "max %s",
        "mejor %s reps" to "best %s reps",
        "mejor %s" to "best %s",
        "total %s" to "total %s",
        "Serie %s:  %s" to "Set %s:  %s",

        // Progress tab
        "Registra series y márcalas como hechas (✓) para ver tu progreso semana a semana." to
            "Log sets and tick them as done (✓) to see your week-by-week progress.",
        "ÚLTIMA SEMANA" to "LAST WEEK",
        "ÚLTIMAS %s SEMANAS" to "LAST %s WEEKS",
        "Récords personales" to "Personal records",
        "Semana a semana" to "Week by week",
        "COMPARAR CON" to "COMPARE WITH",
        "💪 ¡Estás progresando! Sigue así." to "💪 You're making progress! Keep it up.",
        "Te mantienes. Prueba a subir un poco el peso o las reps." to
            "Holding steady. Try adding a little weight or a few reps.",
        "Has bajado respecto a esa semana. ¡A recuperar!" to "You're down on that week. Time to bounce back!",
        "Necesitas al menos dos semanas con registros para comparar." to "You need at least two weeks of logs to compare.",
        "No hay registros tan antiguos para esta comparación." to "There are no logs that old for this comparison.",
        "FUERZA RELATIVA" to "RELATIVE STRENGTH",
        "Tu 1RM estimado de la última semana (%s) entre tu peso corporal (%s)." to
            "Your estimated 1RM from the last week (%s) divided by your body weight (%s).",

        // Body weight
        "HOY" to "TODAY",
        "ACTUALIZAR PESO DE HOY" to "UPDATE TODAY'S WEIGHT",
        "GUARDAR PESO DE HOY" to "SAVE TODAY'S WEIGHT",
        "ACTUAL" to "CURRENT",
        "VS. HACE 1 MES" to "VS. 1 MONTH AGO",
        "VS. INICIO" to "VS. START",
        "Historial" to "History",
        "Borrar registro" to "Delete entry",
        "PESO · ÚLTIMOS %s REGISTROS" to "WEIGHT · LAST %s ENTRIES",
        "Registra tu peso de vez en cuando (por ejemplo, una vez por semana, en ayunas) para ver su evolución y tu fuerza relativa en cada ejercicio." to
            "Log your weight now and then (for example once a week, before breakfast) to see how it changes and your relative strength in each exercise.",

        // Settings
        "UNIDAD DE PESO" to "WEIGHT UNIT",
        "Kilogramos (kg)" to "Kilograms (kg)",
        "Libras (lb)" to "Pounds (lb)",
        "Los pesos se guardan siempre en kg; esto solo cambia cómo se muestran y se escriben." to
            "Weights are always stored in kg; this only changes how they are shown and typed.",
        "IDIOMA" to "LANGUAGE",
        "VERSIÓN" to "VERSION",
        "VER NOVEDADES DE ESTA VERSIÓN" to "SEE WHAT'S NEW IN THIS VERSION",

        // Updates
        "Descargando la versión %s…" to "Downloading version %s…",
        "Versión %s disponible. Permite a IronTrack instalar actualizaciones." to
            "Version %s available. Allow IronTrack to install updates.",
        "PERMITIR" to "ALLOW",
        "Versión %s lista para instalar." to "Version %s ready to install.",
        "INSTALAR" to "INSTALL",
        "REINTENTAR" to "RETRY",
        "Ver novedades" to "What's new",
        "Novedades de la versión %s" to "What's new in version %s",
        "No se pudo instalar la actualización" to "Could not install the update",
        "No se pudo descargar la actualización" to "Could not download the update",
    )
}

/** Shortcut for [I18n.tr]. */
fun tr(es: String, vararg args: Any?): String = I18n.tr(es, *args)
