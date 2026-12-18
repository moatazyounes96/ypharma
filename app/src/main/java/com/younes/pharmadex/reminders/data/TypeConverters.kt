package com.younes.pharmadex.reminders.data

import androidx.room.TypeConverter

class RemindersTypeConverters {

    @TypeConverter
    fun fromDosageForm(form: DosageForm?): String = (form ?: DosageForm.OTHER).raw

    @TypeConverter
    fun toDosageForm(value: String?): DosageForm = DosageForm.from(value)

    @TypeConverter
    fun fromMealInstruction(inst: MealInstruction?): String = (inst ?: MealInstruction.IRRELEVANT).raw

    @TypeConverter
    fun toMealInstruction(value: String?): MealInstruction = MealInstruction.from(value)

    @TypeConverter
    fun fromScheduleType(type: ScheduleType?): String = (type ?: ScheduleType.FIXED_TIMES).raw

    @TypeConverter
    fun toScheduleType(value: String?): ScheduleType = ScheduleType.from(value)

    @TypeConverter
    fun fromDoseStatus(status: DoseStatus?): String = (status ?: DoseStatus.PENDING).raw

    @TypeConverter
    fun toDoseStatus(value: String?): DoseStatus = DoseStatus.from(value)

    /** F1: DDInter ingredient ids of a plan, stored as a comma separated list; null stays null. */
    @TypeConverter
    fun fromIngredientIds(ids: List<Long>?): String? =
        ids?.takeIf { it.isNotEmpty() }?.joinToString(",")

    @TypeConverter
    fun toIngredientIds(value: String?): List<Long>? =
        value?.split(',')?.mapNotNull { it.trim().toLongOrNull() }?.takeIf { it.isNotEmpty() }
}
