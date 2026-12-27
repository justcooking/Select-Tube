package com.selecttube.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoTitleOverrideDao {

    @Query("SELECT * FROM video_title_overrides")
    fun observeAll(): Flow<List<VideoTitleOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VideoTitleOverrideEntity)

    @Query("DELETE FROM video_title_overrides WHERE videoId = :videoId")
    suspend fun deleteByVideoId(videoId: String)
}
