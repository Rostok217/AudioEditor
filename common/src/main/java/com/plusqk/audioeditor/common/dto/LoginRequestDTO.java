package com.plusqk.audioeditor.common.dto;

/**
 * Дані, які клієнт надсилає на сервер при вході в систему.
 */
public record LoginRequestDTO(
        String userEmail,
        String password
) {}
