package com.plusqk.audioeditor.client.model.composite;

import com.plusqk.audioeditor.client.util.PcmUtils;

import javax.sound.sampled.*;
import java.io.File;

public class AudioSegment implements AudioComponent {

    private long id;
    private String name;
    private float[][] samples;

    private float[][] originalSamples;

    private final AudioFormat originalFormat;
    private volatile SourceDataLine line;

    private final double speed = 1.0;

    public AudioSegment(String name, float[][] samples, AudioFormat fmt) {
        this.name = name;
        this.originalFormat = fmt;
        this.originalSamples = samples;
        this.samples = samples;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    @Override public String getName() { return name; }
    @Override public void rename(String newName) { this.name = newName; }

    public float[][] getSamples() { return samples; }

    public void setSamples(float[][] newSamples) {
        stop();
        this.originalSamples = newSamples;
        recalcSamples();
    }

    private void recalcSamples() {
        if (originalSamples == null) return;

        if (speed == 1.0) {
            this.samples = originalSamples;
        } else {
            this.samples = PcmUtils.resample(originalSamples, speed);
        }
    }

    public double getSpeed() {
        return speed;
    }

    @Override
    public AudioFormat getFormat() {
        if (speed == 1.0)
            return originalFormat;
        return originalFormat;
    }

    @Override
    public void play() {
        stop();
        try {
            AudioFormat fmt = getFormat();

            byte[] buf = PcmUtils.toPCM16(samples);

            DataLine.Info info = new DataLine.Info(SourceDataLine.class, fmt);
            SourceDataLine localLine = (SourceDataLine) AudioSystem.getLine(info);

            this.line = localLine;
            localLine.open(fmt);
            localLine.start();

            localLine.write(buf, 0, buf.length);
            localLine.drain();

        } catch (Exception ex) {
            System.out.println("Segment playback interrupted: " + ex.getMessage());
        } finally {
            if (this.line != null) {
                try { this.line.close(); } catch (Exception ignore) {}
                this.line = null;
            }
        }
    }

    @Override
    public void stop() {
        SourceDataLine l = this.line;
        if (l != null) {
            try {
                l.stop();
                l.close();
            } catch (Exception ignore) {}
            finally {
                if (this.line == l) this.line = null;
            }
        }
    }

    @Override
    public double getDurationSec() {
        if (samples == null || samples.length == 0) return 0.0;
        return samples[0].length / getFormat().getSampleRate();
    }

    @Override
    public void exportTo(File out, String formatExt) throws Exception {
        PcmUtils.writeWav(samples, originalFormat, out);
    }
}