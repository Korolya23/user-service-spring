package ru.study.mapper;

import org.springframework.stereotype.Component;
import ru.study.dto.UserCreateRequest;
import ru.study.dto.UserCreateResponse;
import ru.study.dto.UserUpdateRequest;
import ru.study.entity.UserEntity;

@Component
public class UserMapper {

    public UserEntity toEntity(UserCreateRequest request) {
        return new UserEntity(request.getName(), request.getEmail(), request.getAge());
    }

    public void updateEntity(UserEntity entity, UserUpdateRequest request) {
        entity.setName(request.getName());
        entity.setEmail(request.getEmail());
        entity.setAge(request.getAge());
    }

    public UserCreateResponse toResponse(UserEntity entity) {
        return new UserCreateResponse(
                entity.getId(),
                entity.getName(),
                entity.getEmail(),
                entity.getAge(),
                entity.getCreatedAt()
        );
    }
}