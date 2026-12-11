package com.thaibizsoftware.radio;

import android.content.Intent;
import androidx.annotation.Nullable;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;

public class RadioService extends MediaSessionService {
    private MediaSession mediaSession = null;

    @Override
    public void onCreate() {
        super.onCreate();

        // ตั้งค่า AudioAttributes เพื่อให้ระบบรู้ว่าเป็นเสียงเพลง/วิทยุ
        // หากมีสายเรียกเข้า แอปจะหยุดเสียงชั่วคราวให้อัตโนมัติ (Audio Focus)
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build();

        ExoPlayer player = new ExoPlayer.Builder(this)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true) // หยุดเล่นอัตโนมัติเมื่อหูฟังหลุด
                .build();

        mediaSession = new MediaSession.Builder(this, player).build();
    }

    @Nullable
    @Override
    public MediaSession onGetSession(MediaSession.ControllerInfo controllerInfo) {
        return mediaSession;
    }




    @Override
    public void onDestroy() {
        if (mediaSession != null) {
            mediaSession.getPlayer().release();
            mediaSession.release();
            mediaSession = null;
        }
        super.onDestroy();
    }

    @Override
    public void onTaskRemoved(@Nullable Intent rootIntent) {
        // เมื่อปัดแอปทิ้ง ให้หยุดการเล่นเสียงและทำลายเครื่องเล่นทันที
        if (mediaSession != null) {
            ExoPlayer player = (ExoPlayer) mediaSession.getPlayer();
            player.stop(); // หยุดเล่นเสียง
            player.release(); // ทำลายอ็อบเจกต์เครื่องเล่นเสียง
        }
        stopSelf(); // ปิด Service นี้ทันที
        super.onTaskRemoved(rootIntent);
    }
}
