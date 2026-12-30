package ru.gradeflow.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GradeDao {
    @Query("SELECT * FROM grades ORDER BY orderIndex ASC, id DESC")
    fun observeAllGrades(): Flow<List<GradeEntity>>

    @Query("SELECT * FROM subject_summaries ORDER BY subject ASC")
    fun observeSubjectSummaries(): Flow<List<SubjectSummaryEntity>>

    @Query("SELECT * FROM quarter_grades ORDER BY subject ASC, quarterName ASC")
    fun observeQuarterGrades(): Flow<List<QuarterGradeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrades(grades: List<GradeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSummaries(summaries: List<SubjectSummaryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuarterGrades(quarters: List<QuarterGradeEntity>)

    @Query("DELETE FROM grades")
    suspend fun clearGrades()

    @Query("DELETE FROM subject_summaries")
    suspend fun clearSummaries()

    @Query("DELETE FROM quarter_grades")
    suspend fun clearQuarterGrades()

    @Transaction
    suspend fun replaceCurrentGrades(
        grades: List<GradeEntity>,
        summaries: List<SubjectSummaryEntity>
    ) {
        clearGrades()
        clearSummaries()
        if (grades.isNotEmpty()) insertGrades(grades)
        if (summaries.isNotEmpty()) insertSummaries(summaries)
    }

    @Transaction
    suspend fun replaceQuarterGrades(quarters: List<QuarterGradeEntity>) {
        clearQuarterGrades()
        if (quarters.isNotEmpty()) insertQuarterGrades(quarters)
    }

    @Transaction
    suspend fun clearAll() {
        clearGrades()
        clearSummaries()
        clearQuarterGrades()
    }
}
