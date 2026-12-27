package com.selecttube.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "video_title_overrides")
data class VideoTitleOverrideEntity(
    @PrimaryKey val videoId: String,
    val customTitle: String,
    val updatedAt: Long,
)
