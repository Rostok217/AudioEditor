package com.plusqk.audioeditor.server.service.impl;

import com.plusqk.audioeditor.server.exception.NotFoundException;
import com.plusqk.audioeditor.server.exception.ProcessingException;
import com.plusqk.audioeditor.server.model.AudioFileEntity;
import com.plusqk.audioeditor.server.model.SegmentEntity;
import com.plusqk.audioeditor.server.model.TrackEntity;
import com.plusqk.audioeditor.server.repo.AudioFileRepository;
import com.plusqk.audioeditor.server.repo.SegmentRepository;
import com.plusqk.audioeditor.server.repo.TrackRepository;
import com.plusqk.audioeditor.server.service.ConverterService;
import com.plusqk.audioeditor.server.service.FileStorageService;
import com.plusqk.audioeditor.server.service.SegmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;

@Service
public class SegmentServiceImpl implements SegmentService {

    private static final Logger logger = LoggerFactory.getLogger(SegmentServiceImpl.class);

    private final SegmentRepository segmentRepo;
    private final TrackRepository trackRepo;
    private final AudioFileRepository audioFileRepo;
    private final FileStorageService storageService;
    private final ConverterService converterService;

    public SegmentServiceImpl(SegmentRepository segmentRepo, TrackRepository trackRepo,
                              AudioFileRepository audioFileRepo, FileStorageService storageService,
                              ConverterService converterService) {
        this.segmentRepo = segmentRepo;
        this.trackRepo = trackRepo;
        this.audioFileRepo = audioFileRepo;
        this.storageService = storageService;
        this.converterService = converterService;
    }

    @Override
    @Transactional
    public SegmentEntity importAudio(Long trackId, MultipartFile file) {
        TrackEntity track = trackRepo.findById(trackId)
                .orElseThrow(() -> new NotFoundException("Track not found"));

        File tempFile = null;
        File wavFile = null;
        try {
            tempFile = storageService.saveTempFile(file);
            wavFile = converterService.convertToWav(tempFile);
            File finalStoredFile = storageService.saveWavFile(wavFile);

            AudioFileEntity audioEntity = new AudioFileEntity();
            audioEntity.setFileName(finalStoredFile.getName());
            audioEntity.setFilePath(finalStoredFile.getAbsolutePath());
            audioEntity.setFileFormat("wav");
            audioEntity.setFileSizeBytes(finalStoredFile.length());
            audioFileRepo.save(audioEntity);

            SegmentEntity segment = new SegmentEntity();
            segment.setTrack(track);
            segment.setAudioFile(audioEntity);
            segment.setStartTimeSec(0.0);
            segment.setEndTimeSec(0.0);

            return segmentRepo.save(segment);

        } catch (Exception e) {
            throw new ProcessingException("Import failed: " + e.getMessage(), e);
        } finally {
            cleanupFiles(tempFile, wavFile);
        }
    }

    @Override
    @Transactional
    public void updateSegmentAudio(Long segmentId, MultipartFile file) {
        SegmentEntity segment = segmentRepo.findById(segmentId)
                .orElseThrow(() -> new NotFoundException("Segment not found"));

        File tempFile = null;
        try {
            tempFile = storageService.saveTempFile(file);
            File finalFile = storageService.saveWavFile(tempFile);

            AudioFileEntity audio = segment.getAudioFile();
            if (audio == null) {
                audio = new AudioFileEntity();
                segment.setAudioFile(audio);
            }
            audio.setFileName(finalFile.getName());
            audio.setFilePath(finalFile.getAbsolutePath());
            audio.setFileSizeBytes(finalFile.length());
            audio.setFileFormat("wav");

            audioFileRepo.save(audio);
            segmentRepo.save(segment);
        } catch (Exception e) {
            throw new ProcessingException("Failed to update segment audio", e);
        } finally {
            if (tempFile != null) storageService.deleteTempFile(tempFile);
        }
    }

    @Override
    public List<SegmentEntity> getSegmentsByTrack(Long trackId) {
        TrackEntity track = trackRepo.findById(trackId)
                .orElseThrow(() -> new NotFoundException("Track not found"));
        return segmentRepo.findByTrackOrderByStartTimeSecAsc(track);
    }

    @Override
    @Transactional
    public void deleteSegment(Long segmentId) {
        if (!segmentRepo.existsById(segmentId)) {
            throw new NotFoundException("Segment not found");
        }
        segmentRepo.deleteById(segmentId);
    }

    private void cleanupFiles(File tempFile, File wavFile) {
        if (tempFile != null && tempFile.exists()) {
            storageService.deleteTempFile(tempFile);
        }
        if (wavFile != null && wavFile.exists() && (tempFile == null || !wavFile.getAbsolutePath().equals(tempFile.getAbsolutePath()))) {
            if (wavFile.getName().startsWith("upload-") || wavFile.getName().contains("tmp")) {
                wavFile.delete();
            }
        }
    }
}