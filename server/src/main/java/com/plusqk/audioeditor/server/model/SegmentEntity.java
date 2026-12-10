package com.plusqk.audioeditor.server.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "segments")
public class SegmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "track_id")
    private TrackEntity track;

    @ManyToOne(optional = false)
    @JoinColumn(name = "audio_file_id")
    private AudioFileEntity audioFile;

    @Column(nullable = false)
    private double startTimeSec;

    @Column(nullable = false)
    private double endTimeSec;

}
