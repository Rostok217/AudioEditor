package com.plusqk.audioeditor.server.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@NoArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@Table(name = "users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(nullable = false, length = 50)
    private String userName;

    @Setter
    @Column(nullable = false, unique = true, length = 100)
    private String userEmail;

    /**
     * Пароль у відкритому вигляді НЕ зберігається.
     * Тут лежить тільки його хеш у форматі "ітерації:сіль:хеш".
     */
    @Setter
    @Column(length = 255)
    private String passwordHash;

    public AppUser(String userName, String userEmail, String passwordHash) {
        this.userName = userName;
        this.userEmail = userEmail;
        this.passwordHash = passwordHash;
    }
}
