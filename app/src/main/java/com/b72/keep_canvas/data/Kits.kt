package com.b72.keep_canvas.data

/**
 * A starting point for a profile, for a particular use of the app: the tags that kind of notebook usually wants (offered when tagging, not forced),
 * and the order of the Add menu, so what that use reaches for most comes first. [add] lists the Add menu's own ids; any left out keep their usual
 * place after these.
 */
class Kit(val id: String, val name: String, val about: String, val tags: List<String>, val add: List<String>)

object Kits {
    val all = listOf(
        Kit("journal", "Day journal", "A page a day, with mood and moments.", listOf("mood", "gratitude", "dream", "highlight", "lesson", "review"), listOf("text", "photo", "audio", "draw", "list")),
        Kit("commonplace", "Commonplace notebook", "Passages, ideas and where they came from.", listOf("quote", "idea", "source", "book", "to revisit", "definition"), listOf("quote", "text", "book", "link", "photo", "draw")),
        Kit("field", "Fieldbook", "Observations made on site, with photos and voice.", listOf("site", "species", "sample", "observation", "measurement", "follow-up"), listOf("photo", "audio", "text", "list", "scan", "draw")),
        Kit("story", "Story writing", "Scenes, characters and the research behind them.", listOf("character", "scene", "plot", "setting", "research", "draft", "idea"), listOf("text", "draw", "list", "quote", "photo")),
        Kit("photo", "Photography", "Shoots, gear, places and references.", listOf("shoot", "edit", "gear", "location", "idea", "reference", "print"), listOf("photo", "text", "list", "draw", "scan")),
        Kit("design", "Design", "Sketches, references and feedback.", listOf("moodboard", "sketch", "reference", "palette", "typography", "feedback"), listOf("draw", "photo", "text", "link", "scan")),
        Kit("accounts", "Accountancy", "Receipts, bills and what to claim.", listOf("receipt", "invoice", "tax", "bill", "reimbursable", "subscription"), listOf("scan", "photo", "list", "text", "link")),
        Kit("watch", "Watchlist", "Films and shows to see, seen and recommended.", listOf("to watch", "watching", "finished", "recommended", "rewatch"), listOf("film", "text", "link", "list")),
        Kit("reading", "Reading", "Books to read, being read and finished.", listOf("to read", "reading", "finished", "favourite", "recommended"), listOf("book", "quote", "text", "link", "list")),
        Kit("cooking", "Cooking", "Recipes to try, favourites and shopping.", listOf("recipe", "to try", "favourite", "weeknight", "baking", "shopping"), listOf("recipe", "photo", "list", "link", "text")),
        Kit("travel", "Travel", "Plans, bookings, packing and places.", listOf("itinerary", "booking", "packing", "places", "food", "ideas"), listOf("list", "photo", "link", "text", "scan")),
    )

    fun of(id: String?): Kit? = all.firstOrNull { it.id == id }

    /** The kit a profile was made from, if any. */
    fun forProfile(profileId: String): Kit? = of(Profiles.all.firstOrNull { it.id == profileId }?.kit)
}
