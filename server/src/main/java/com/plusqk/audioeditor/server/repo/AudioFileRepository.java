package com.plusqk.audioeditor.server.repo;
import com.plusqk.audioeditor.server.model.AudioFileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AudioFileRepository extends JpaRepository<AudioFileEntity, Long> {}