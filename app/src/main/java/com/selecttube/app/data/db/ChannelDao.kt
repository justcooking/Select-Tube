package com.selecttube.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {

    /** Live list ordered newest-added first. */
    @Query("SELECT * FROM channels ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE channelId = :id")
    suspend fun getById(id: String): ChannelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(channel: ChannelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(channels: List<ChannelEntity>): List<Long>

    @Query("SELECT channelId FROM channels")
    suspend fun getAllChannelIds(): List<String>

    @Query("SELECT channelId FROM channels WHERE thumbnailUrl IS NULL OR thumbnailUrl = ''")
    suspend fun getUnhydratedChannelIds(): List<String>

    @Query(
        "UPDATE channels SET thumbnailUrl = :thumbnailUrl, " +
            "name = CASE WHEN name = channelId THEN :name ELSE name END " +
            "WHERE channelId = :channelId"
    )
    suspend fun updateMetadata(channelId: String, name: String, thumbnailUrl: String?)

    @Query("DELETE FROM channels WHERE channelId = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun count(): Int

    @Query("UPDATE channels SET categoryId = :categoryId WHERE channelId = :channelId")
    suspend fun updateCategory(channelId: String, categoryId: String?)

    @Query("UPDATE channels SET categoryId = :categoryId WHERE channelId IN (:channelIds)")
    suspend fun updateCategories(channelIds: List<String>, categoryId: String?)

    @Query("UPDATE channels SET categoryId = NULL WHERE categoryId IN (:categoryIds)")
    suspend fun clearCategories(categoryIds: List<String>)
}
