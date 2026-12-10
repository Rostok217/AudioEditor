package com.plusqk.audioeditor.server.service;

import com.plusqk.audioeditor.server.exception.ProcessingException;
import com.plusqk.audioeditor.server.service.adapter.IAudioFormatAdapter;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.List;

@Service
public class ConverterService {
    private final List<IAudioFormatAdapter> adapters;
    private final FileStorageService storage;

    public ConverterService(List<IAudioFormatAdapter> adapters, FileStorageService storage) {
        this.adapters = adapters;
        this.storage = storage;
    }

    public File export(File wavFile, String targetFormat, String exportBaseName) throws ProcessingException {
        File converted;
        try {
            converted = findAdapterAndConvert(wavFile, targetFormat);
        } catch (Exception e) {
            throw new ProcessingException("Failed to convert WAV to " + targetFormat, e);
        }

        try {
            String finalName = exportBaseName + "." + targetFormat.toLowerCase();
            return storage.saveExportedFile(converted, finalName);
        } catch (Exception e) {
            throw new ProcessingException("Failed to save exported file", e);
        } finally {
            if (converted != null && !converted.equals(wavFile)) {
                storage.deleteTempFile(converted);
            }
        }
    }

    public File convertToWav(File sourceFile) throws ProcessingException {
        if (sourceFile.getName().toLowerCase().endsWith(".wav")) {
            return sourceFile;
        }
        try {
            return findAdapterAndConvert(sourceFile, "wav");
        } catch (Exception e) {
            throw new ProcessingException("Failed to convert source file to WAV", e);
        }
    }

    private File findAdapterAndConvert(File inputFile, String format) throws Exception {
        for (IAudioFormatAdapter adapter : adapters) {
            if (adapter.supports(format)) {
                return adapter.convert(inputFile, format);
            }
        }
        throw new ProcessingException("Format not supported: " + format);
    }
}