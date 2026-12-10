package com.b72.keep_canvas.data

/**
 * A starting point for a profile, for a particular use of the app: the tags that kind of notebook usually wants (offered when tagging, not forced),
 * and the order of the Add menu, so what that use reaches for most comes first. [add] lists the Add menu's own ids; any left out keep their usual
 * place after these.
 */
class Kit(
    val id: String, val name: String, val about: String, val tags: List<String>, val add: List<String>,
    /** What a new text note or a new checklist starts with. */
    val start: Start? = null, val startList: Start? = null,
    /** The drawing paper (ARGB) and pattern a new drawing starts on; null keeps the theme's paper. */
    val paper: Long? = null, val pattern: Int = 0,
)

/** A note's first lines: a [title] (with {date} and {month} filled in), some [body] text, or checklist [items]. */
class Start(val title: String, val body: String = "", val items: List<String> = emptyList()) {
    fun titleNow(): String {
        val now = java.util.Date()
        return title.replace("{date}", java.text.SimpleDateFormat("EEE d MMM", java.util.Locale.getDefault()).format(now))
            .replace("{month}", java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.getDefault()).format(now))
    }
}

object Kits {
    val all = listOf(
        Kit("journal", "Day journal", "A page a day, with mood and moments.", listOf("mood", "gratitude", "dream", "highlight", "lesson", "review"), listOf("text", "photo", "audio", "draw", "list"), start = Start("{date}"), paper = 0xFFF5EEDC),
        Kit("commonplace", "Commonplace notebook", "Passages, ideas and where they came from.", listOf("quote", "idea", "source", "book", "to revisit", "definition"), listOf("quote", "text", "book", "link", "photo", "draw"), paper = 0xFFF5EEDC, pattern = 3),
        Kit("field", "Fieldbook", "Observations made on site, with photos and voice.", listOf("site", "species", "sample", "observation", "measurement", "follow-up"), listOf("photo", "audio", "text", "list", "scan", "draw"), start = Start("{date}", "Site: \nWeather: \n\nObservations:\n"), pattern = 1),
        Kit("story", "Story writing", "Scenes, characters and the research behind them.", listOf("character", "scene", "plot", "setting", "research", "draft", "idea"), listOf("text", "draw", "list", "quote", "photo"), paper = 0xFFF5EEDC),
        Kit("photo", "Photography", "Shoots, gear, places and references.", listOf("shoot", "edit", "gear", "location", "idea", "reference", "print"), listOf("photo", "text", "list", "draw", "scan"), startList = Start("Shoot", items = listOf("Charge the batteries", "Format the cards", "Clean the lens", "Check the light and the forecast", "Shots I want")), paper = 0xFF16161A),
        Kit("design", "Design", "Sketches, references and feedback.", listOf("moodboard", "sketch", "reference", "palette", "typography", "feedback"), listOf("draw", "photo", "text", "link", "scan"), pattern = 2),
        Kit("accounts", "Accountancy", "Receipts, bills and what to claim.", listOf("receipt", "invoice", "tax", "bill", "reimbursable", "subscription"), listOf("scan", "photo", "list", "text", "link"), startList = Start("{month} accounts", items = listOf("Collect the receipts", "Log the bills", "Reconcile the bank", "Note what to claim", "File")), pattern = 3),
        Kit("watch", "Watchlist", "Films and shows to see, seen and recommended.", listOf("to watch", "watching", "finished", "recommended", "rewatch"), listOf("film", "text", "link", "list")),
        Kit("reading", "Reading", "Books to read, being read and finished.", listOf("to read", "reading", "finished", "favourite", "recommended"), listOf("book", "quote", "text", "link", "list")),
        Kit("cooking", "Cooking", "Recipes to try, favourites and shopping.", listOf("recipe", "to try", "favourite", "weeknight", "baking", "shopping"), listOf("recipe", "photo", "list", "link", "text")),
        Kit("travel", "Travel", "Plans, bookings, packing and places.", listOf("itinerary", "booking", "packing", "places", "food", "ideas"), listOf("list", "photo", "link", "text", "scan"), startList = Start("Packing", items = listOf("Documents", "Chargers", "Medicines", "Clothes", "Toiletries"))),
    )

    fun of(id: String?): Kit? = all.firstOrNull { it.id == id }

    /** The kit a profile was made from, if any. */
    fun forProfile(profileId: String): Kit? = of(Profiles.all.firstOrNull { it.id == profileId }?.kit)
}
