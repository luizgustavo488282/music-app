package com.music.app

import android.content.ComponentName
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import com.google.common.util.concurrent.MoreExecutors

@CapacitorPlugin(name = "AudioPlugin")
class AudioPlugin : Plugin() {

    private var mediaController: MediaController? = null

    override fun load() {
        super.load()
        // Conecta o plugin ao MediaPlaybackService
        val sessionToken = SessionToken(context, ComponentName(context, MediaPlaybackService::class.java))
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        
        controllerFuture.addListener({
            mediaController = controllerFuture.get()
        }, MoreExecutors.directExecutor())
    }

    @PluginMethod
    fun playTrack(call: PluginCall) {
        val url = call.getString("url")
        val title = call.getString("title", "Desconhecido")
        val artist = call.getString("artist", "Desconhecido")

        if (url == null) {
            call.reject("URL da música é obrigatória")
            return
        }

        activity.runOnUiThread {
            mediaController?.let { controller ->
                val mediaItem = MediaItem.Builder()
                    .setUri(url)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(title)
                            .setArtist(artist)
                            .build()
                    )
                    .build()

                controller.setMediaItem(mediaItem)
                controller.prepare()
                controller.play()
                call.resolve()
            } ?: call.reject("Player de áudio não inicializado")
        }
    }

    @PluginMethod
    fun pauseTrack(call: PluginCall) {
        activity.runOnUiThread {
            mediaController?.pause()
            call.resolve()
        }
    }
}