package ru.study.service;

import ru.study.dto.UserCreateRequest;
import ru.study.dto.UserCreateResponse;
import ru.study.dto.UserUpdateRequest;

import java.util.List;

public interface UserService {

    UserCreateResponse createUser(UserCreateRequest request);

    UserCreateResponse getUserById(Long id);

    List<UserCreateResponse> getAllUsers();

    UserCreateResponse updateUser(Long id, UserUpdateRequest request);

    void deleteUser(Long id);
}