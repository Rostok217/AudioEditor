package com.plusqk.audioeditor.common.dto;

public record ExportResponseDTO(
        String fileName,
        String downloadUrl
) {}