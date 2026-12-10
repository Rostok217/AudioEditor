package com.plusqk.audioeditor.server.mapper;

import com.plusqk.audioeditor.common.dto.UserDTO;
import com.plusqk.audioeditor.server.model.AppUser;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(target = "userName", source = "userName")
    @Mapping(target = "userEmail", source = "userEmail")
    UserDTO toDto(AppUser entity);
}