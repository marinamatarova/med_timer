// MedTimer.kt
import com.beust.jcommander.JCommander
import com.beust.jcommander.Parameter
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MedTimer {
    @Parameter(names = ["--add"])
    private var addName: String? = null

    @Parameter(names = ["--dosage"])
    private var dosage: String? = null

    @Parameter(names = ["--interval"])
    private var interval: Int? = null

    @Parameter(names = ["--take"])
    private var takeName: String? = null

    @Parameter(names = ["--list"])
    private var list: Boolean = false

    @Parameter(names = ["--export-json"])
    private var exportJson: String? = null

    @Parameter(names = ["--export-csv"])
    private var exportCsv: String? = null

    @Parameter(names = ["--export-txt"])
    private var exportTxt: String? = null

    data class Medicine(val name: String, val dosage: String, val interval_hours: Int, val last_taken: String)

    private val dataFile = "meds.json"
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val type = object : TypeToken<MutableList<Medicine>>() {}.type
    private val meds = mutableListOf<Medicine>()

    private fun load() {
        val f = File(dataFile)
        if (!f.exists()) return
        try {
            val json = f.readText()
            val list = gson.fromJson<MutableList<Medicine>>(json, type)
            meds.addAll(list)
        } catch (e: Exception) { /* ignore */ }
    }

    private fun save() {
        val json = gson.toJson(meds)
        File(dataFile).writeText(json)
    }

    private fun nextTake(m: Medicine): LocalDateTime {
        val last = Instant.parse(m.last_taken).atZone(ZoneId.systemDefault()).toLocalDateTime()
        return last.plusHours(m.interval_hours.toLong())
    }

    private fun status(m: Medicine): Pair<String, String> {
        val now = LocalDateTime.now()
        val next = nextTake(m)
        val diff = java.time.Duration.between(now, next).seconds
        return if (diff <= 0) {
            if (diff < -7200) "просрочено" to "\u001B[31m"
            else "пора" to "\u001B[33m"
        } else {
            if (diff < 3600) "скоро" to "\u001B[36m"
            else "ок" to "\u001B[32m"
        }
    }

    private fun addMed(name: String, dosage: String, interval: Int) {
        if (meds.any { it.name.equals(name, ignoreCase = true) }) {
            println("\u001B[31mЛекарство '$name' уже существует.\u001B[0m")
            return
        }
        val med = Medicine(name, dosage, interval, Instant.now().toString())
        meds.add(med)
        save()
        println("\u001B[32mЛекарство '$name' добавлено.\u001B[0m")
    }

    private fun takeMed(name: String) {
        val idx = meds.indexOfFirst { it.name.equals(name, ignoreCase = true) }
        if (idx == -1) {
            println("\u001B[31mЛекарство '$name' не найдено.\u001B[0m")
            return
        }
        meds[idx] = meds[idx].copy(last_taken = Instant.now().toString())
        save()
        println("\u001B[32mПриём '$name' отмечен.\u001B[0m")
    }

    private fun listMeds() {
        if (meds.isEmpty()) {
            println("\u001B[33mНет лекарств.\u001B[0m")
            return
        }
        println("\u001B[36m💊 Список лекарств:\u001B[0m")
        for (m in meds) {
            val next = nextTake(m)
            val (status, color) = status(m)
            println("  $color${m.name}\u001B[0m | ${m.dosage} | интервал ${m.interval_hours} ч | след. приём: ${next.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))} | статус: $color$status\u001B[0m")
        }
    }

    private fun exportJson(filename: String) {
        val json = gson.toJson(meds)
        File(filename).writeText(json)
        println("\u001B[32mЭкспортировано в $filename (JSON)\u001B[0m")
    }

    private fun exportCsv(filename: String) {
        File(filename).printWriter().use { pw ->
            pw.println("name,dosage,interval_hours,last_taken")
            for (m in meds) {
                pw.println("${m.name},${m.dosage},${m.interval_hours},${m.last_taken}")
            }
        }
        println("\u001B[32mЭкспортировано в $filename (CSV)\u001B[0m")
    }

    private fun exportTxt(filename: String) {
        File(filename).printWriter().use { pw ->
            for (m in meds) {
                val next = nextTake(m)
                pw.println("${m.name} | ${m.dosage} | интервал ${m.interval_hours} ч | последний приём: ${m.last_taken} | следующий: ${next.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)}")
            }
        }
        println("\u001B[32mЭкспортировано в $filename (TXT)\u001B[0m")
    }

    fun run() {
        load()
        when {
            addName != null -> {
                if (dosage == null || interval == null) {
                    System.err.println("\u001B[31mДля добавления лекарства требуются --dosage и --interval\u001B[0m")
                    System.exit(1)
                }
                addMed(addName!!, dosage!!, interval!!)
            }
            takeName != null -> takeMed(takeName!!)
            list -> listMeds()
            exportJson != null -> exportJson(exportJson!!)
            exportCsv != null -> exportCsv(exportCsv!!)
            exportTxt != null -> exportTxt(exportTxt!!)
            else -> println("Используйте --help для справки.")
        }
    }
}

fun main(args: Array<String>) {
    val timer = MedTimer()
    JCommander.newBuilder().addObject(timer).build().parse(*args)
    timer.run()
}
