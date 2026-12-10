package com.plusqk.audioeditor.server.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.File;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "audio_filless")
public class AudioFileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(nullable = false)
    private String fileName;

    @Setter
    @Column(nullable = false, unique = true)
    private String filePath;

    @Setter
    private String fileFormat;

    private Double durationSec;
    private Integer sampleRate;

    @Setter
    private Long fileSizeBytes;

    public AudioFileEntity(String fileName, String filePath, String fileFormat) {
        this.fileName = fileName;
        this.filePath = filePath;
        this.fileFormat = fileFormat;
    }

    public static AudioFileEntity fromFile(File f, String format) {
        AudioFileEntity entity = new AudioFileEntity();
        entity.setFileName(f.getName());
        entity.setFilePath(f.getAbsolutePath());
        entity.setFileFormat(format);
        entity.setFileSizeBytes(f.exists() ? f.length() : 0L);
        return entity;
    }

    @Override
    public String toString() {
        return "AudioFileEntity{" +
                "id=" + id +
                ", fileName='" + fileName + '\'' +
                ", fileFormat='" + fileFormat + '\'' +
                ", durationSec=" + durationSec +
                ", sampleRate=" + sampleRate +
                '}';
    }
}
