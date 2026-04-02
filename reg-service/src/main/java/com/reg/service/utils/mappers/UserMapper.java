package com.reg.service.utils.mappers;

import com.reg.service.dtos.UserCreateDTO;
import com.reg.service.dtos.UserRegisteredEvent;
import com.reg.service.dtos.UserResponseDTO;
import com.reg.service.models.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring",
        imports = {java.util.UUID.class},
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface UserMapper {

    User toEntity(UserCreateDTO userCreateDTO);

    @Mapping(target = "fullName", source = "fullName" )
    UserResponseDTO toResponseDTO(User user);

    @Mapping(target = "fullName", source = "fullName")
    @Mapping(target = "eventId", expression = "java(UUID.randomUUID().toString())")
    UserRegisteredEvent toEvent(User user);
}
