package ru.study.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import ru.study.client.NotificationClient;
import ru.study.dao.UserJdbcDao;
import ru.study.dto.UserCreateRequest;
import ru.study.dto.UserCreateResponse;
import ru.study.entity.UserEntity;
import ru.study.event.UserEvent;
import ru.study.event.UserEventPublisher;
import ru.study.mapper.UserMapper;
import ru.study.prototype.UserOperationContext;
import ru.study.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserMapper userMapper;
    @Mock private UserJdbcDao userJdbcDao;
    @Mock private ObjectProvider<UserOperationContext> contextProvider;
    @Mock private UserEventPublisher eventPublisher;
    @Mock private NotificationClient notificationClient;

    @InjectMocks
    private UserServiceImpl userService;

    private UserEntity userEntity;
    private UserCreateResponse response;

    @BeforeEach
    void setUp() {
        userEntity = new UserEntity("Иван", "ivan@test.com", 25);
        userEntity.setId(1L);
        response = new UserCreateResponse(1L, "Иван", "ivan@test.com", 25, LocalDateTime.now());
    }

    @Test
    void createUser_Success_WithIntegrationFlag() {
        UserCreateRequest request = new UserCreateRequest();
        request.setName("Иван");
        request.setEmail("ivan@test.com");
        request.setAge(25);
        request.setIntegrationFlag(true);

        when(userRepository.existsByEmail("ivan@test.com")).thenReturn(false);
        when(contextProvider.getObject()).thenReturn(new UserOperationContext());
        when(userMapper.toEntity(request)).thenReturn(userEntity);
        when(userRepository.save(userEntity)).thenReturn(userEntity);
        when(userMapper.toResponse(userEntity)).thenReturn(response);

        UserCreateResponse result = userService.createUser(request);

        assertNotNull(result);
        assertEquals("Иван", result.getName());
        verify(eventPublisher, times(1)).publish(any(UserEvent.class));
    }

    @Test
    void createUser_Success_WithoutIntegrationFlag_NoKafkaEvent() {
        UserCreateRequest request = new UserCreateRequest();
        request.setName("Иван");
        request.setEmail("ivan@test.com");
        request.setAge(25);

        when(userRepository.existsByEmail("ivan@test.com")).thenReturn(false);
        when(contextProvider.getObject()).thenReturn(new UserOperationContext());
        when(userMapper.toEntity(request)).thenReturn(userEntity);
        when(userRepository.save(userEntity)).thenReturn(userEntity);
        when(userMapper.toResponse(userEntity)).thenReturn(response);

        userService.createUser(request);

        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void createUser_Throws_WhenNameIsEmpty() {
        UserCreateRequest request = new UserCreateRequest();
        request.setName("");
        request.setEmail("ivan@test.com");
        request.setAge(25);

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class, () -> userService.createUser(request));
        assertEquals("Имя не может быть пустым", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteUser_PublishesKafkaEvent() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(userEntity));

        userService.deleteUser(1L);

        verify(userRepository, times(1)).deleteById(1L);
        verify(eventPublisher, times(1)).publish(any(UserEvent.class));
    }

    @Test
    void getUserById_ReturnsUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(userEntity));
        when(userMapper.toResponse(userEntity)).thenReturn(response);

        UserCreateResponse result = userService.getUserById(1L);
        assertEquals("ivan@test.com", result.getEmail());
    }
}