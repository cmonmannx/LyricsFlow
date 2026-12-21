package dev.lyricsflow.media;

import dev.lyricsflow.config.LFConfig;
import dev.lyricsflow.util.Http;

public final class SpotifyBackend implements MediaBackend {
    private String status = "lyricsflow.status.connect_spotify";

    @Override
    public Track poll(LFConfig.Source source) {
        if (!SpotifyWeb.connected()) {
            this.status = "lyricsflow.status.connect_spotify";
            return null;
        } else {
            Track t = SpotifyWeb.nowPlaying();
            this.status = t == null ? "lyricsflow.status.nothing" : "lyricsflow.status.playing";
            return t;
        }
    }

    @Override
    public byte[] cover() {
        String u = SpotifyWeb.coverUrl();
        if (u != null && !u.isEmpty()) {
            try {
                return Http.getBytes(u);
            } catch (Throwable e) {
                return null;
            }
        } else {
            return null;
        }
    }

    @Override
    public void playPause() {
        SpotifyWeb.command("PUT", SpotifyWeb.isPlaying() ? "pause" : "play");
    }

    @Override
    public void next() {
        SpotifyWeb.command("POST", "next");
    }

    @Override
    public void previous() {
        SpotifyWeb.command("POST", "previous");
    }

    @Override
    public void setRepeat(int mode) {
        SpotifyWeb.setRepeat(mode);
    }

    @Override
    public void seek(long ms) {
        SpotifyWeb.command("PUT", "seek?position_ms=" + Math.max(0L, ms));
    }

    @Override
    public String statusKey() {
        return this.status;
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public void close() {
    }
}
