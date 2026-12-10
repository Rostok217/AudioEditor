package com.plusqk.audioeditor.server.service;

import com.plusqk.audioeditor.server.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Logger logger = LoggerFactory.getLogger(FileStorageService.class);

    @Value("${storage.uploadsDir:storage/uploads}")
    private String uploadsDir;

    @Value("${storage.wavDir:storage/wav}")
    private String wavDir;

    @Value("${storage.exportsDir:storage/exports}")
    private String exportsDir;

    public File saveTempFile(MultipartFile multipartFile) throws IOException {
        Path uploadPath = Path.of(uploadsDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        String originalFilename = multipartFile.getOriginalFilename();
        String extension;

        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        } else {
            extension = ".tmp";
        }

        String uniqueName = "upload-" + UUID.randomUUID() + extension;

        Path targetFile = uploadPath.resolve(uniqueName);
        multipartFile.transferTo(targetFile);

        logger.info("Uploaded temp file saved to: {}", targetFile.toAbsolutePath());
        return targetFile.toFile();
    }

    public File saveWavFile(File wavFile) throws IOException {
        Path wavPath = Path.of(wavDir);
        if (!Files.exists(wavPath)) {
            Files.createDirectories(wavPath);
        }

        Path target = wavPath.resolve(wavFile.getName());
        Files.copy(wavFile.toPath(), target, StandardCopyOption.REPLACE_EXISTING);

        logger.info("WAV file saved to: {}", target.toAbsolutePath());
        return target.toFile();
    }

    public File saveExportedFile(File sourceFile, String finalName) throws IOException {
        Path exportPath = Path.of(exportsDir);

        if (!Files.exists(exportPath)) {
            Files.createDirectories(exportPath);
        }

        Path targetPath = exportPath.resolve(finalName);
        Files.copy(sourceFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        logger.info("Exported file saved at: {} ({} bytes)", targetPath.toAbsolutePath(), Files.size(targetPath));

        return targetPath.toFile();
    }

    public File loadExportedFile(String filename) throws NotFoundException {
        Path exportPath = Path.of(exportsDir);
        Path filePath = exportPath.resolve(filename).toAbsolutePath();

        if (!filePath.startsWith(exportPath.toAbsolutePath())) {
            throw new NotFoundException("Cannot access file outside exports directory: " + filename);
        }

        File file = filePath.toFile();
        if (file.exists() && file.canRead()) {
            return file;
        } else {
            throw new NotFoundException("File not found or not readable: " + filename);
        }
    }

    public void deleteTempFile(File file) {
        if (file != null && file.exists()) {
            boolean deleted = file.delete();
            if (deleted) {
                logger.debug("Temp file deleted: {}", file.getName());
            } else {
                logger.warn("Failed to delete temp file: {}", file.getAbsolutePath());
            }
        }
    }
}