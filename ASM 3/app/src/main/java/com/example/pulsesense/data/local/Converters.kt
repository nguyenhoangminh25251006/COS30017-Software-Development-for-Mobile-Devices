package com.example.pulsesense.data.local

import androidx.room.TypeConverter
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.domain.SessionSource

/** TypeConverter cho Room: enum lưu theo tên, danh sách mẫu lưu dạng CSV. */
class Converters {
    @TypeConverter
    fun samplesToString(samples: List<Int>): String = samples.joinToString(",")

    @TypeConverter
    fun stringToSamples(value: String): List<Int> =
        if (value.isBlank()) emptyList() else value.split(',').mapNotNull { it.trim().toIntOrNull() }

    @TypeConverter
    fun activityToString(tag: ActivityTag): String = tag.name

    @TypeConverter
    fun stringToActivity(value: String): ActivityTag = ActivityTag.fromName(value)

    @TypeConverter
    fun sourceToString(source: SessionSource): String = source.name

    @TypeConverter
    fun stringToSource(value: String): SessionSource = SessionSource.fromName(value)
}
