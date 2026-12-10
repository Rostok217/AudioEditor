package com.plusqk.audioeditor.server.mapper;

import com.plusqk.audioeditor.common.dto.TrackDTO;
import com.plusqk.audioeditor.server.model.TrackEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {SegmentMapper.class})
public interface TrackMapper {

    @Mapping(target = "name", source = "trackName")
    @Mapping(target = "order", source = "trackOrder")
    @Mapping(target = "isMuted", source = "muted")
    TrackDTO toDto(TrackEntity track);
}