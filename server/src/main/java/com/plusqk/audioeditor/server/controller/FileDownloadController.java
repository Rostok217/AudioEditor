package com.plusqk.audioeditor.server.controller;

import com.plusqk.audioeditor.server.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.nio.file.Files;

@Controller
@RequestMapping("/api")
public class FileDownloadController {

    private static final Logger logger = LoggerFactory.getLogger(FileDownloadController.class);

    @Value("${storage.uploadsDir:storage/uploads}")
    private String uploadsDir;

    @Value("${storage.wavDir:storage/wav}")
    private String wavDir;

    private final FileStorageService storageService;

    public FileDownloadController(FileStorageService storageService) {
        this.storageService = storageService;
    }

    @GetMapping("/uploads/{filename:.+}")
    @ResponseBody
    public ResponseEntity<Resource> downloadSourceFile(@PathVariable String filename) {
        return serveFile(uploadsDir, filename);
    }

    @GetMapping("/exports/{filename:.+}")
    @ResponseBody
    public ResponseEntity<Resource> downloadExported(@PathVariable String filename) {
        try {
            File file = storageService.loadExportedFile(filename);
            return serveFileObject(file);
        } catch (Exception e) {
            logger.error("Export not found: {}", filename);
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/wav/{filename:.+}")
    @ResponseBody
    public ResponseEntity<Resource> downloadWav(@PathVariable String filename) {
        logger.info("Request to download WAV: {}", filename);
        return serveFile(wavDir, filename);
    }

    private ResponseEntity<Resource> serveFile(String dirPath, String filename) {
        File dir = new File(dirPath).getAbsoluteFile();
        File file = new File(dir, filename);
        return serveFileObject(file);
    }

    private ResponseEntity<Resource> serveFileObject(File file) {
        try {
            logger.info("Serving file from path: {}", file.getAbsolutePath());

            if (!file.exists()) {
                logger.warn("File NOT found at path: {}", file.getAbsolutePath());
                return ResponseEntity.notFound().build();
            }
            if (!file.canRead()) {
                logger.error("File exists but cannot be read (permission?): {}", file.getAbsolutePath());
                return ResponseEntity.status(403).build();
            }

            Resource resource = new FileSystemResource(file);

            String contentType = "application/octet-stream";
            try {
                String probe = Files.probeContentType(file.toPath());
                if (probe != null) contentType = probe;
            } catch (Exception ex) {
                logger.warn("Could not determine content type for {}. Using default.", file.getName());
            }

            return ResponseEntity.ok()
                    .contentLength(file.length())
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(resource);
        } catch (Exception e) {
            logger.error("CRITICAL: Failed to serve file {}", file.getName(), e);
            return ResponseEntity.internalServerError().build();
        }
    }
}