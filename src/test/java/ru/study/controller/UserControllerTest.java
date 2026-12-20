package ru.study.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.study.dto.UserCreateRequest;
import ru.study.dto.UserCreateResponse;
import ru.study.dto.UserUpdateRequest;
import ru.study.exception.UserNotFoundException;
import ru.study.service.UserService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void createUser_Returns201() throws Exception {
        UserCreateResponse response = new UserCreateResponse(
                1L, "Иван", "ivan@test.com", 25, LocalDateTime.now()
        );
        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(response);

        String json = """
                {
                  "name": "Иван",
                  "email": "ivan@test.com",
                  "age": 25
                }
                """;

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Иван"))
                .andExpect(jsonPath("$.email").value("ivan@test.com"));
    }

    @Test
    void createUser_ValidationError_Returns400() throws Exception {
        String json = """
                {
                  "name": "",
                  "email": "not-an-email",
                  "age": -5
                }
                """;

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").exists())
                .andExpect(jsonPath("$.email").exists())
                .andExpect(jsonPath("$.age").exists());

        verify(userService, never()).createUser(any());
    }

    @Test
    void getUserById_Returns200() throws Exception {
        UserCreateResponse response = new UserCreateResponse(
                1L, "Иван", "ivan@test.com", 25, LocalDateTime.now()
        );
        when(userService.getUserById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getUserById_NotFound_Returns404() throws Exception {
        when(userService.getUserById(99L)).thenThrow(new UserNotFoundException(99L));

        mockMvc.perform(get("/api/v1/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Пользователь с id=99 не найден"));
    }

    @Test
    void getAllUsers_ReturnsList() throws Exception {
        List<UserCreateResponse> users = List.of(
                new UserCreateResponse(1L, "Иван", "ivan@test.com", 25, LocalDateTime.now()),
                new UserCreateResponse(2L, "Мария", "maria@test.com", 30, LocalDateTime.now())
        );
        when(userService.getAllUsers()).thenReturn(users);

        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(2));
    }

    @Test
    void updateUser_Returns200() throws Exception {
        UserCreateResponse response = new UserCreateResponse(
                1L, "Иван Обновлённый", "ivan.new@test.com", 26, LocalDateTime.now()
        );
        when(userService.updateUser(eq(1L), any(UserUpdateRequest.class))).thenReturn(response);

        String json = """
                {
                  "name": "Иван Обновлённый",
                  "email": "ivan.new@test.com",
                  "age": 26
                }
                """;

        mockMvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Иван Обновлённый"));
    }

    @Test
    void deleteUser_Returns204() throws Exception {
        doNothing().when(userService).deleteUser(1L);

        mockMvc.perform(delete("/api/v1/users/1"))
                .andExpect(status().isNoContent());

        verify(userService, times(1)).deleteUser(1L);
    }
}