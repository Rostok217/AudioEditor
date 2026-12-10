package com.plusqk.audioeditor.server.service.impl;

import com.plusqk.audioeditor.server.exception.AlreadyExistsException;
import com.plusqk.audioeditor.server.exception.BadRequestException;
import com.plusqk.audioeditor.server.exception.NotFoundException;
import com.plusqk.audioeditor.server.exception.UnauthorizedException;
import com.plusqk.audioeditor.server.model.AppUser;
import com.plusqk.audioeditor.server.repo.AppUserRepository;
import com.plusqk.audioeditor.server.security.PasswordHasher;
import com.plusqk.audioeditor.server.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private static final int MIN_PASSWORD_LENGTH = 6;

    private final AppUserRepository repo;
    private final PasswordHasher passwordHasher;

    public UserServiceImpl(AppUserRepository repo, PasswordHasher passwordHasher) {
        this.repo = repo;
        this.passwordHasher = passwordHasher;
    }

    @Override
    @Transactional
    public AppUser register(String name, String email, String password) {
        if (isBlank(name) || isBlank(email) || isBlank(password)) {
            throw new BadRequestException("Name, email and password are required");
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new BadRequestException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }

        String cleanName = name.trim();
        String cleanEmail = email.trim().toLowerCase();

        if (repo.findByUserEmail(cleanEmail).isPresent()) {
            throw new AlreadyExistsException("User with this email already exists");
        }

        String hash = passwordHasher.hash(password);
        return repo.save(new AppUser(cleanName, cleanEmail, hash));
    }

    @Override
    @Transactional(readOnly = true)
    public AppUser login(String email, String password) {
        if (isBlank(email) || isBlank(password)) {
            throw new BadRequestException("Email and password are required");
        }

        String cleanEmail = email.trim().toLowerCase();

        // Однакове повідомлення для "немає такого email" і "неправильний пароль",
        // щоб не підказувати, які email зареєстровані в системі.
        AppUser user = repo.findByUserEmail(cleanEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordHasher.matches(password, user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        return user;
    }

    @Override
    public AppUser getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new NotFoundException("User with id=" + id + " not found"));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
