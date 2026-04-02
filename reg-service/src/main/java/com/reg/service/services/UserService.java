package com.reg.service.services;

import com.reg.service.dtos.UserCreateDTO;
import com.reg.service.dtos.UserResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UserService {
    UserResponseDTO registerUser(UserCreateDTO userCreateDTO);
    Page<UserResponseDTO> getAllUsers(Pageable pageable);
    UserResponseDTO getUserByEmail(String email);
}
