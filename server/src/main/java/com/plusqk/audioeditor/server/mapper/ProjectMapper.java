package com.plusqk.audioeditor.server.mapper;

import com.plusqk.audioeditor.common.dto.FullProjectDTO;
import com.plusqk.audioeditor.common.dto.ProjectResponse;
import com.plusqk.audioeditor.server.model.ProjectEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {TrackMapper.class})
public interface ProjectMapper {

    @Mapping(target = "userId", source = "user.id")
    ProjectResponse toProjectResponse(ProjectEntity project);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "tracks", source = "tracks")
    FullProjectDTO toFullProjectDTO(ProjectEntity project);
}