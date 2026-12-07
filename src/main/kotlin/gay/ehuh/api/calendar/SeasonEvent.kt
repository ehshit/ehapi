package gay.ehuh.api.calendar

import gay.ehuh.api.event.Event
import java.time.LocalDate
import java.time.Month
import java.time.MonthDay
import java.util.concurrent.CopyOnWriteArrayList
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

private val SOUTHERN_COUNTRIES = setOf(
    "AQ", "AR", "AS", "AU", "BI", "BO", "BR", "BV", "BW", "CC", "CD", "CG", "CK", "CL", "CX",
    "EC", "FK", "FJ", "GA", "GS", "HM", "ID", "IO", "KI", "KM", "LS", "MG", "MU", "MW", "MZ",
    "NA", "NC", "NF", "NR", "NU", "NZ", "PE", "PF", "PG", "PN", "PY", "RE", "RW", "SB", "SC", "SH",
    "SZ", "TF", "TK", "TL", "TO", "TV", "TZ", "UY", "VU", "WF", "WS", "YT", "ZA", "ZM", "ZW",
)

object Hemisphere {
    @JvmField
    var southern: Boolean = detect()

    @JvmStatic
    fun detect(): Boolean = Locale.getDefault().country.uppercase(Locale.ROOT) in SOUTHERN_COUNTRIES

    @JvmStatic
    fun refresh() {
        southern = detect()
    }
}

data class SeasonContext(
    val date: LocalDate = LocalDate.now(),
    val southernHemisphere: Boolean = Hemisphere.southern,
)

data class CustomSeason(
    val id: String,
    val displayName: String = id,
    val priority: Int = 0,
    val matches: (SeasonContext) -> Boolean,
)

data class CustomEvent(
    val id: String,
    val displayName: String = id,
    val priority: Int = 0,
    val matches: (SeasonContext) -> Boolean,
)

data class MonthDayRange(val start: MonthDay, val end: MonthDay) {
    fun contains(day: MonthDay): Boolean =
        if (start <= end) day >= start && day <= end else day >= start || day <= end
}

fun interface SeasonProvider {
    fun provideSeason(context: SeasonContext): CustomSeason?
}

fun interface EventProvider {
    fun provideEvent(context: SeasonContext): CustomEvent?
}

data class ResolvedSeason(
    val context: SeasonContext,
    val season: Season? = null,
    val customSeason: CustomSeason? = null,
    val event: SeasonalEvent? = null,
    val customEvent: CustomEvent? = null,
) {
    val name: String
        get() = customEvent?.displayName
            ?: event?.name
            ?: customSeason?.displayName
            ?: season?.name
            ?: "DEFAULT"

    fun activeIds(): Set<String> = buildSet {
        customEvent?.let { add(it.id); add(it.displayName) }
        event?.let { add(it.name) }
        customSeason?.let { add(it.id); add(it.displayName) }
        season?.let { add(it.name) }
    }

    fun isActive(id: String): Boolean = id in activeIds()

    internal fun key(): String =
        (customEvent?.id ?: event?.name ?: "") + "|" + (customSeason?.id ?: season?.name ?: "")
}

data class SeasonChangedEvent(
    val previous: ResolvedSeason,
    val current: ResolvedSeason,
)

object SeasonEvent {
    private val seasons = CopyOnWriteArrayList<CustomSeason>()
    private val events = CopyOnWriteArrayList<CustomEvent>()
    private val seasonProviders = CopyOnWriteArrayList<SeasonProvider>()
    private val eventProviders = CopyOnWriteArrayList<EventProvider>()
    private val last = AtomicReference<ResolvedSeason?>()

    private val defaultSeasonProvider = SeasonProvider { context ->
        val north = when (context.date.month) {
            Month.MARCH, Month.APRIL, Month.MAY -> "SPRING"
            Month.JUNE, Month.JULY, Month.AUGUST -> "SUMMER"
            Month.SEPTEMBER, Month.OCTOBER, Month.NOVEMBER -> "AUTUMN"
            Month.DECEMBER, Month.JANUARY, Month.FEBRUARY -> "WINTER"
        }
        val name = if (context.southernHemisphere) when (north) {
            "SPRING" -> "AUTUMN"
            "SUMMER" -> "WINTER"
            "AUTUMN" -> "SPRING"
            "WINTER" -> "SUMMER"
            else -> north
        } else north
        CustomSeason("eh_api:season/${name.lowercase()}", name, -100) { true }
    }

    init {
        seasonProviders += defaultSeasonProvider
    }

    @JvmField
    val resolved = Event<ResolvedSeason>()

    @JvmField
    val changed = Event<SeasonChangedEvent>()

    @JvmStatic
    fun registerSeason(season: CustomSeason) {
        seasons += season
    }

    @JvmStatic
    fun unregisterSeason(season: CustomSeason) {
        seasons.remove(season)
    }

    @JvmStatic
    fun registerEvent(event: CustomEvent) {
        events += event
    }

    @JvmStatic
    fun unregisterEvent(event: CustomEvent) {
        events.remove(event)
    }

    @JvmStatic
    fun registerSeasonProvider(provider: SeasonProvider) {
        seasonProviders += provider
    }

    @JvmStatic
    fun unregisterSeasonProvider(provider: SeasonProvider) {
        seasonProviders.remove(provider)
    }

    @JvmStatic
    fun registerEventProvider(provider: EventProvider) {
        eventProviders += provider
    }

    @JvmStatic
    fun unregisterEventProvider(provider: EventProvider) {
        eventProviders.remove(provider)
    }

    @JvmStatic
    fun clear() {
        seasons.clear()
        events.clear()
        seasonProviders.clear()
        eventProviders.clear()
        seasonProviders += defaultSeasonProvider
        last.set(null)
    }

    @JvmStatic
    fun tick(context: SeasonContext = SeasonContext()) {
        val next = peek(context)
        val previous = last.getAndSet(next)
        if (previous == null) {
            resolved.invoke(next)
            return
        }
        if (previous.context.date != next.context.date || previous.key() != next.key()) {
            resolved.invoke(next)
            if (previous.key() != next.key()) {
                changed.invoke(SeasonChangedEvent(previous, next))
            }
        }
    }

    private fun peek(context: SeasonContext): ResolvedSeason {
        val customSeason = pickSeason(context)
        val customEvent = pickEvent(context)
        return ResolvedSeason(
            context = context,
            season = CalendarApi.season(context.date, context.southernHemisphere),
            customSeason = customSeason,
            event = if (customEvent == null) CalendarApi.event(context.date) else null,
            customEvent = customEvent,
        )
    }

    @JvmStatic
    @JvmOverloads
    fun resolve(context: SeasonContext = SeasonContext()): ResolvedSeason {
        val result = peek(context)
        resolved.invoke(result)
        val previous = last.getAndSet(result)
        if (previous != null && previous.key() != result.key()) {
            changed.invoke(SeasonChangedEvent(previous, result))
        }
        return result
    }

    @JvmStatic
    fun current(): ResolvedSeason = last.get() ?: resolve()

    @JvmStatic
    fun isActive(id: String): Boolean = current().isActive(id)

    @JvmStatic
    fun hookEvent(id: String, handler: (ResolvedSeason) -> Unit): () -> Unit {
        val listener: (SeasonChangedEvent) -> Unit = { if (it.current.isActive(id)) handler(it.current) }
        changed.register(listener)
        return { changed.unregister(listener) }
    }

    private fun pickSeason(context: SeasonContext): CustomSeason? =
        (seasons.filter { it.matches(context) } + seasonProviders.mapNotNull { it.provideSeason(context) })
            .maxByOrNull { it.priority }

    private fun pickEvent(context: SeasonContext): CustomEvent? =
        (events.filter { it.matches(context) } + eventProviders.mapNotNull { it.provideEvent(context) })
            .maxByOrNull { it.priority }

    @JvmStatic
    fun annualEvent(
        id: String,
        displayName: String = id,
        start: MonthDay,
        end: MonthDay,
        priority: Int = 0,
        invertInSouthernHemisphere: Boolean = false,
    ): CustomEvent = annualEvent(id, displayName, priority, invertInSouthernHemisphere, MonthDayRange(start, end))

    @JvmStatic
    fun annualEvent(
        id: String,
        displayName: String,
        priority: Int,
        invertInSouthernHemisphere: Boolean,
        vararg ranges: MonthDayRange,
    ): CustomEvent = CustomEvent(id, displayName, priority) { ctx ->
        val day = MonthDay.from(ctx.date)
        val active = if (invertInSouthernHemisphere && ctx.southernHemisphere) ranges.map { shift(it, 6) } else ranges.toList()
        active.any { it.contains(day) }
    }

    @JvmStatic
    fun onDatesEvent(
        id: String,
        displayName: String,
        priority: Int = 0,
        vararg dates: MonthDay,
    ): CustomEvent = CustomEvent(id, displayName, priority) { ctx ->
        val day = MonthDay.from(ctx.date)
        dates.any { it == day }
    }

    @JvmStatic
    fun annualSeason(
        id: String,
        displayName: String = id,
        start: MonthDay,
        end: MonthDay,
        priority: Int = 0,
        invertInSouthernHemisphere: Boolean = true,
    ): CustomSeason = annualSeason(id, displayName, priority, invertInSouthernHemisphere, MonthDayRange(start, end))

    @JvmStatic
    fun annualSeason(
        id: String,
        displayName: String,
        priority: Int,
        invertInSouthernHemisphere: Boolean,
        vararg ranges: MonthDayRange,
    ): CustomSeason = CustomSeason(id, displayName, priority) { ctx ->
        val day = MonthDay.from(ctx.date)
        val active = if (invertInSouthernHemisphere && ctx.southernHemisphere) ranges.map { shift(it, 6) } else ranges.toList()
        active.any { it.contains(day) }
    }

    private fun shift(range: MonthDayRange, months: Int): MonthDayRange =
        MonthDayRange(shift(range.start, months), shift(range.end, months))

    private fun shift(day: MonthDay, months: Int): MonthDay =
        MonthDay.from(day.atYear(2000).plusMonths(months.toLong()))
}