package com.plusqk.audioeditor.client.net;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ClientApiError(
        String message,
        String error,
        int status,
        String timestamp
) {}