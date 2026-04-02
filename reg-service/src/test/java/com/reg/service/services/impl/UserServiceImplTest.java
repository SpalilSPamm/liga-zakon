package com.reg.service.services.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reg.service.BaseIntegrationTest;
import com.reg.service.dtos.UserCreateDTO;
import com.reg.service.dtos.UserRegisteredEvent;
import com.reg.service.dtos.UserResponseDTO;
import com.reg.service.models.OutboxMessage;
import com.reg.service.repositories.OutboxRepository;
import com.reg.service.repositories.UserRepository;
import com.reg.service.utils.exceptions.AlreadyExistsException;
import com.reg.service.utils.exceptions.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class UserServiceImplTest extends BaseIntegrationTest {

    @Autowired
    private UserServiceImpl userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OutboxRepository outboxRepository;

    @Autowired
    private ObjectMapper objectMapper;


    @BeforeEach
    void cleanUp() {
        outboxRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Should successfully register user and save message to outbox")
    void registerUser_Success_SavesToOutbox() throws JsonProcessingException {

        UserCreateDTO dto = new UserCreateDTO(
                "Test", "Test", "Testenko",
                "test@example.com", "+380501112233"
        );

        UserResponseDTO result = userService.registerUser(dto);

        assertThat(userRepository.existsByEmail(dto.email())).isTrue();
        assertThat(result.email()).isEqualTo(dto.email());

        List<OutboxMessage> outboxMessages = outboxRepository.findAll();
        assertThat(outboxMessages).hasSize(1);

        OutboxMessage message = outboxMessages.get(0);
        assertThat(message.getAggregateId()).isEqualTo(dto.email());
        assertThat(message.getStatus().toString()).isEqualTo("PENDING");

        UserRegisteredEvent event = objectMapper.readValue(message.getPayload(), UserRegisteredEvent.class);
        assertThat(event.email()).isEqualTo(dto.email());
        assertThat(event.fullName()).contains("Test Test Testenko");
    }

    @Test
    @DisplayName("Should not create outbox message if user registration fails")
    void registerUser_EmailExists_NoOutboxMessageCreated() {

        UserCreateDTO existing = new UserCreateDTO("І", "І", "І", "dup@mail.com", "+380001");
        userService.registerUser(existing);
        int initialOutboxSize = outboxRepository.findAll().size();

        UserCreateDTO duplicate = new UserCreateDTO("П", "П", "П", "dup@mail.com", "+380002");

        assertThrows(AlreadyExistsException.class, () -> userService.registerUser(duplicate));

        assertThat(outboxRepository.findAll()).hasSize(initialOutboxSize);
    }

    @Test
    @DisplayName("Should throw AlreadyExistsException when email is taken")
    void registerUser_EmailAlreadyExists_ThrowsException() {
        UserCreateDTO existingUser = new UserCreateDTO(
                "Петро", "Петров", "Петрович",
                "busy@example.com", "+380991112233"
        );
        userService.registerUser(existingUser);

        UserCreateDTO newUser = new UserCreateDTO(
                "Новий", "Юзер", "Олександрович",
                "busy@example.com", "+380500000000"
        );

        assertThrows(AlreadyExistsException.class, () -> userService.registerUser(newUser));
    }

    @Test
    @DisplayName("Should throw AlreadyExistsException when phone number is taken")
    void registerUser_PhoneAlreadyExists_ThrowsException() {

        String commonPhone = "+380991112233";
        userService.registerUser(new UserCreateDTO("П", "П", "П", "user1@mail.com", commonPhone));

        UserCreateDTO newUser = new UserCreateDTO(
                "І", "І", "І",
                "user2@mail.com", commonPhone
        );

        assertThrows(AlreadyExistsException.class, () -> userService.registerUser(newUser));
    }

    @Test
    @DisplayName("Should return an empty page when no users exist")
    void getAllUsers_EmptyDatabase_ReturnsEmptyPage() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<UserResponseDTO> result = userService.getAllUsers(pageable);

        assertThat(result.getTotalElements()).isZero();
        assertThat(result.getContent()).isEmpty();
    }

    @Test
    @DisplayName("Should return a page of users with correct mapping")
    void getAllUsers_UsersExist_ReturnsPopulatedPage() {

        saveUser("Іван", "ivan@mail.com", "+380501111111");
        saveUser("Петро", "petro@mail.com", "+380502222222");

        Pageable pageable = PageRequest.of(0, 10);

        Page<UserResponseDTO> result = userService.getAllUsers(pageable);

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).hasSize(2);

        UserResponseDTO firstUser = result.getContent().get(0);
        assertThat(firstUser.email()).isIn("ivan@mail.com", "petro@mail.com");
        assertThat(firstUser.fullName()).contains("Іван").contains("Іванов");
    }

    @Test
    @DisplayName("Should correctly apply pagination and sorting")
    void getAllUsers_PaginationAndSorting_WorksCorrectly() {

        saveUser("User 1", "user1@mail.com", "+380500000001");
        saveUser("User 2", "user2@mail.com", "+380500000002");
        saveUser("User 3", "user3@mail.com", "+380500000003");

        Pageable pageable = PageRequest.of(0, 2, Sort.by("email").descending());

        Page<UserResponseDTO> result = userService.getAllUsers(pageable);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);

        assertThat(result.getContent().get(0).email()).isEqualTo("user3@mail.com");
        assertThat(result.getContent().get(1).email()).isEqualTo("user2@mail.com");
    }

    @Test
    @DisplayName("Should successfully return user by email")
    void getUserByEmail_UserExists_ReturnsUserResponseDTO() {

        String email = "find.me@example.com";
        String firstName = "Олексій";

        userService.registerUser(new UserCreateDTO(
                firstName, "Тестовий", "Петрович",
                email, "+380509998877"
        ));

        UserResponseDTO result = userService.getUserByEmail(email);

        assertThat(result).isNotNull();
        assertThat(result.email()).isEqualTo(email);
        assertThat(result.fullName()).contains(firstName);
        assertThat(result.id()).isNotNull();
    }

    @Test
    @DisplayName("Should throw EntityNotFoundException when user with such email does not exist")
    void getUserByEmail_UserDoesNotExist_ThrowsEntityNotFoundException() {

        String nonExistentEmail = "notfound@example.com";

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> userService.getUserByEmail(nonExistentEmail)
        );

        assertThat(exception.getMessage()).contains(nonExistentEmail);
    }

    private void saveUser(String name, String email, String phone) {
        userService.registerUser(new UserCreateDTO(
                name, "Іванов", "Іванович", email, phone
        ));
    }
}
