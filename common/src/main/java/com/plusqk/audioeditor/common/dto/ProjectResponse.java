package com.plusqk.audioeditor.common.dto;

public record ProjectResponse(
        Long id,
        String projectName,
        Long userId
) { }