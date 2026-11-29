package lemmini.sound;

import java.util.ArrayList;
import java.util.Collections;
//import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.apache.commons.io.FilenameUtils;

import lemmini.game.Core;
import lemmini.game.LemException;
import lemmini.game.LemGame;
import lemmini.game.Resource;
import lemmini.game.ResourceException;

/*
 * Copyright 2009 Volker Oth
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/**
 * Play background music. Abstraction layer for ModMusic and MidiMusic.
 *
 * @author Volker Oth
 * Modified by Ryan Sakowski
 */
public class Music {

    /** music type */
    public static enum Type {
        /** no type */
        NONE,
        /** MIDI music */
        MIDI,
        /** MOD music */
        MOD,
        /** Wave music */
        WAVE
    }

    /** music type */
    private static Type type;
    /** currently playing? */
    private static boolean playing;
    /** Music playlist */
    private static List<String> musicPlaylist = new ArrayList<>(); // TODO Allow user to specify a default playlist via a file in 'music'
    /** Current playlist position */
    private static int playlistPosition = 0;
    /** Last track played from playlist */
    private static String lastPlaylistTrack = "";
    /** MOD music object */
    private static ModMusic modMusic;
    /** MIDI music object */
    private static MidiMusic midiMusic;
    /** Wave music object */
    private static WaveMusic waveMusic;
    /** music gain */
    private static double gain = 1.0;
    private static MusicPlayer musicPlayer;
    private static boolean midiAvailable;


    /**
     * Initialization.
     */
    public static void init() {
        type = Type.NONE;
        playing = false;
        modMusic = new ModMusic();
        waveMusic = new WaveMusic();
        try {
            midiMusic = new MidiMusic();
            midiAvailable = true;
        } catch (LemException e) {
            midiAvailable = false;
        }
    }

    /**
     * Load music file.
     */
    public static void load(final String fName) throws ResourceException, LemException {
        close();
        playing = false;
        Resource resource = Core.findResource(fName, Core.MUSIC_EXTENSIONS);
        switch (FilenameUtils.getExtension(resource.getFileName()).toLowerCase(Locale.ROOT)) {
            case "mid":
                if (!midiAvailable) {
                    throw new LemException("MIDI not supported.");
                }
                musicPlayer = midiMusic;
                type = Type.MIDI;
                break;
            case "mod":
            case "s3m":
            case "xm":
                musicPlayer = modMusic;
                type = Type.MOD;
                break;
            default:
                musicPlayer = waveMusic;
                type = Type.WAVE;
                break;
        }
        musicPlayer.load(resource, true);
    }
    
    public static boolean tryLoadMusic(String music) {
        if (music == null || music.isBlank())
            return false;
        try {
            load("music/" + music);
            return true;
        }
        catch (ResourceException | LemException ex) {
            return false;
        }
    }

    /**
     * Get file name of a random track.
     */
    public static String getRandomTrack(final String style) {
        if (!style.isEmpty()) {
            List<String> musicList = Core.searchForResources("music/" + style + "/", true, Core.MUSIC_EXTENSIONS).stream()
                    .map(FilenameUtils::removeExtension).map(music -> music.toLowerCase(Locale.ROOT))
                    .filter(music -> !music.endsWith("_intro")).distinct().collect(Collectors.toList());
            if (musicList.size() > 0) {
                double r = Math.random() * musicList.size();
                return style + "/" + musicList.get((int) r);
            }
        }

        List<String> musicList = Core.searchForResources("music/", true, Core.MUSIC_EXTENSIONS).stream()
                .map(FilenameUtils::removeExtension).map(music -> music.toLowerCase(Locale.ROOT))
                .filter(music -> !music.endsWith("_intro")).distinct().collect(Collectors.toList());
        double r = Math.random() * musicList.size();
        return musicList.get((int) r);
    }
    
    /**
     * Get a list of all available music tracks.
     */
    private static List<String> getMusicList(final String style) {

        List<String> musicList = Core.searchForResources(
                "music/" + style + "/",
                true,
                Core.MUSIC_EXTENSIONS
        ).stream()
                .map(FilenameUtils::removeExtension)
                .map(music -> music.toLowerCase(Locale.ROOT))
                .filter(music -> !music.endsWith("_intro"))
                .map(music -> style.isEmpty() ? music : style + "/" + music)
                .distinct()
                .collect(Collectors.toList());

        if (musicList.isEmpty() && !style.isEmpty())
            return getMusicList("");

        return musicList;
    }
    

	/**
	 * Get the next track from the shuffled playlist.
	 */
	public static String getNextPlaylistTrack() {
	    if (musicPlaylist.isEmpty()) {
	        musicPlaylist = getMusicList("");
	        Collections.shuffle(musicPlaylist);
	        playlistPosition = 0;
	    }
	    if (musicPlaylist.isEmpty())
	        return "";
	    String music = musicPlaylist.get(playlistPosition);
	    playlistPosition++;
	    if (playlistPosition >= musicPlaylist.size())
	        playlistPosition = 0;
	    return music;
	}

    /**
     * Play music.
     */
    public static void play() {
    	if (LemGame.isReplayCheck())
    		return;
    	
        if (musicPlayer != null) {
            musicPlayer.play();
            playing = true;
        }
    }

    /**
     * Stop music.
     */
    public static void stop() {
        if (musicPlayer != null) {
            musicPlayer.stop();
        }
        playing = false;
    }

    /**
     * Close music.
     */
    public static void close() {
        if (musicPlayer != null) {
            musicPlayer.close();
        }
        playing = false;
    }

    /**
     * Check if music is currently playing
     */
    public static boolean isPlaying() {
        return playing;
    }

    /**
     * Get current music gain (1.0=100%)
     */
    public static double getGain() {
        return gain;
    }

    /**
     * Set music gain
     */
    public static void setGain(final double gn) {
        gain = gn;
        if (musicPlayer != null) {
            musicPlayer.setGain(gain);
        }
    }

    /**
     * Get current music type.
     */
    public static Type getType() {
        return type;
    }
}
