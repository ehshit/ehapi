package gay.ehuh.api.calendar

import java.time.LocalDate
import java.time.Month

enum class Season {
    WINTER,
    SUMMER,
    NUMERIC
}

enum class SeasonalEvent {
    NEW_YEAR,
    CHRISTMAS_23,
    CHRISTMAS_24,
    CHRISTMAS_25,
    HALLOWEEN
}

enum class Period {
    DAILY,
    WEEKLY,
    MONTHLY,
    RANDOM
}

object CalendarApi {
    @JvmStatic
    fun event(date: LocalDate = LocalDate.now()): SeasonalEvent? {
        val month = date.month
        val day = date.dayOfMonth
        return when {
            (month == Month.DECEMBER && day == 31) || (month == Month.JANUARY && day == 1) -> SeasonalEvent.NEW_YEAR
            month == Month.DECEMBER && day == 23 -> SeasonalEvent.CHRISTMAS_23
            month == Month.DECEMBER && day == 24 -> SeasonalEvent.CHRISTMAS_24
            month == Month.DECEMBER && day == 25 -> SeasonalEvent.CHRISTMAS_25
            month == Month.OCTOBER && day == 31 -> SeasonalEvent.HALLOWEEN
            else -> null
        }
    }

    @JvmStatic
    fun season(date: LocalDate = LocalDate.now(), southernHemisphere: Boolean = false): Season {
        val base = when (date.month) {
            Month.DECEMBER, Month.JANUARY -> Season.WINTER
            Month.JUNE, Month.JULY, Month.AUGUST -> Season.SUMMER
            else -> Season.NUMERIC
        }
        return if (southernHemisphere) invert(base) else base
    }

    @JvmStatic
    fun invert(season: Season): Season = when (season) {
        Season.WINTER -> Season.SUMMER
        Season.SUMMER -> Season.WINTER
        Season.NUMERIC -> Season.NUMERIC
    }
}