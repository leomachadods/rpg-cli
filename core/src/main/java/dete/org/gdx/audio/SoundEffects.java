package dete.org.gdx.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Manages loading, playback, mute toggling, and disposal of all audio assets.
 */
public final class SoundEffects implements Disposable {

    public enum Cue {
        MOVE("audio/sfx_move.wav"),
        CONFIRM("audio/sfx_confirm.wav"),
        CANCEL("audio/sfx_cancel.wav"),
        HIT("audio/sfx_hit.wav"),
        CRIT("audio/sfx_crit.wav"),
        DEFEND("audio/sfx_defend.wav"),
        HEAL("audio/sfx_heal.wav"),
        VICTORY("audio/sfx_victory.wav"),
        DEFEAT("audio/sfx_defeat.wav");

        public final String path;

        Cue(String path) {
            this.path = path;
        }
    }

    private final Map<Cue, Sound> sounds = new EnumMap<>(Cue.class);
    private Music battleMusic;
    private boolean muted;
    private boolean battleMusicRequested;

    public SoundEffects() {
        for (Cue cue : Cue.values()) {
            if (Gdx.files.internal(cue.path).exists()) {
                sounds.put(cue, Gdx.audio.newSound(Gdx.files.internal(cue.path)));
            }
        }
        String musicPath = "audio/battle_loop.wav";
        if (Gdx.files.internal(musicPath).exists()) {
            battleMusic = Gdx.audio.newMusic(Gdx.files.internal(musicPath));
            battleMusic.setLooping(true);
            battleMusic.setVolume(0.32f);
        }
    }

    public void play(Cue cue) {
        if (muted) {
            return;
        }
        Sound sound = sounds.get(cue);
        if (sound != null) {
            sound.play(0.55f);
        }
    }

    public void startBattleMusic() {
        battleMusicRequested = true;
        if (battleMusic != null && !muted && !battleMusic.isPlaying()) {
            battleMusic.play();
        }
    }

    public void stopBattleMusic() {
        battleMusicRequested = false;
        if (battleMusic != null) {
            battleMusic.stop();
        }
    }

    public boolean isMuted() {
        return muted;
    }

    public boolean toggleMute() {
        muted = !muted;
        if (battleMusic != null) {
            if (muted) {
                battleMusic.pause();
            } else if (battleMusicRequested) {
                battleMusic.play();
            }
        }
        return muted;
    }

    @Override
    public void dispose() {
        for (Sound sound : sounds.values()) {
            sound.dispose();
        }
        sounds.clear();
        if (battleMusic != null) {
            battleMusic.dispose();
        }
    }
}
