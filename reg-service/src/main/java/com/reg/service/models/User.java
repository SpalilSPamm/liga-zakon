package com.reg.service.models;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "users")
@FieldDefaults(level = AccessLevel.PRIVATE)
@EntityListeners(AuditingEntityListener.class)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Version
    Long version;

    @Column(name = "first_name", nullable = false, length = 64)
    String firstName;
    @Column(name = "last_name", nullable = false, length = 64)
    String lastName;
    @Column(nullable = false, length = 64)
    String patronymic;
    @Column(nullable = false, unique = true)
    String email;
    @Column(name = "phone_number", nullable = false, unique = true, length = 32)
    String phoneNumber;
    @CreatedDate
    @Column(nullable = false, updatable = false)
    OffsetDateTime creationTime;

    public String getFullName() {
        return String.format("%s %s %s", lastName, firstName, patronymic);
    }
}
