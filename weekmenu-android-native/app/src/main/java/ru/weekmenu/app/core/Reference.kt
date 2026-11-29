package ru.weekmenu.app.core

/** Кухонный прибор. */
data class Device(val id: String, val titleRu: String, val subtitleRu: String, val genitiveRu: String, val nominativeRu: String) {
    val title get() = t(titleRu)
    val subtitle get() = t(subtitleRu)
    val nominative get() = t(nominativeRu)
    val insteadOf get() = Loc.pick("вместо $genitiveRu", "instead of ${t(nominativeRu)}", "statt ${t(nominativeRu)}")

    companion object {
        val all = listOf(
            Device("stove", "Плита", "конфорки, сковорода, кастрюли", "плиты", "плита"),
            Device("oven", "Духовка", "запекание, противень", "духовки", "духовка"),
            Device("airfryer", "Аэрогриль", "или аэрофритюрница", "аэрогриля", "аэрогриль"),
            Device("microwave", "Микроволновка", "разогрев", "микроволновки", "микроволновка"),
            Device("multicooker", "Мультиварка", "или скороварка", "мультиварки", "мультиварка"),
            Device("steamer", "Пароварка", "готовка на пару", "пароварки", "пароварка"),
            Device("blender", "Блендер", "стационарный, для смузи", "блендера", "блендер"),
            Device("handblender", "Погружной блендер", "для супов-пюре", "погружного блендера", "погружной блендер"),
            Device("grillpan", "Гриль-сковорода", "или электрогриль", "гриль-сковороды", "гриль-сковорода"),
            Device("toaster", "Тостер", "для хлеба", "тостера", "тостер"),
        )
        fun byId(id: String) = all.firstOrNull { it.id == id }
    }
}

data class Activity(val factor: Double, val titleRu: String, val hintRu: String) {
    val title get() = t(titleRu)
    val hint get() = t(hintRu)

    companion object {
        val all = listOf(
            Activity(1.2, "Сидячий образ жизни", "офис, почти без спорта"),
            Activity(1.375, "Лёгкая активность", "прогулки, 1–3 тренировки в неделю"),
            Activity(1.55, "Средняя активность", "3–5 тренировок или работа на ногах"),
            Activity(1.725, "Высокая активность", "6–7 тренировок или физический труд"),
            Activity(1.9, "Очень высокая", "спорт дважды в день"),
        )
        fun of(f: Double) = all.firstOrNull { approxEq(it.factor, f) } ?: all[1]
    }
}

data class Goal(
    val id: String, val titleRu: String, val factor: Double, val hintRu: String,
    /** Вес цели при подборе блюд: чем сильнее дефицит, тем важнее белок и овощи. */
    val weight: Double,
    /** Белок, г на кг «расчётного» веса. */
    val proteinPerKg: Double,
) {
    val title get() = t(titleRu)
    val hint get() = t(hintRu)

    companion object {
        val all = listOf(
            Goal("intense", "Интенсивное похудение", 0.75, "Быстрый результат, держать не дольше 4–6 недель", 3.0, 2.0),
            Goal("loss", "Похудение", 0.82, "Стабильный темп, без жёстких ограничений", 2.0, 1.8),
            Goal("gentle", "Похудение и баланс", 0.9, "Мягко, почти незаметно для режима", 1.2, 1.6),
            Goal("balance", "Баланс", 1.0, "Поддерживать вес и есть разнообразно", 0.5, 1.4),
        )
        fun of(id: String) = all.firstOrNull { it.id == id } ?: all[3]
    }
}

data class Exclusion(val id: String, val titleRu: String) {
    val title get() = t(titleRu)

    companion object {
        val all = listOf(
            Exclusion("meat", "Мясо вообще"), Exclusion("poultry", "Птицу"), Exclusion("beef", "Говядину"),
            Exclusion("pork", "Свинину"), Exclusion("fish", "Рыбу"), Exclusion("seafood", "Морепродукты"),
            Exclusion("dairy", "Молочное"), Exclusion("cottage", "Творог"), Exclusion("egg", "Яйца"),
            Exclusion("gluten", "Глютен"), Exclusion("legume", "Бобовые"), Exclusion("nuts", "Орехи"),
            Exclusion("mushroom", "Грибы"), Exclusion("spicy", "Острое"),
        )
    }
}

data class CookStyle(val id: String, val titleRu: String, val hintRu: String) {
    val title get() = t(titleRu)
    val hint get() = t(hintRu)

    companion object {
        val all = listOf(
            CookStyle("daily", "Каждый день свежее", "Обед и ужин готовим в тот же день"),
            CookStyle("leftovers", "Ужин с запасом на обед", "Готовим вечером на двоих и на завтрашний обед"),
            CookStyle("prep", "Мил-преп 3 раза в неделю", "Большая готовка в 1-й, 4-й и 6-й день, дальше из контейнеров"),
        )
        fun of(id: String) = all.firstOrNull { it.id == id } ?: all[1]
    }
}

data class MenuVariant(val id: String, val titleRu: String, val hintRu: String) {
    val title get() = t(titleRu)
    val hint get() = t(hintRu)

    companion object {
        val all = listOf(
            MenuVariant("protein", "Больше белка", "Дольше сытость и проще держать дефицит"),
            MenuVariant("variety", "Разнообразие", "Разные кухни и вкусы каждый день"),
            MenuVariant("fast", "Быстро и просто", "Меньше времени у плиты, больше заготовок"),
            MenuVariant("budget", "Экономно", "Дешёвые продукты и фастфуд пару раз в неделю"),
        )
        fun of(id: String) = all.firstOrNull { it.id == id }
    }
}

object Cuisine {
    val titlesRu = mapOf(
        "home" to "Домашняя", "ita" to "Итальянская", "asia" to "Азиатская", "med" to "Средиземноморская",
        "mex" to "Мексиканская", "ind" to "Индийская", "geo" to "Грузинская", "mid" to "Ближневосточная",
        "fr" to "Французская", "ame" to "Американская", "eu" to "Европейская",
    )
    fun title(id: String) = t(titlesRu[id] ?: "")
}

/** Блюда домашнего фастфуда для варианта «Экономно». */
val homeFastFood = setOf(
    "home-burger", "tortilla-pizza", "shawarma", "quesadilla", "wb-sloppy-joes", "wb-chicken-gyros", "wb-nachos",
    "wb-general-tso", "wb-loco-moco", "wb-tuna-melt", "wb-tonkatsu", "wb-sweet-sour-pork",
)

/** Порядок категорий в списке покупок и их значки. */
val shopCategories = listOf("veg", "fruit", "meat", "fish", "dairy", "grain", "legume", "sauce", "pantry")
val shopCategoryIcon = mapOf(
    "veg" to "🥦", "fruit" to "🍎", "meat" to "🥩", "fish" to "🐟", "dairy" to "🥛",
    "grain" to "🌾", "legume" to "🫘", "sauce" to "🥫", "pantry" to "🧂",
)
