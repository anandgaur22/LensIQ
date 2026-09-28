package com.anandgaur.lensiq.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {

    @Insert
    suspend fun insert(photo: PhotoEntity): Long

    @Update
    suspend fun update(photo: PhotoEntity)

    @Query("SELECT * FROM photos ORDER BY capturedAt DESC")
    fun observeAll(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE id = :id")
    suspend fun getById(id: Long): PhotoEntity?

    /**
     * Natural-language photo search. A single LIKE sweep across every tag column
     * turns "dogs", "outdoor sunset", or "cooking" into matches without joins.
     */
    @Query(
        """
        SELECT * FROM photos
        WHERE immediateTags   LIKE '%' || :query || '%'
           OR scene           LIKE '%' || :query || '%'
           OR objects         LIKE '%' || :query || '%'
           OR activities      LIKE '%' || :query || '%'
           OR mood            LIKE '%' || :query || '%'
           OR timeOfDay       LIKE '%' || :query || '%'
           OR searchKeywords  LIKE '%' || :query || '%'
        ORDER BY capturedAt DESC
        """
    )
    fun search(query: String): Flow<List<PhotoEntity>>

    /** Photos still awaiting Phase-2 enrichment (used for ret/recovery if needed). */
    @Query("SELECT * FROM photos WHERE deepTagged = 0")
    suspend fun getUntagged(): List<PhotoEntity>
}
