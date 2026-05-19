package com.ZapHire.ZapHire_backend.entity;

import com.ZapHire.ZapHire_backend.enums.Role;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)    // ✅ stores "ROLE_ADMIN" string in DB
    @Column(nullable = false)
    private Role role;
}