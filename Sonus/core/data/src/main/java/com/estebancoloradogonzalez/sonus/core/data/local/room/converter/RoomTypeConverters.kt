package com.estebancoloradogonzalez.sonus.core.data.local.room.converter

import androidx.room.TypeConverter
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort

/**
 * Room converters for the domain enums used by `Track`, `AppSettings` and the session tables
 * (`PlaybackState`). Enums are persisted by **stable name**, never by ordinal (coding-standards
 * §4.2), so adding a value never shifts existing rows.
 */
@Suppress("TooManyFunctions") // One converter pair per domain enum; the set grows story by story.
class RoomTypeConverters {
    @TypeConverter
    fun contentTypeToName(value: ContentType): String = value.name

    @TypeConverter
    fun nameToContentType(value: String): ContentType = CONTENT_TYPES.getValue(value)

    @TypeConverter
    fun availabilityToName(value: TrackAvailability): String = value.name

    @TypeConverter
    fun nameToAvailability(value: String): TrackAvailability = AVAILABILITIES.getValue(value)

    @TypeConverter
    fun themePreferenceToName(value: ThemePreference): String = value.name

    @TypeConverter
    fun nameToThemePreference(value: String): ThemePreference = ThemePreference.valueOf(value)

    @TypeConverter
    fun trackSortToName(value: TrackSort): String = value.name

    @TypeConverter
    fun nameToTrackSort(value: String): TrackSort = TrackSort.valueOf(value)

    @TypeConverter
    fun repeatModeToName(value: RepeatMode): String = value.name

    @TypeConverter
    fun nameToRepeatMode(value: String): RepeatMode = RepeatMode.valueOf(value)

    @TypeConverter
    fun resumeStatusToName(value: ResumeStatus): String = value.name

    @TypeConverter
    fun nameToResumeStatus(value: String): ResumeStatus = ResumeStatus.valueOf(value)

    /** Read once per track, thousands of times in a row: `valueOf` is slow for that (US-041 RN-12). */
    private companion object {
        val CONTENT_TYPES = ContentType.entries.associateBy { it.name }
        val AVAILABILITIES = TrackAvailability.entries.associateBy { it.name }
    }
}
