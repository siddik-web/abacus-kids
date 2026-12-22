package com.rockscoder.abacuskids.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "child_profiles", indices = [Index("name")])
data class ChildProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val avatar: String,
    val track: String,
    /** Versioned JSON payload preserves the complete PWA-compatible profile shape. */
    val payload: String,
    val updatedAtEpochMs: Long
)
