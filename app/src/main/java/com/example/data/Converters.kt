package com.example.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromCategory(value: TournamentCategory): String = value.name

    @TypeConverter
    fun toCategory(value: String): TournamentCategory = TournamentCategory.valueOf(value)

    @TypeConverter
    fun fromTournamentStatus(value: TournamentStatus): String = value.name

    @TypeConverter
    fun toTournamentStatus(value: String): TournamentStatus = TournamentStatus.valueOf(value)

    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun fromRequestStatus(value: RequestStatus): String = value.name

    @TypeConverter
    fun toRequestStatus(value: String): RequestStatus = RequestStatus.valueOf(value)
}
