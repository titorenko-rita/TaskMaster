import kotlin.random.Random
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException


data class Task(
    val id: Int,
    var title: String,
    var description: String,
    var priority: String,
    var dueDate: String,          // dd.MM.yyyy
    var isCompleted: Boolean,
    var category: String,
    val createdAt: String
)

val PRIORITIES = listOf("Низкий 🔵", "Средний 🟡", "Высокий 🟠", "Срочный 🔴")
val ANSI = mapOf(
    "reset" to "\u001B[0m",
    "dim" to "\u001B[2m",
    "bold" to "\u001B[1m",
    "red" to "\u001B[31m",
    "yellow" to "\u001B[33m",
    "blue" to "\u001B[34m",
    "magenta" to "\u001B[35m",
    "cyan" to "\u001B[36m"
)

val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

val tasks = mutableListOf<Task>()
val categories = mutableListOf("Работа", "Личное", "Учеба", "Здоровье", "Финансы")

fun pause(msg: String = "Нажмите Enter для продолжения...") {
    println()
    print(msg)
    readLine()
}

fun todayStr(): String = LocalDate.now().format(dateFmt)

fun parseDateOrNull(s: String): LocalDate? = try { LocalDate.parse(s, dateFmt) } catch (_: DateTimeParseException) { null }

fun readNonEmpty(prompt: String): String {
    while (true) {
        print(prompt)
        val s = readLine()?.trim() ?: ""
        if (s.isNotEmpty()) return s
        println("${ANSI["red"]}Поле не должно быть пустым${ANSI["reset"]}")
    }
}

fun readIntInRange(prompt: String, range: IntRange): Int {
    while (true) {
        print(prompt)
        val s = readLine()?.trim()
        val n = s?.toIntOrNull()
        if (n != null && n in range) return n
        println("${ANSI["red"]}Введите число ${range.first}..${range.last}${ANSI["reset"]}")
    }
}

fun readDate(prompt: String, allowEmptyForToday: Boolean = false): String {
    while (true) {
        print(prompt)
        val s = readLine()?.trim() ?: ""
        if (allowEmptyForToday && s.isEmpty()) return todayStr()
        val d = parseDateOrNull(s)
        if (d != null) return d.format(dateFmt)
        println("${ANSI["red"]}Дата должна быть в формате dd.MM.yyyy${ANSI["reset"]}")
    }
}

fun yesNo(prompt: String): Boolean {
    while (true) {
        print("$prompt (y/n): ")
        when (readLine()?.trim()?.lowercase()) {
            "y", "д", "да" -> return true
            "n", "н", "нет" -> return false
            else -> println("Ответьте y/n")
        }
    }
}

fun genId(): Int {
    var id: Int
    do id = Random.nextInt(1000, 9999) while (tasks.any { it.id == id })
    return id
}

fun priorityColor(p: String): String = when {
    p.contains("Срочный") -> ANSI["red"]!!
    p.contains("Высокий") -> ANSI["yellow"]!!
    p.contains("Средний") -> ANSI["cyan"]!!
    else -> ANSI["blue"]!!
}

fun String.caseContains(substr: String): Boolean =
    this.lowercase().contains(substr.lowercase())

fun LocalDate.isOverdue(): Boolean = this.isBefore(LocalDate.now())


// F1 — Создание задачи
fun createTask() {
    println("\n=== ДОБАВЛЕНИЕ НОВОЙ ЗАДАЧИ ===")
    val title = readNonEmpty("Введите название задачи: ")
    print("Введите описание (Enter — пропустить): ")
    val description = readLine()?.trim() ?: ""

    println("\nВыберите приоритет:")
    PRIORITIES.forEachIndexed { i, p -> println("${i + 1}. $p") }
    val pIdx = readIntInRange("Ваш выбор (1-4): ", 1..PRIORITIES.size) - 1
    val priority = PRIORITIES[pIdx]

    println("\nДоступные категории:")
    categories.forEachIndexed { i, c -> println("${i + 1}. $c") }
    println("${categories.size + 1}. Создать новую категорию")
    val cChoice = readIntInRange("Ваш выбор: ", 1..(categories.size + 1))
    val category = if (cChoice == categories.size + 1) {
        val newCat = readNonEmpty("Введите название новой категории: ")
        if (!categories.contains(newCat)) categories.add(newCat)
        newCat
    } else categories[cChoice - 1]

    val due = readDate("Введите дату выполнения (дд.мм.гггг) или Enter для сегодня: ", allowEmptyForToday = true)

    val task = Task(
        id = genId(),
        title = title,
        description = description,
        priority = priority,
        dueDate = due,
        isCompleted = false,
        category = category,
        createdAt = todayStr()
    )
    tasks.add(task)
    println("✅ Задача '${task.title}' добавлена с ID: ${task.id}")
}

// F2 — Просмотр задач (+ F6 фильтрация по статусу, группировка по категориям)
enum class StatusFilter { ALL, ACTIVE, DONE }

fun listTasks() {
    println("\n1) Все задачи\n2) Только активные\n3) Только выполненные")
    val f = when (readIntInRange("Фильтр (1-3): ", 1..3)) {
        2 -> StatusFilter.ACTIVE
        3 -> StatusFilter.DONE
        else -> StatusFilter.ALL
    }

    val filtered = tasks.filter {
        when (f) {
            StatusFilter.ALL -> true
            StatusFilter.ACTIVE -> !it.isCompleted
            StatusFilter.DONE -> it.isCompleted
        }
    }

    if (filtered.isEmpty()) {
        println("📭 Список задач пуст")
        pause(); return
    }

    // группировка по категориям
    val grouped = filtered.groupBy { it.category }
    var counter = 1
    grouped.toSortedMap().forEach { (cat, list) ->
        println("\n${ANSI["bold"]}🏷  Категория: $cat (${list.size})${ANSI["reset"]}")
        list.sortedWith(compareBy<Task> { it.isCompleted }.thenBy { it.dueDate }).forEach { t ->
            val mark = if (t.isCompleted) "✅" else "⏳"
            val color = priorityColor(t.priority)
            val dueLocal = parseDateOrNull(t.dueDate)!!
            val overdue = if (!t.isCompleted && dueLocal.isOverdue()) " ${ANSI["red"]}(просрочено)${ANSI["reset"]}" else ""
            println("${counter}. $mark [${t.id}] ${t.title}")
            if (t.description.isNotBlank()) println("   📄 ${t.description}")
            println("   ${ANSI["dim"]}Создана: ${t.createdAt} | Выполнить до: ${t.dueDate}$overdue${ANSI["reset"]}")
            println("   🎯 Приоритет: ${color}${t.priority}${ANSI["reset"]}")
            counter++
            println("   " + "-".repeat(60))
        }
    }
    pause()
}

// F3 — Редактирование (нельзя редактировать выполненные)
fun editTask() {
    println("\n=== РЕДАКТИРОВАНИЕ ЗАДАЧИ ===")
    val id = readIntInRange("Введите ID задачи: ", 1..999999)
    val task = tasks.find { it.id == id }
    if (task == null) {
        println("${ANSI["red"]}Задача с таким ID не найдена${ANSI["reset"]}")
        pause(); return
    }
    if (task.isCompleted) {
        println("${ANSI["yellow"]}Нельзя редактировать выполненную задачу${ANSI["reset"]}")
        pause(); return
    }

    println("Текущее название: ${task.title}")
    print("Новое название (Enter — оставить): ")
    readLine()?.takeIf { !it.isNullOrBlank() }?.let { task.title = it.trim() }

    println("Текущее описание: ${task.description.ifBlank { "(пусто)" }}")
    print("Новое описание (Enter — оставить): ")
    readLine()?.let { task.description = it.trim() }

// --- выбор приоритета ---
    println("\nВыберите приоритет:")
    PRIORITIES.forEachIndexed { i, p -> println("${i + 1}. $p") }
    println("${PRIORITIES.size + 1}. Оставить без изменений")
    val pChoice = readIntInRange("Ваш выбор: ", 1..(PRIORITIES.size + 1))
    if (pChoice in 1..PRIORITIES.size) {
        task.priority = PRIORITIES[pChoice - 1]
    }

// --- выбор категории ---
    println("\nКатегории:")
    categories.forEachIndexed { i, c -> println("${i + 1}. $c") }
    println("${categories.size + 1}. Создать новую")
    println("${categories.size + 2}. Оставить без изменений")
    val cChoice = readIntInRange("Ваш выбор: ", 1..(categories.size + 2))
    when (cChoice) {
        in 1..categories.size -> task.category = categories[cChoice - 1]
        categories.size + 1 -> {
            val newCat = readNonEmpty("Название новой категории: ")
            if (!categories.contains(newCat)) categories.add(newCat)
            task.category = newCat
        }
    }

    println("Текущая дата выполнения: ${task.dueDate}")
    print("Новая дата (dd.MM.yyyy) или Enter — оставить: ")
    val nd = readLine()?.trim() ?: ""
    if (nd.isNotEmpty()) {
        val d = parseDateOrNull(nd)
        if (d != null) task.dueDate = d.format(dateFmt)
        else println("${ANSI["red"]}Дата не изменена: неверный формат${ANSI["reset"]}")
    }

    println("✅ Изменения сохранены.")
    pause()
}

// F4 — Удаление (по ID, с подтверждением)
fun deleteTask() {
    println("\n=== УДАЛЕНИЕ ЗАДАЧИ ===")
    val id = readIntInRange("Введите ID задачи: ", 1..999999)
    val task = tasks.find { it.id == id }
    if (task == null) {
        println("${ANSI["red"]}Задача не найдена${ANSI["reset"]}")
        pause(); return
    }
    println("Удалить '${task.title}' [${task.id}]?")
    if (yesNo("Подтвердить удаление")) {
        tasks.remove(task)
        println("🗑  Задача удалена")
    } else println("Операция отменена")
    pause()
}

// F5 — Отметка о выполнении (и защита редактирования реализована в editTask)
fun completeTask() {
    println("\n=== ОТМЕТИТЬ ВЫПОЛНЕННОЙ ===")
    val id = readIntInRange("Введите ID задачи: ", 1..999999)
    val task = tasks.find { it.id == id }
    if (task == null) {
        println("${ANSI["red"]}Задача не найдена${ANSI["reset"]}")
        pause(); return
    }
    if (task.isCompleted) {
        println("😀 Эта задача уже выполнена.")
    } else {
        task.isCompleted = true
        println("✅ Задача '${task.title}' помечена как выполненная.")
    }
    pause()
}

// F7 + F8 — Поиск и фильтры + «просроченные»
fun searchAndFilter() {
    println(
        """
        |=== ПОИСК И ФИЛЬТРАЦИЯ ===
        |1. Поиск по названию/описанию
        |2. Фильтр по категории
        |3. Фильтр по приоритету
        |4. Просроченные задачи
        |5. Назад
        """.trimMargin()
    )
    when (readIntInRange("Выбор (1-5): ", 1..5)) {
        1 -> {
            val q = readNonEmpty("Введите строку поиска: ")
            val res = tasks.filter { it.title.caseContains(q) || it.description.caseContains(q) }
            showQuickList(res, "Результаты поиска")
        }
        2 -> {
            println("Доступные категории:")
            categories.forEachIndexed { i, c -> println("${i + 1}. $c") }
            val idx = readIntInRange("Выбор: ", 1..categories.size) - 1
            val res = tasks.filter { it.category == categories[idx] }
            showQuickList(res, "Категория: ${categories[idx]}")
        }
        3 -> {
            println("Приоритеты:")
            PRIORITIES.forEachIndexed { i, p -> println("${i + 1}. $p") }
            val idx = readIntInRange("Выбор: ", 1..PRIORITIES.size) - 1
            val res = tasks.filter { it.priority == PRIORITIES[idx] }
            showQuickList(res, "Приоритет: ${PRIORITIES[idx]}")
        }
        4 -> {
            val res = tasks.filter {
                !it.isCompleted && parseDateOrNull(it.dueDate)!!.isOverdue()
            }
            showQuickList(res, "Просроченные задачи")
        }
        else -> return
    }
}

fun showQuickList(list: List<Task>, title: String) {
    println("\n=== $title (${list.size}) ===")
    if (list.isEmpty()) println("Ничего не найдено")
    list.forEachIndexed { i, t ->
        val color = priorityColor(t.priority)
        val overdue = if (!t.isCompleted && parseDateOrNull(t.dueDate)!!.isOverdue())
            " ${ANSI["red"]}(просрочено)${ANSI["reset"]}" else ""
        val mark = if (t.isCompleted) "✅" else "⏳"
        println("${i + 1}. $mark [${t.id}] ${t.title} – ${color}${t.priority}${ANSI["reset"]} – до ${t.dueDate}$overdue")
    }
    pause()
}

// F9 + F10 — Статистика и аналитика
fun showStats() {
    val total = tasks.size
    val done = tasks.count { it.isCompleted }
    val active = total - done
    val percent = if (total == 0) 0.0 else (done * 100.0 / total)

    val byPriority = tasks.groupingBy { it.priority }.eachCount()
    val byCategory = tasks.groupingBy { it.category }.eachCount()
    val overdue = tasks.count { !it.isCompleted && parseDateOrNull(it.dueDate)!!.isOverdue() }

    println("\n=== СТАТИСТИКА ===")
    println("Всего задач: $total")
    println("Выполнено: $done")
    println("Активно: $active")
    println("Процент выполнения: ${"%.1f".format(percent)}%")
    println("\nРаспределение по приоритетам:")
    PRIORITIES.forEach { p ->
        val n = byPriority[p] ?: 0
        println(" - ${priorityColor(p)}$p${ANSI["reset"]}: $n")
    }
    println("\nРаспределение по категориям:")
    categories.sorted().forEach { c ->
        val n = byCategory[c] ?: 0
        println(" - $c: $n")
    }
    println("\nПросроченных (активных): $overdue")
    pause()
}

// Генерация примеров (для удобства проверки)
fun generateSamples() {
    val samples = listOf(
        "Купить хлеб" to "батон и багет",
        "Сделать дз по Kotlin" to "циклы/функции",
        "Тренировка" to "ягодицы и пресс 💪",
        "Оплатить интернет" to "",
        "Встретиться с Машей" to "кафе в 18:00"
    )
    repeat(6) {
        val (t, d) = samples.random()
        val cat = categories.random()
        val p = PRIORITIES.random()
        val offset = Random.nextInt(-3, 7) // часть задач будет просрочена
        val due = LocalDate.now().plusDays(offset.toLong()).format(dateFmt)
        tasks.add(
            Task(
                id = genId(),
                title = t,
                description = d,
                priority = p,
                dueDate = due,
                isCompleted = Random.nextBoolean() && offset >= 0,
                category = cat,
                createdAt = todayStr()
            )
        )
    }
    println("✨ Сгенерированы примерные задачи (${tasks.size} всего).")
    pause()
}


fun printMenu() {
    println("=================================================")
    println("          СИСТЕМА УПРАВЛЕНИЯ ЗАДАЧАМИ")
    println("=================================================")
    println("1. 📋 Показать все задачи")
    println("2. ➕ Добавить задачу")
    println("3. ✅ Отметить задачу выполненной")
    println("4. ✏️  Редактировать задачу")
    println("5. 🗑  Удалить задачу")
    println("6. 🔎 Поиск задач")
    println("7. 📊 Статистика")
    println("8. 🧪 Сгенерировать примеры задач")
    println("9. ❌ Выход")
    println("-------------------------------------------------")
}

fun main() {
    while (true) {
        printMenu()
        when (readIntInRange("Выберите действие (1-9): ", 1..9)) {
            1 -> listTasks()
            2 -> createTask()
            3 -> completeTask()
            4 -> editTask()
            5 -> deleteTask()
            6 -> searchAndFilter()
            7 -> showStats()
            8 -> generateSamples()
            9 -> {
                println("Пока-пока 👋"); return
            }
        }
    }
}