package org.telegram.messenger;

import android.content.Context;
import android.media.MediaPlayer;

/**
 * Tele iOS — plays the bundled send/receive message sounds while a chat page
 * is open. Files live in res/raw; each play creates a short-lived MediaPlayer
 * that releases itself on completion.
 */
public class MessageSoundPlayer {

    private static MessageSoundPlayer instance;

    public static MessageSoundPlayer getInstance() {
        if (instance == null) {
            synchronized (MessageSoundPlayer.class) {
                if (instance == null) {
                    instance = new MessageSoundPlayer();
                }
            }
        }
        return instance;
    }

    public void playSend(Context context) {
        play(context, R.raw.ios_msg_send);
    }

    public void playReceive(Context context) {
        play(context, R.raw.ios_msg_receive);
    }

    private void play(Context context, int res) {
        try {
            MediaPlayer player = MediaPlayer.create(context.getApplicationContext(), res);
            if (player != null) {
                player.setOnCompletionListener(MediaPlayer::release);
                player.start();
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
