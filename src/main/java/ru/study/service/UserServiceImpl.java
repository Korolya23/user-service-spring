package ru.study.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.study.dao.UserJdbcDao;
import ru.study.dto.UserCreateRequest;
import ru.study.dto.UserCreateResponse;
import ru.study.dto.UserUpdateRequest;
import ru.study.entity.UserEntity;
import ru.study.exception.UserNotFoundException;
import ru.study.mapper.UserMapper;
import ru.study.prototype.UserOperationContext;
import ru.study.repository.UserRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final UserJdbcDao userJdbcDao;
    private final ObjectProvider<UserOperationContext> contextProvider;

    public UserServiceImpl(UserRepository userRepository,
                           UserMapper userMapper,
                           UserJdbcDao userJdbcDao,
                           ObjectProvider<UserOperationContext> contextProvider) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.userJdbcDao = userJdbcDao;
        this.contextProvider = contextProvider;
    }

    @Override
    @Transactional
    public UserCreateResponse createUser(UserCreateRequest request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("Имя не может быть пустым");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Пользователь с таким email уже существует");
        }

        // Prototype-бин: каждый вызов создаёт новый объект
        UserOperationContext context = contextProvider.getObject();

        UserEntity entity = userMapper.toEntity(request);
        UserEntity saved = userRepository.save(entity);
        return userMapper.toResponse(saved);
    }

    @Override
    public UserCreateResponse getUserById(Long id) {
        UserEntity entity = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        return userMapper.toResponse(entity);
    }

    @Override
    public List<UserCreateResponse> getAllUsers() {
        // Template Method — используем для подсчёта
        long total = userJdbcDao.countUsers();
        return userRepository.findAll()
                .stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public UserCreateResponse updateUser(Long id, UserUpdateRequest request) {
        UserEntity entity = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        userMapper.updateEntity(entity, request);
        UserEntity updated = userRepository.save(entity);
        return userMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new UserNotFoundException(id);
        }
        userRepository.deleteById(id);
    }
}