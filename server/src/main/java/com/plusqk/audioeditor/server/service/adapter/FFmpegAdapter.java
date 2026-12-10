package com.plusqk.audioeditor.server.service.adapter;

import com.plusqk.audioeditor.server.exception.ProcessingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
public class FFmpegAdapter {

    @Value("${ffmpeg.path:ffmpeg}")
    private String ffmpegPath;

    public File convert(File inputFile, String targetFormat) throws ProcessingException {
        String baseName = inputFile.getName().replaceAll("\\.[^.]+$", "");
        File out;

        try {
            out = File.createTempFile(baseName + "-", "." + targetFormat);
        } catch (IOException e) {
            throw new ProcessingException("Failed to create temp file for conversion", e);
        }


        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpegPath);
        cmd.add("-y");
        cmd.add("-i");
        cmd.add(inputFile.getAbsolutePath());
        if ("mp3".equalsIgnoreCase(targetFormat)) {
            cmd.add("-codec:a"); cmd.add("libmp3lame");
            cmd.add("-qscale:a"); cmd.add("2");
        }
        if ("ogg".equalsIgnoreCase(targetFormat)) {
            cmd.add("-codec:a"); cmd.add("libvorbis");
            cmd.add("-qscale:a"); cmd.add("5");
        }
        if ("flac".equalsIgnoreCase(targetFormat)) {
            cmd.add("-compression_level");
            cmd.add("5");
        }


        cmd.add(out.getAbsolutePath());

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process p;
        int code;

        try {
            p = pb.start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                while (br.readLine() != null) { /* log consume */ }
            }
            code = p.waitFor();
        } catch (Exception e) {
            throw new ProcessingException("FFmpeg execution failed. Check if FFmpeg is installed and accessible.", e);
        }

        if (code != 0) {
            throw new ProcessingException("FFmpeg exited with non-zero code " + code + ". Input file: " + inputFile.getName());
        }
        return out;
    }
}