package com.plusqk.audioeditor.server.service.adapter;

import com.plusqk.audioeditor.server.exception.ProcessingException;
import org.springframework.stereotype.Component;
import java.io.File;

@Component
public class OGGAdapter implements IAudioFormatAdapter {

    private final FFmpegAdapter ffmpegAdapter;

    public OGGAdapter(FFmpegAdapter ffmpegAdapter) {
        this.ffmpegAdapter = ffmpegAdapter;
    }

    @Override
    public File convert(File inputFile, String targetFormat) throws ProcessingException {
        System.out.println("Використовується OGGAdapter → FFmpeg");
        return ffmpegAdapter.convert(inputFile, "ogg");
    }

    @Override
    public boolean supports(String format) {
        return "ogg".equalsIgnoreCase(format);
    }
}