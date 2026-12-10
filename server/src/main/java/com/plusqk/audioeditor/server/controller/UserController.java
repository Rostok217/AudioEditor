package com.plusqk.audioeditor.server.controller;

import com.plusqk.audioeditor.common.dto.LoginRequestDTO;
import com.plusqk.audioeditor.common.dto.RegisterRequestDTO;
import com.plusqk.audioeditor.common.dto.UserDTO;
import com.plusqk.audioeditor.server.mapper.UserMapper;
import com.plusqk.audioeditor.server.model.AppUser;
import com.plusqk.audioeditor.server.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    public UserController(UserService userService, UserMapper userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }

    /** Реєстрація нового користувача. */
    @PostMapping("/register")
    public ResponseEntity<UserDTO> register(@RequestBody RegisterRequestDTO req) {
        AppUser user = userService.register(req.userName(), req.userEmail(), req.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(userMapper.toDto(user));
    }

    /** Вхід існуючого користувача. */
    @PostMapping("/login")
    public ResponseEntity<UserDTO> login(@RequestBody LoginRequestDTO req) {
        AppUser user = userService.login(req.userEmail(), req.password());
        return ResponseEntity.ok(userMapper.toDto(user));
    }
}
