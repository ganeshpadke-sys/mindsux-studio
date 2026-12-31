package com.mindsux.studio

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import com.mindsux.studio.data.db.AppDatabase
import com.mindsux.studio.data.db.ProjectRepository

class MindSuXApp : Application(), ImageLoaderFactory {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: ProjectRepository by lazy { ProjectRepository(this, database.projectDao()) }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }
}
