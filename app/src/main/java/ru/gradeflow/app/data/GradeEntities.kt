package ru.gradeflow.app.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "grades",
    indices = [Index(value = ["subject"])]
)
data class GradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val mark: String,
    val dateText: String,
    val orderIndex: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "subject_summaries")
data class SubjectSummaryEntity(
    @PrimaryKey val subject: String,
    val personalAverage: Double?,
    val classAverage: Double?,
    val predictedMark: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "quarter_grades",
    indices = [Index(value = ["subject"])]
)
data class QuarterGradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val quarterName: String,
    val mark: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "homework",
    indices = [Index(value = ["subject"])]
)
data class HomeworkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val taskText: String,
    val dueDateText: String,
    val attachments: String = "",
    val isDone: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
