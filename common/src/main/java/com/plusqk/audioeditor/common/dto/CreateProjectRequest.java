package com.plusqk.audioeditor.common.dto;

public record CreateProjectRequest(
        Long userId,
        String projectName
) { }
