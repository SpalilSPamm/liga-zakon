package com.reg.service.services.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reg.service.dtos.UserCreateDTO;
import com.reg.service.dtos.UserRegisteredEvent;
import com.reg.service.dtos.UserResponseDTO;
import com.reg.service.models.OutboxMessage;
import com.reg.service.models.User;
import com.reg.service.repositories.OutboxRepository;
import com.reg.service.repositories.UserRepository;
import com.reg.service.services.OutboxService;
import com.reg.service.services.UserService;
import com.reg.service.utils.enums.MessageStatus;
import com.reg.service.utils.exceptions.AlreadyExistsException;
import com.reg.service.utils.exceptions.EntityNotFoundException;
import com.reg.service.utils.mappers.UserMapper;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserServiceImpl implements UserService {

    UserMapper userMapper;
    UserRepository userRepository;
    OutboxService outboxService;

    @Override
    @Transactional
    public UserResponseDTO registerUser(UserCreateDTO userCreateDTO) {

        validateUserUniqueness(userCreateDTO);

        User user = userRepository.save(userMapper.toEntity(userCreateDTO));

        UserRegisteredEvent event = userMapper.toEvent(user);
        outboxService.saveEvent(user.getEmail(), event);

        log.info("Registering new user with email: {}", userCreateDTO.email());

        return userMapper.toResponseDTO(user);
    }

    private void validateUserUniqueness(UserCreateDTO dto) {
        if (userRepository.existsByEmail(dto.email())) {
            throw new AlreadyExistsException("User with email [%s] already exists".formatted(dto.email()));
        }
        if (userRepository.existsByPhoneNumber(dto.phoneNumber())) {
            throw new AlreadyExistsException("User with phone number [%s] already exists".formatted(dto.phoneNumber()));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponseDTO> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable)
                .map(userMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDTO getUserByEmail(String email) {
        return userRepository.findUserByEmail(email)
                .map(userMapper::toResponseDTO)
                .orElseThrow(
                        () -> new EntityNotFoundException("User with email [%s] not found".formatted(email))
                );
    }
}
