package com.music.app; // CORRIGIDO PARA BATER COM O CONFIG DO CAPACITOR

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import androidx.annotation.Nullable;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;

public class MediaPlaybackService extends MediaSessionService {

    private ExoPlayer player = null;
    private MediaSession mediaSession = null;

    @Override
    public void onCreate() {
        super.onCreate();

        // Configura o áudio para o sistema entender que é música/mídia
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build();

        // Inicializa o ExoPlayer nativo
        player = new ExoPlayer.Builder(this)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .build();

        // Intent para reabrir o app ao clicar na notificação
        Intent sessionIntent = getPackageManager().getLaunchIntentForPackage(getPackageName());
        PendingIntent sessionActivityPendingIntent = null;
        if (sessionIntent != null) {
            int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    ? PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
                    : PendingIntent.FLAG_UPDATE_CURRENT;
            sessionActivityPendingIntent = PendingIntent.getActivity(this, 0, sessionIntent, flags);
        }

        // Cria a sessão de mídia nativa
        if (sessionActivityPendingIntent != null) {
            mediaSession = new MediaSession.Builder(this, player)
                    .setSessionActivity(sessionActivityPendingIntent)
                    .build();
        }
    }

    @Nullable
    @Override
    public MediaSession onGetSession(MediaSession.ControllerInfo controllerInfo) {
        return mediaSession;
    }

    @Override
    public void onDestroy() {
        if (mediaSession != null) {
            if (player != null) {
                player.release();
            }
            mediaSession.release();
            mediaSession = null;
        }
        super.onDestroy();
    }
}