package ru.practicum.shareit;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.UserController;
import ru.practicum.shareit.user.dto.PatchUserRequest;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.service.UserService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class UserControllerTest {
    private final MockMvc mvc;
    private final ObjectMapper mapper;

    @MockBean
    private UserService userService;

    @Test
    void shouldAddUser() throws Exception {
        UserDto requestDto = new UserDto();
        requestDto.setEmail("ivan@mail.ru");
        requestDto.setName("Иван");

        UserDto responseDto = new UserDto();
        responseDto.setId(1L);
        responseDto.setEmail("ivan@mail.ru");
        responseDto.setName("Иван");

        when(userService.addUser(any())).thenReturn(responseDto);

        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ivan@mail.ru"))
                .andExpect(jsonPath("$.name").value("Иван"));

        verify(userService, times(1)).addUser(eq(requestDto));
    }

    @Test
    void shouldReturnConflictWhenAddUserWithExistingEmail() throws Exception {
        UserDto requestDto = new UserDto();
        requestDto.setEmail("ivan@mail.ru");
        requestDto.setName("Иван");

        when(userService.addUser(any()))
                .thenThrow(new ConflictException("Пользователь с email ivan@mail.ru уже существует"));

        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь с email ivan@mail.ru уже существует"));

        verify(userService, times(1)).addUser(eq(requestDto));
    }

    @Test
    void shouldReturnBadRequestWhenAddUserWithInvalidJson() throws Exception {
        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest());

        verify(userService, never()).addUser(any());
    }

    @Test
    void shouldReturnBadRequestWhenAddUserWithoutBody() throws Exception {
        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verify(userService, never()).addUser(any());
    }

    @Test
    void shouldFindAllUsers() throws Exception {
        UserDto firstUser = new UserDto();
        firstUser.setId(1L);
        firstUser.setEmail("ivan@mail.ru");
        firstUser.setName("Иван");

        UserDto secondUser = new UserDto();
        secondUser.setId(2L);
        secondUser.setEmail("petr@mail.ru");
        secondUser.setName("Пётр");

        when(userService.findAll()).thenReturn(List.of(firstUser, secondUser));

        mvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].email").value("ivan@mail.ru"))
                .andExpect(jsonPath("$[0].name").value("Иван"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].email").value("petr@mail.ru"))
                .andExpect(jsonPath("$[1].name").value("Пётр"));

        verify(userService, times(1)).findAll();
    }

    @Test
    void shouldReturnEmptyListWhenNoUsers() throws Exception {
        when(userService.findAll()).thenReturn(List.of());

        mvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(userService, times(1)).findAll();
    }

    @Test
    void shouldUpdateUser() throws Exception {
        PatchUserRequest patchUser = new PatchUserRequest("ivan.new@mail.ru", "Иван Иванов");

        UserDto responseDto = new UserDto();
        responseDto.setId(1L);
        responseDto.setEmail("ivan.new@mail.ru");
        responseDto.setName("Иван Иванов");

        when(userService.updateUser(eq(1L), any())).thenReturn(responseDto);

        mvc.perform(patch("/users/{userId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ivan.new@mail.ru"))
                .andExpect(jsonPath("$.name").value("Иван Иванов"));

        verify(userService, times(1)).updateUser(eq(1L), eq(patchUser));
    }

    @Test
    void shouldReturnNotFoundWhenUpdateUnknownUser() throws Exception {
        PatchUserRequest patchUser = new PatchUserRequest("ivan.new@mail.ru", "Иван Иванов");

        when(userService.updateUser(eq(99L), any()))
                .thenThrow(new NotFoundException("пользователь с id 99 не найден"));

        mvc.perform(patch("/users/{userId}", 99L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchUser)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("пользователь с id 99 не найден"));

        verify(userService, times(1)).updateUser(eq(99L), eq(patchUser));
    }

    @Test
    void shouldReturnBadRequestWhenUpdateUserWithInvalidUserId() throws Exception {
        PatchUserRequest patchUser = new PatchUserRequest("ivan.new@mail.ru", "Иван Иванов");

        mvc.perform(patch("/users/{userId}", "abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchUser)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).updateUser(anyLong(), any());
    }

    @Test
    void shouldDeleteUser() throws Exception {
        mvc.perform(delete("/users/{userId}", 1L))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(userService, times(1)).deleteUser(1L);
    }
}
