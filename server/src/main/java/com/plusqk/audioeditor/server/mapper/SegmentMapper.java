package com.plusqk.audioeditor.server.mapper;

import com.plusqk.audioeditor.common.dto.SegmentDTO;
import com.plusqk.audioeditor.server.model.SegmentEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface SegmentMapper {

    @Mapping(target = "startTime", source = "startTimeSec")
    @Mapping(target = "endTime", source = "endTimeSec")
    @Mapping(target = "name", source = "audioFile.fileName", defaultValue = "unknown")
    @Mapping(target = "wavPath", source = "audioFile.fileName", qualifiedByName = "fileNameToUrl")
    SegmentDTO toDto(SegmentEntity segment);

    @Named("fileNameToUrl")
    default String fileNameToUrl(String fileName) {
        if (fileName == null) return null;
        return "/wav/" + fileName;
    }
}