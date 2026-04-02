package com.reg.service.controllers;

import com.reg.service.dtos.UserCreateDTO;
import com.reg.service.dtos.UserResponseDTO;
import com.reg.service.services.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    @Autowired
    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponseDTO> register(@RequestBody @Valid UserCreateDTO dto) {

        UserResponseDTO userResponseDTO = userService.registerUser(dto);

        URI location = ServletUriComponentsBuilder
                .fromCurrentServletMapping()
                .path("/users/{id}")
                .buildAndExpand(userResponseDTO.id())
                .toUri();

        return ResponseEntity
                .created(location)
                .body(userResponseDTO);
    }

    @GetMapping("/{email}")
    public ResponseEntity<UserResponseDTO> getUserByEmail(@PathVariable String email) {
        UserResponseDTO userResponseDTO = userService.getUserByEmail(email);
        return ResponseEntity.ok(userResponseDTO);
    }

    @GetMapping("/all")
    public ResponseEntity<Page<UserResponseDTO>> getUserByEmail(
            @PageableDefault(sort = "creationTime", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(userService.getAllUsers(pageable));
    }
}
