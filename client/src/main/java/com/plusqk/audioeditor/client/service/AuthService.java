package com.plusqk.audioeditor.client.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.plusqk.audioeditor.client.config.AppConfig;
import com.plusqk.audioeditor.client.net.ApiClient;
import com.plusqk.audioeditor.common.dto.LoginRequestDTO;
import com.plusqk.audioeditor.common.dto.RegisterRequestDTO;
import com.plusqk.audioeditor.common.dto.UserDTO;

public class AuthService {

    private final ApiClient api = ApiClient.getInstance();
    private final ObjectMapper mapper = AppConfig.get().getObjectMapper();

    /** Реєстрація: POST /api/users/register */
    public UserDTO register(String name, String email, String password) throws Exception {
        RegisterRequestDTO req = new RegisterRequestDTO(name, email, password);
        String json = api.postJson("/users/register", req);
        return mapper.readValue(json, UserDTO.class);
    }

    /** Вхід: POST /api/users/login */
    public UserDTO login(String email, String password) throws Exception {
        LoginRequestDTO req = new LoginRequestDTO(email, password);
        String json = api.postJson("/users/login", req);
        return mapper.readValue(json, UserDTO.class);
    }
}
