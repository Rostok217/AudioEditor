package com.plusqk.audioeditor.common.dto;

/**
 * Дані, які клієнт надсилає на сервер при реєстрації нового користувача.
 */
public record RegisterRequestDTO(
        String userName,
        String userEmail,
        String password
) {}
