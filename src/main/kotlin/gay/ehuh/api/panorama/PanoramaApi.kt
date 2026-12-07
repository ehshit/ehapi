package gay.ehuh.api.panorama

import gay.ehuh.api.calendar.CalendarApi
import gay.ehuh.api.calendar.CustomEvent
import gay.ehuh.api.calendar.CustomSeason
import gay.ehuh.api.calendar.Hemisphere
import gay.ehuh.api.calendar.Period
import gay.ehuh.api.calendar.Season
import gay.ehuh.api.calendar.SeasonContext
import gay.ehuh.api.calendar.SeasonEvent
import gay.ehuh.api.calendar.SeasonalEvent
import gay.ehuh.api.event.Event
import net.minecraft.util.Identifier
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList

data class PanoramaContext(
    val date: LocalDate = LocalDate.now(),
    val season: Season = CalendarApi.season(date),
    val southernHemisphere: Boolean = Hemisphere.southern,
    val period: Period = Period.DAILY,
    val global: Boolean = true,
    val event: SeasonalEvent? = CalendarApi.event(date),
    val customSeason: CustomSeason? = null,
    val customEvent: CustomEvent? = null,
)

fun interface PanoramaProvider {
    fun provide(context: PanoramaContext): Identifier?
}

data class PanoramaSelectEvent(
    val context: PanoramaContext,
    var selected: Identifier?,
)

data class PanoramaResolvedEvent(
    val context: PanoramaContext,
    val selected: Identifier?,
)

object PanoramaApi {
    private val providers = CopyOnWriteArrayList<PanoramaProvider>()

    @JvmField
    val selecting = Event<PanoramaSelectEvent>()

    @JvmField
    val resolved = Event<PanoramaResolvedEvent>()

    @JvmStatic
    fun register(provider: PanoramaProvider) {
        providers += provider
    }

    @JvmStatic
    fun unregister(provider: PanoramaProvider) {
        providers.remove(provider)
    }

    @JvmStatic
    fun clearProviders() {
        providers.clear()
    }

    @JvmStatic
    fun providers(): List<PanoramaProvider> = providers.toList()

    @JvmStatic
    fun resolve(context: PanoramaContext): Identifier? {
        val ctx = if (context.customSeason == null && context.customEvent == null) {
            val state = SeasonEvent.resolve(SeasonContext(context.date, context.southernHemisphere))
            context.copy(
                season = state.season ?: CalendarApi.season(context.date, context.southernHemisphere),
                event = state.event,
                customSeason = state.customSeason,
                customEvent = state.customEvent,
            )
        } else {
            context
        }
        var pick: Identifier? = null
        for (provider in providers) {
            val candidate = provider.provide(ctx) ?: continue
            pick = candidate
            break
        }
        val selectEvent = PanoramaSelectEvent(ctx, pick)
        selecting.invoke(selectEvent)
        val finalPick = selectEvent.selected
        resolved.invoke(PanoramaResolvedEvent(ctx, finalPick))
        return finalPick
    }
}