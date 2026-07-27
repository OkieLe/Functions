package io.github.ole.funcexplorer.history

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "history_records",
    indices = [Index(value = ["capturedAtMillis"]), Index(value = ["outcomeCategory"])],
)
data class HistoryRecordEntity(
    @androidx.room.PrimaryKey val recordId: String,
    val packageName: String,
    val functionId: String,
    val capturedAtMillis: Long,
    val status: String,
    val outcomeCategory: String?,
)

@Entity(
    tableName = "history_argument_summaries",
    primaryKeys = ["recordId", "ordinal"],
    foreignKeys = [ForeignKey(
        entity = HistoryRecordEntity::class,
        parentColumns = ["recordId"],
        childColumns = ["recordId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["recordId"])],
)
data class HistoryArgumentSummaryEntity(
    val recordId: String,
    val ordinal: Int,
    val path: String,
    val presence: String,
    val type: String,
    val shape: String,
)

@Entity(
    tableName = "history_result_summaries",
    primaryKeys = ["recordId", "ordinal"],
    foreignKeys = [ForeignKey(
        entity = HistoryRecordEntity::class,
        parentColumns = ["recordId"],
        childColumns = ["recordId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["recordId"])],
)
data class HistoryResultSummaryEntity(
    val recordId: String,
    val ordinal: Int,
    val path: String,
    val kind: String,
    val type: String?,
    val shape: String?,
)
