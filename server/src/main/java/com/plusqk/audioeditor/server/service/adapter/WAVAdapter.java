package com.plusqk.audioeditor.server.service.adapter;

import com.plusqk.audioeditor.server.exception.ProcessingException;
import org.springframework.stereotype.Component;
import java.io.File;

@Component
public class WAVAdapter implements IAudioFormatAdapter {

    private final FFmpegAdapter ffmpegAdapter;

    public WAVAdapter(FFmpegAdapter ffmpegAdapter) {
        this.ffmpegAdapter = ffmpegAdapter;
    }

    @Override
    public File convert(File inputFile, String targetFormat) throws ProcessingException {
        System.out.println("Використовується WAVAdapter → FFmpeg");
        return ffmpegAdapter.convert(inputFile, "wav");
    }

    @Override
    public boolean supports(String format) {
        return "wav".equalsIgnoreCase(format);
    }
}