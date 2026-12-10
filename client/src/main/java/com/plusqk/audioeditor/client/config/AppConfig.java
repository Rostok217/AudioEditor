package com.plusqk.audioeditor.client.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

public class AppConfig {

    private static final AppConfig INSTANCE = new AppConfig();

    private final ObjectMapper objectMapper;
    private final String serverUrl;

    private AppConfig() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.serverUrl = "http://localhost:8080/api";
    }

    public static AppConfig get() {
        return INSTANCE;
    }

    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }

    public String getServerUrl() {
        return serverUrl;
    }
}