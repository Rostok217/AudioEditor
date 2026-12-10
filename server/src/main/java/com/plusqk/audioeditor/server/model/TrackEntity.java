package com.plusqk.audioeditor.server.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@Table(
        name = "Tracks",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_track_project_name",
                columnNames = {"project_id", "track_name"}
        )
)
public class TrackEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(name = "track_name", nullable = false, length = 50)
    private String trackName;

    @Setter
    @Column(nullable = false)
    private int trackOrder;

    @Setter
    private double volume = 1.0;

    @Setter
    private boolean muted = false;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id")
    private ProjectEntity project;

    @OneToMany(mappedBy = "track", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startTimeSec ASC")
    private List<SegmentEntity> segments = new ArrayList<>();

    public TrackEntity(ProjectEntity project, String name, int order) {
        this.project = project;
        this.trackName = name;
        this.trackOrder = order;
    }
}
