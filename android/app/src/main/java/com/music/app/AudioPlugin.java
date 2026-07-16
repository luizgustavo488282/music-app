package com.music.app;

import android.content.ComponentName;
import android.net.Uri;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@CapacitorPlugin(name = "AudioPlugin")
public class AudioPlugin extends Plugin {

    private MediaController mediaController = null;
    private final ScheduledExecutorService progressExecutor = Executors.newSingleThreadScheduledExecutor();

    @Override
    public void load() {
        super.load();
    }

    private void initController(Runnable onReady) {
        if (mediaController != null) {
            onReady.run();
            return;
        }

        getActivity().runOnUiThread(() -> {
            SessionToken sessionToken = new SessionToken(getContext(), new ComponentName(getContext(), MediaPlaybackService.class));
            ListenableFuture<MediaController> controllerFuture = new MediaController.Builder(getContext(), sessionToken).buildAsync();

            controllerFuture.addListener(() -> {
                try {
                    mediaController = controllerFuture.get();
                    attachPlayerListener();
                    startProgressLoop();
                    onReady.run();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, MoreExecutors.directExecutor());
        });
    }

    private void attachPlayerListener() {
        mediaController.addListener(new Player.Listener() {
            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                JSObject data = new JSObject();
                data.put("isPlaying", isPlaying);
                notifyListeners("playbackStateChanged", data);
            }

            @Override
            public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_ENDED) {
                    notifyListeners("trackEnded", new JSObject());
                }
            }
        });
    }

    private void startProgressLoop() {
        progressExecutor.scheduleAtFixedRate(() -> {
            if (mediaController == null) return;
            getActivity().runOnUiThread(() -> {
                if (mediaController.getDuration() > 0) {
                    JSObject data = new JSObject();
                    data.put("position", mediaController.getCurrentPosition());
                    data.put("duration", mediaController.getDuration());
                    notifyListeners("progressUpdate", data);
                }
            });
        }, 0, 500, TimeUnit.MILLISECONDS);
    }

    @PluginMethod
    public void playTrack(PluginCall call) {
        String url = call.getString("url");
        String title = call.getString("title", "Desconhecido");
        String artist = call.getString("artist", "Desconhecido");
        String artwork = call.getString("thumb", null);

        if (url == null) {
            call.reject("URL da música é obrigatória");
            return;
        }

        initController(() -> getActivity().runOnUiThread(() -> {
            if (mediaController == null) {
                call.reject("Player de áudio não inicializado");
                return;
            }
            MediaMetadata.Builder metaBuilder = new MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist);
            if (artwork != null) {
                metaBuilder.setArtworkUri(Uri.parse(artwork));
            }

            MediaItem mediaItem = new MediaItem.Builder()
                    .setUri(url)
                    .setMediaMetadata(metaBuilder.build())
                    .build();

            mediaController.setMediaItem(mediaItem);
            mediaController.prepare();
            mediaController.play();
            call.resolve();
        }));
    }

    @PluginMethod
    public void pauseTrack(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            if (mediaController != null) {
                mediaController.pause();
                call.resolve();
            } else {
                call.reject("Player não disponível");
            }
        });
    }

    @PluginMethod
    public void resumeTrack(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            if (mediaController != null) {
                mediaController.play();
                call.resolve();
            } else {
                call.reject("Player não disponível");
            }
        });
    }

    @PluginMethod
    public void seekTo(PluginCall call) {
        Long positionMs = call.getLong("position");
        getActivity().runOnUiThread(() -> {
            if (mediaController != null && positionMs != null) {
                mediaController.seekTo(positionMs);
                call.resolve();
            } else {
                call.reject("Player não disponível");
            }
        });
    }

    @PluginMethod
    public void isPlaying(PluginCall call) {
        JSObject result = new JSObject();
        result.put("isPlaying", mediaController != null && mediaController.isPlaying());
        call.resolve(result);
    }
}