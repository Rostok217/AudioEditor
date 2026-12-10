package com.plusqk.audioeditor.client.model.composite;

import com.plusqk.audioeditor.client.util.PcmUtils;

import javax.sound.sampled.AudioFormat;
import java.io.File;

public class AudioTrack extends AbstractAudioComposite {

    private double volume = 1.0;
    public AudioTrack(String name) {
        super(name);
    }

    public void setVolume(double volume) {
        this.volume = Math.max(0.0, Math.min(3.0, volume));
    }

    public double getVolume() {
        return volume;
    }

    @Override
    public void play() {
        for (AudioComponent c : children)
            c.play();
    }

    @Override
    public void stop() {
        for (AudioComponent c : children)
            c.stop();
    }

    @Override
    public void exportTo(File out, String formatExt) throws Exception {
        float[][] raw = PcmUtils.concatTrack(this);
        for (int ch = 0; ch < raw.length; ch++) {
            for (int i = 0; i < raw[ch].length; i++) {
                raw[ch][i] *= (float) volume;
            }
        }
        PcmUtils.writeWav(raw, this.getFormat(), out);
    }

    @Override
    public AudioFormat getFormat() {
        for (AudioComponent c : children) {
            if (c instanceof AudioSegment s) {
                return s.getFormat();
            }
        }
        return PcmUtils.getStandardFormat();
    }
}