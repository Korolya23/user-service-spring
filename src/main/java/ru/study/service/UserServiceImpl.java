package ru.study.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.study.client.NotificationClient;
import ru.study.dao.UserJdbcDao;
import ru.study.dto.UserCreateRequest;
import ru.study.dto.UserCreateResponse;
import ru.study.dto.UserUpdateRequest;
import ru.study.entity.UserEntity;
import ru.study.event.UserEvent;
import ru.study.event.UserEventPublisher;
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
    private final UserEventPublisher eventPublisher;
    private final NotificationClient notificationClient;

    public UserServiceImpl(UserRepository userRepository,
                           UserMapper userMapper,
                           UserJdbcDao userJdbcDao,
                           ObjectProvider<UserOperationContext> contextProvider,
                           UserEventPublisher eventPublisher,
                           NotificationClient notificationClient) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.userJdbcDao = userJdbcDao;
        this.contextProvider = contextProvider;
        this.eventPublisher = eventPublisher;
        this.notificationClient = notificationClient;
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

        // Prototype-бин (демонстрация scope)
        contextProvider.getObject();

        UserEntity saved = userRepository.save(userMapper.toEntity(request));

        if (Boolean.TRUE.equals(request.getIntegrationFlag())) {
            // Основной путь — Kafka → Listener в notification-service
            eventPublisher.publish(new UserEvent(UserEvent.EventType.CREATE, saved.getEmail()));
        }

        return userMapper.toResponse(saved);
    }

    @Override
    public UserCreateResponse getUserById(Long id) {
        return userMapper.toResponse(userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id)));
    }

    @Override
    public List<UserCreateResponse> getAllUsers() {
        userJdbcDao.countUsers(); // Template Method (JdbcTemplate)
        return userRepository.findAll().stream().map(userMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public UserCreateResponse updateUser(Long id, UserUpdateRequest request) {
        UserEntity entity = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        userMapper.updateEntity(entity, request);
        return userMapper.toResponse(userRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        UserEntity entity = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        String email = entity.getEmail();
        userRepository.deleteById(id);

        // По ТЗ: при удалении тоже отправляем событие в Kafka
        eventPublisher.publish(new UserEvent(UserEvent.EventType.DELETE, email));
    }

    /**
     * Опциональный ручной вызов через HTTP Client (стрелка "Client" на схеме).
     * Не вызывается из createUser/deleteUser, чтобы не дублировать письма из Kafka.
     */
    public void notifyViaHttp(Long id, String eventType) {
        UserEntity entity = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        notificationClient.sendUserEvent(eventType, entity.getEmail());
    }
}