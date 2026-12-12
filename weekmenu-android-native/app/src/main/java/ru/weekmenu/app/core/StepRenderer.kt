package ru.weekmenu.app.core

import kotlin.math.roundToInt

/**
 * Шаги рецептов содержат метки приборов: {BAKE 200 25}, {BOIL 10}, {BLEND}…
 * Рендерер подставляет фразу под прибор, который есть на кухне (духовка ⇄ аэрогриль и т. д.).
 */
object StepRenderer {
    data class Tag(val op: String, val args: List<Int>, val range: IntRange)

    /** Приборы, которыми можно выполнить операцию, — в порядке предпочтения. */
    val devices = mapOf(
        "BAKE" to listOf("oven", "airfryer"), "AIR" to listOf("airfryer", "oven"), "GRILL" to listOf("grillpan", "airfryer", "stove", "oven"),
        "FRY" to listOf("stove", "multicooker"), "BOIL" to listOf("stove", "multicooker"), "STEW" to listOf("stove", "multicooker", "oven"),
        "STEAM" to listOf("steamer", "multicooker", "stove"), "BLEND" to listOf("blender", "handblender"), "PUREE" to listOf("handblender", "blender"),
        "TOAST" to listOf("toaster", "airfryer", "stove", "oven"),
    )

    val re = Regex("\\{([A-Z]+)([^}]*)\\}")

    fun tags(text: String): List<Tag> = re.findAll(text).map { m ->
        Tag(m.groupValues[1], m.groupValues[2].split(" ").mapNotNull { it.toIntOrNull() }, m.range)
    }.toList()

    fun device(op: String, kitchen: Map<String, Boolean>): String? = devices[op]?.firstOrNull { kitchen[it] == true }

    data class Rendered(val text: String, val substitutions: List<String>)

    fun capitalizeIfSentenceStart(before: String, phrase: String): String {
        val b = before.trimEnd()
        return if (b.isEmpty() || b.last() in ".!?") phrase.replaceFirstChar { it.uppercase() } else phrase
    }

    fun render(text: String, kitchen: Map<String, Boolean>): Rendered {
        val out = StringBuilder()
        var last = 0
        val chips = mutableListOf<String>()
        for (tag in tags(text)) {
            out.append(text, last, tag.range.first)
            last = tag.range.last + 1
            val list = devices[tag.op] ?: continue
            val dev = device(tag.op, kitchen) ?: list[0]
            if (redundant(tag.op, dev, text)) {
                val (cut, add) = attachCompact(out.toString(), compact(tag.op, tag.args))
                out.setLength(0); out.append(cut).append(add)
            } else out.append(capitalizeIfSentenceStart(out.toString(), phrase(tag.op, dev, tag.args)))
            out.append(stopAfter(text, tag.range, out))
            if (doubleStop(text, last, out)) last++
            if (dev != list[0]) Device.byId(list[0])?.let { chips += it.insteadOf }
        }
        out.append(text.substring(last))
        var s = out.toString().trim()
        if (s.isNotEmpty() && s.last() !in ".!?…»)") s += "."
        return Rendered(nb(s), chips)
    }

    /** Как разогреть еду из контейнера тем, что есть. */
    fun reheat(kitchen: Map<String, Boolean>): String = nb(reheatRaw(kitchen))
    private fun reheatRaw(kitchen: Map<String, Boolean>): String = when {
        kitchen["microwave"] == true -> t("разогрей в микроволновке 2–3 минуты")
        kitchen["airfryer"] == true -> t("разогрей в аэрогриле при 160 °C 5–6 минут")
        kitchen["oven"] == true -> t("разогрей в духовке при 170 °C 10 минут под фольгой")
        else -> t("разогрей на сковороде под крышкой с ложкой воды")
    }

    private fun r(v: Double) = v.roundToInt()

    /** Корни глаголов: если шаг уже называет действие, фраза прибора его не повторяет. */
    private val actionRoots = mapOf(
        "FRY" to listOf("обжар", "жар", "fry", "brown", "sear", "sauté", "saute", "brat", "röst"),
        "BOIL" to listOf("вари", "отвар", "кипят", "boil", "simmer", "cook", "koch", "gar", "köchel"),
        "STEW" to listOf("туши", "томи", "simmer", "braise", "stew", "schmor", "köchel", "dünst"),
        "BAKE" to listOf("запек", "выпек", "bake", "roast", "back"),
        "AIR" to listOf("аэрогрил", "запек", "air fr", "airfr", "heißluft", "bake", "back"),
        "STEAM" to listOf("пару", "steam", "dampf", "dämpf"),
        "GRILL" to listOf("гриль", "обжар", "grill"),
        "BLEND" to listOf("измельч", "пюрир", "блендер", "blend", "purée", "puree", "pürier", "mix"),
        "PUREE" to listOf("пюрир", "блендер", "измельч", "blend", "purée", "puree", "pürier", "mix"),
        "TOAST" to listOf("подсуш", "тост", "toast", "röst"),
    )

    /** Шаг уже говорит, что делать, и прибор основной — полная фраза была бы повтором. */
    fun redundant(op: String, dev: String, text: String): Boolean {
        if (devices[op]?.firstOrNull() != dev) return false
        val plainText = re.replace(text, " ").lowercase()
        return actionRoots[op]?.any { plainText.contains(it) } == true
    }

    /** Короткая подпись вместо повтора: «5 мин», «190 °C, 35 мин»; null — подпись не нужна. */
    fun compact(op: String, a: List<Int>): String? {
        val a0 = a.getOrElse(0) { 0 }; val a1 = a.getOrElse(1) { 0 }
        val min = Loc.unit("мин")
        return when (op) {
            "BAKE", "AIR" -> if (a0 > 0 && a1 > 0) "$a0\u00A0°C, $a1\u00A0$min" else null
            "FRY", "BOIL", "STEW", "STEAM", "GRILL" -> if (a0 > 0) "$a0\u00A0$min" else null
            else -> null
        }
    }

    /** Подпись присоединяется к предыдущей фразе: «Обжарь лук. {FRY 5}» → «Обжарь лук — 5 мин.» */
    fun attachCompact(before: String, short: String?): Pair<String, String> {
        val b = before.trimEnd()
        val cut = if (b.endsWith(".")) b.dropLast(1) else b
        return if (short == null) cut to "" else cut to " — $short"
    }

    private val newSentence = Regex("^\\s+\\p{Lu}")

    /** Точка после метки, если за ней начинается новое предложение: «Обжарь лук. {FRY 5} Переложи…» → «… — 5 мин. Переложи…» */
    fun stopAfter(text: String, tag: IntRange, shown: CharSequence): String {
        val before = text.substring(0, tag.first).trimEnd()
        val closed = before.isEmpty() || before.last() in ".!?"
        val has = shown.trimEnd().lastOrNull()?.let { it in ".!?…" } ?: true
        return if (closed && !has && newSentence.containsMatchIn(text.substring(tag.last + 1))) "." else ""
    }

    /** «5 Min.» уже кончается точкой — вторую, из текста рецепта, не ставим. */
    fun doubleStop(text: String, next: Int, shown: CharSequence): Boolean =
        shown.endsWith(".") && text.startsWith(".", next) && !text.startsWith("..", next)

    /** Фраза операции на текущем языке. Аргументы: температура и/или минуты. */
    fun phrase(op: String, dev: String, a: List<Int>): String {
        val a0 = a.getOrElse(0) { 0 }; val a1 = a.getOrElse(1) { 0 }
        return when (op) {
            "BAKE" -> if (dev == "oven") Loc.pick("запекай в духовке при $a0 °C $a1 мин", "bake in the oven at $a0 °C for $a1 min", "im Ofen bei $a0 °C $a1 Min. backen")
            else { val tt = a0 - 20; val m = r(a1 * 0.75)
                Loc.pick("готовь в аэрогриле при $tt °C $m мин", "cook in the air fryer at $tt °C for $m min", "in der Heißluftfritteuse bei $tt °C $m Min. garen") }
            "AIR" -> if (dev == "airfryer") Loc.pick("готовь в аэрогриле при $a0 °C $a1 мин, на середине переверни", "cook in the air fryer at $a0 °C for $a1 min, turning halfway",
                "in der Heißluftfritteuse bei $a0 °C $a1 Min. garen, nach der Hälfte wenden")
            else { val tt = a0 + 20; val m = r(a1 * 1.4)
                Loc.pick("запекай в духовке на решётке при $tt °C $m мин, на середине переверни", "bake on a rack in the oven at $tt °C for $m min, turning halfway",
                    "im Ofen auf dem Rost bei $tt °C $m Min. backen, nach der Hälfte wenden") }
            "GRILL" -> when (dev) {
                "grillpan" -> Loc.pick("обжаривай на гриль-сковороде $a0 мин, переворачивая", "cook on a grill pan for $a0 min, turning", "in der Grillpfanne $a0 Min. braten, dabei wenden")
                "airfryer" -> Loc.pick("готовь в аэрогриле при 200 °C ${a0 + 2} мин, на середине переверни", "cook in the air fryer at 200 °C for ${a0 + 2} min, turning halfway",
                    "in der Heißluftfritteuse bei 200 °C ${a0 + 2} Min. garen, nach der Hälfte wenden")
                "stove" -> Loc.pick("обжаривай на сковороде с каплей масла $a0 мин, переворачивая", "fry in a pan with a drop of oil for $a0 min, turning",
                    "in der Pfanne mit einem Tropfen Öl $a0 Min. braten, dabei wenden")
                else -> Loc.pick("запекай в духовке в режиме гриля ${a0 + 5} мин, на середине переверни", "cook under the oven grill for ${a0 + 5} min, turning halfway",
                    "im Ofen mit Grillfunktion ${a0 + 5} Min. garen, nach der Hälfte wenden")
            }
            "FRY" -> if (dev == "stove") Loc.pick("готовь на сковороде на среднем огне $a0 мин", "cook in a pan over medium heat for $a0 min", "in der Pfanne bei mittlerer Hitze $a0 Min. braten")
            else Loc.pick("готовь в мультиварке в режиме «Жарка» ${a0 + 2} мин", "cook in the multicooker on “Fry” for ${a0 + 2} min", "im Multikocher im Modus „Braten“ ${a0 + 2} Min. garen")
            "BOIL" -> if (dev == "stove") Loc.pick("вари на плите $a0 мин", "boil on the stove for $a0 min", "auf dem Herd $a0 Min. kochen")
            else Loc.pick("вари в мультиварке в режиме «Варка» ${a0 + 5} мин", "cook in the multicooker on “Boil” for ${a0 + 5} min", "im Multikocher im Modus „Kochen“ ${a0 + 5} Min. garen")
            "STEW" -> when (dev) {
                "stove" -> Loc.pick("туши под крышкой на слабом огне $a0 мин", "simmer covered over low heat for $a0 min", "zugedeckt bei schwacher Hitze $a0 Min. schmoren")
                "multicooker" -> Loc.pick("туши в мультиварке в режиме «Тушение» ${a0 + 10} мин", "stew in the multicooker on “Stew” for ${a0 + 10} min", "im Multikocher im Modus „Schmoren“ ${a0 + 10} Min. garen")
                else -> Loc.pick("томи в духовке под крышкой или фольгой при 180 °C ${a0 + 10} мин", "braise in the oven, covered with a lid or foil, at 180 °C for ${a0 + 10} min",
                    "im Ofen mit Deckel oder Folie bei 180 °C ${a0 + 10} Min. schmoren")
            }
            "STEAM" -> when (dev) {
                "steamer" -> Loc.pick("готовь в пароварке $a0 мин", "steam in the steamer for $a0 min", "im Dampfgarer $a0 Min. garen")
                "multicooker" -> Loc.pick("готовь в мультиварке в режиме «На пару» $a0 мин", "cook in the multicooker on “Steam” for $a0 min", "im Multikocher im Modus „Dampf“ $a0 Min. garen")
                else -> Loc.pick("готовь на пару: дуршлаг над кипящей водой, под крышкой ${a0 + 2} мин", "steam in a colander over boiling water, covered, for ${a0 + 2} min",
                    "über Dampf garen: Sieb über kochendem Wasser, zugedeckt, ${a0 + 2} Min.")
            }
            "BLEND" -> if (dev == "blender") Loc.pick("измельчи в блендере до однородности", "blend until smooth", "im Mixer glatt pürieren")
            else Loc.pick("измельчи погружным блендером до однородности", "blend with a stick blender until smooth", "mit dem Stabmixer glatt pürieren")
            "PUREE" -> if (dev == "handblender") Loc.pick("пюрируй погружным блендером прямо в кастрюле", "purée with a stick blender right in the pot", "mit dem Stabmixer direkt im Topf pürieren")
            else Loc.pick("перелей в блендер и пюрируй частями, заполняя чашу не больше чем наполовину", "pour into a blender and purée in batches, filling the jug no more than halfway",
                "in den Mixer geben und portionsweise pürieren, den Behälter höchstens halb füllen")
            "TOAST" -> when (dev) {
                "toaster" -> Loc.pick("подсуши хлеб в тостере", "toast the bread in the toaster", "das Brot im Toaster rösten")
                "airfryer" -> Loc.pick("подсуши хлеб в аэрогриле при 190 °C 3–4 мин", "toast the bread in the air fryer at 190 °C for 3–4 min", "das Brot in der Heißluftfritteuse bei 190 °C 3–4 Min. rösten")
                "stove" -> Loc.pick("подсуши хлеб на сухой сковороде по 1–2 мин с каждой стороны", "toast the bread in a dry pan for 1–2 min per side", "das Brot in einer trockenen Pfanne 1–2 Min. pro Seite rösten")
                else -> Loc.pick("подсуши хлеб в духовке при 200 °C 5 мин", "toast the bread in the oven at 200 °C for 5 min", "das Brot im Ofen bei 200 °C 5 Min. rösten")
            }
            else -> ""
        }
    }
}

/**
 * Превращает текст подробного шага в кусочки для отображения: обычный текст и выделенные количества,
 * подставляет фразы приборов и считает минуты для таймера.
 */
object DetailRenderer {
    data class Segment(val text: String, val amount: Boolean)
    data class Rendered(val segments: List<Segment>, val minutes: Int, val substitutions: List<String>) {
        val plain: String get() = segments.joinToString("") { it.text }
    }

    /** amount — количество продукта по ключу на выбранные порции (доля — для «половину лука»). */
    fun render(
        text: String, kitchen: Map<String, Boolean>, servings: Double, sentence: Boolean = true,
        amount: (String, Double) -> String,
    ): Rendered {
        val segs = mutableListOf<Segment>()
        var minutes = 0
        val subs = mutableListOf<String>()
        var last = 0
        fun plain(s: String) { if (s.isNotEmpty()) segs += Segment(nb(s), false) }
        for (m in StepRenderer.re.findAll(text)) {
            plain(text.substring(last, m.range.first))
            val op = m.groupValues[1]
            val args = m.groupValues[2].split(" ").filter { it.isNotEmpty() }
            when (op) {
                "Q" -> {
                    val frac = args.getOrNull(1)?.let { parseFrac(it) } ?: 1.0
                    segs += Segment(nb(amount(args.firstOrNull() ?: "", frac)), true)
                }
                "ML", "G" -> {
                    val base = (args.firstOrNull()?.toDoubleOrNull() ?: 0.0) * servings
                    val v = if (base < 50) Math.round(base / 5) * 5.0 else Math.round(base / 10) * 10.0
                    val unit = if (op == "ML") (if (v >= 1000) "л" else "мл") else (if (v >= 1000) "кг" else "г")
                    val shown = if (v >= 1000) Loc.dec(v / 1000) else maxOf(5, v.toInt()).toString()
                    segs += Segment("$shown ${Loc.unit(unit)}", true)
                }
                else -> {
                    val list = StepRenderer.devices[op]
                    if (list != null) {
                        val ints = args.mapNotNull { it.toIntOrNull() }
                        val dev = StepRenderer.device(op, kitchen) ?: list[0]
                        val before = segs.joinToString("") { it.text }
                        if (StepRenderer.redundant(op, dev, text)) {
                            // убираем точку в конце предыдущего куска и добавляем короткую подпись
                            val lastSeg = segs.lastOrNull()
                            if (lastSeg != null && !lastSeg.amount) {
                                val (cut, add) = StepRenderer.attachCompact(lastSeg.text, StepRenderer.compact(op, ints))
                                segs[segs.lastIndex] = Segment(cut, false)
                                plain(add)
                            } else StepRenderer.compact(op, ints)?.let { plain(" — $it") }
                        } else plain(StepRenderer.capitalizeIfSentenceStart(before, StepRenderer.phrase(op, dev, ints)))
                        plain(StepRenderer.stopAfter(text, m.range, segs.joinToString("") { it.text }))
                        minutes += effectiveMinutes(op, dev, ints)
                        if (dev != list[0]) Device.byId(list[0])?.let { subs += it.insteadOf }
                    }
                }
            }
            last = m.range.last + 1
            if (op in StepRenderer.devices && StepRenderer.doubleStop(text, last, segs.lastOrNull()?.text ?: "")) last++
        }
        plain(text.substring(last))
        if (sentence) {
            val l = segs.lastOrNull()?.text?.trimEnd()?.lastOrNull()
            if (l != null && l !in ".!?…»):;,") segs += Segment(".", false)
        }
        return Rendered(segs, minutes, subs)
    }

    /** «1/2», «0.5», «2/3» → доля. */
    private fun parseFrac(s: String): Double? {
        val p = s.split("/")
        return if (p.size == 2) (p[0].toDoubleOrNull() ?: return null) / (p[1].toDoubleOrNull() ?: return null) else s.toDoubleOrNull()
    }

    /** Те же поправки времени, что во фразах приборов. */
    fun effectiveMinutes(op: String, dev: String, a: List<Int>): Int {
        val tt = a.getOrElse(1) { 0 }; val m = a.getOrElse(0) { 0 }
        return when (op) {
            "BAKE" -> if (dev == "oven") tt else (tt * 0.75).roundToInt()
            "AIR" -> if (dev == "airfryer") tt else (tt * 1.4).roundToInt()
            "GRILL" -> when (dev) { "airfryer" -> m + 2; "oven" -> m + 5; else -> m }
            "FRY" -> if (dev == "stove") m else m + 2
            "BOIL" -> if (dev == "stove") m else m + 5
            "STEW" -> if (dev == "stove") m else m + 10
            "STEAM" -> if (dev == "stove") m + 2 else m
            else -> 0
        }
    }
}
