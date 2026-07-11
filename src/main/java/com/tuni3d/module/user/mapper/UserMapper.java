package com.tuni3d.module.user.mapper;

import com.tuni3d.module.user.dto.UserResponse;
import com.tuni3d.module.user.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {
    UserResponse toResponse(User user);
}
