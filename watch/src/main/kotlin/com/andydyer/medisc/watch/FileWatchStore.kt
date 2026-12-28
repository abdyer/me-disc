package com.andydyer.medisc.watch

import android.util.AtomicFile
import com.andydyer.medisc.shared.WatchData
import com.andydyer.medisc.shared.WatchStore
import java.io.File
import java.io.IOException

/** All data of the watch in one file. A stop of the app during a write keeps the old file. */
class FileWatchStore(path: File) : WatchStore {
    private val file = AtomicFile(path)

    override fun load(): WatchData? {
        if (!file.baseFile.exists()) return null
        return WatchData.fromText(file.readFully().decodeToString())
    }

    override fun save(data: WatchData) {
        val stream = file.startWrite()
        try {
            stream.write(data.toText().toByteArray())
            file.finishWrite(stream)
        } catch (error: IOException) {
            file.failWrite(stream)
            throw error
        }
    }
}
