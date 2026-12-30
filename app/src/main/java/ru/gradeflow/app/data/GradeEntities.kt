package ru.gradeflow.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "grades")
data class GradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val mark: String,
    val dateText: String,
    val orderIndex: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "subject_summaries")
data class SubjectSummaryEntity(
    @PrimaryKey val subject: String,
    val personalAverage: Double?,
    val classAverage: Double?,
    val predictedMark: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quarter_grades")
data class QuarterGradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val quarterName: String,
    val mark: String,
    val updatedAt: Long = System.currentTimeMillis()
)
