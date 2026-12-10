package com.plusqk.audioeditor.server.service;

import com.plusqk.audioeditor.server.model.AppUser;

public interface UserService {
    AppUser register(String name, String email, String password);
    AppUser login(String email, String password);
    AppUser getById(Long id);
}
