package com.intelligentpos.app

import android.content.Context
import androidx.room.Room
import com.intelligentpos.app.core.database.PosDatabase

fun testDatabase(context: Context): PosDatabase =
    Room.inMemoryDatabaseBuilder(context, PosDatabase::class.java).build()
