package ru.practicum.shareit;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.user.UserClient;
import ru.practicum.shareit.user.UserController;
import ru.practicum.shareit.user.dto.PatchUserRequest;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;
import java.util.Map;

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
    private UserClient userClient;

    @Test
    void shouldAddUser() throws Exception {
        UserDto requestDto = new UserDto();
        requestDto.setEmail("ivan@mail.ru");
        requestDto.setName("Иван");

        Map<String, Object> responseBody = Map.of(
                "id", 1,
                "email", "ivan@mail.ru",
                "name", "Иван"
        );
        when(userClient.addUser(any()))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body(responseBody));

        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ivan@mail.ru"))
                .andExpect(jsonPath("$.name").value("Иван"));

        verify(userClient, times(1)).addUser(eq(requestDto));
    }

    @Test
    void shouldReturnConflictWhenAddUserWithExistingEmail() throws Exception {
        UserDto requestDto = new UserDto();
        requestDto.setEmail("ivan@mail.ru");
        requestDto.setName("Иван");

        when(userClient.addUser(any()))
                .thenReturn(ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("error", "Пользователь с email ivan@mail.ru уже существует")));

        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь с email ivan@mail.ru уже существует"));

        verify(userClient, times(1)).addUser(eq(requestDto));
    }

    @Test
    void shouldReturnBadRequestWhenAddUserWithInvalidJson() throws Exception {
        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest());

        verify(userClient, never()).addUser(any());
    }

    @Test
    void shouldReturnBadRequestWhenAddUserWithoutBody() throws Exception {
        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verify(userClient, never()).addUser(any());
    }

    @Test
    void shouldReturnBadRequestWhenAddUserWithBlankEmail() throws Exception {
        UserDto requestDto = new UserDto();
        requestDto.setEmail("");
        requestDto.setName("Иван");

        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("email не должен быть пустым"));

        verify(userClient, never()).addUser(any());
    }

    @Test
    void shouldReturnBadRequestWhenAddUserWithInvalidEmail() throws Exception {
        UserDto requestDto = new UserDto();
        requestDto.setEmail("ivan.mail.ru");
        requestDto.setName("Иван");

        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Некорректный email"));

        verify(userClient, never()).addUser(any());
    }

    @Test
    void shouldReturnBadRequestWhenAddUserWithTooLongEmail() throws Exception {
        UserDto requestDto = new UserDto();
        requestDto.setEmail("ivan@" + ("b".repeat(61) + ".").repeat(4) + "com");
        requestDto.setName("Иван");

        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("длина email не должна превышать 255 символов"));

        verify(userClient, never()).addUser(any());
    }

    @Test
    void shouldReturnBadRequestWhenAddUserWithBlankName() throws Exception {
        UserDto requestDto = new UserDto();
        requestDto.setEmail("ivan@mail.ru");
        requestDto.setName("");

        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("имя не должно быть пустым"));

        verify(userClient, never()).addUser(any());
    }

    @Test
    void shouldReturnBadRequestWhenAddUserWithTooLongName() throws Exception {
        UserDto requestDto = new UserDto();
        requestDto.setEmail("ivan@mail.ru");
        requestDto.setName("а".repeat(256));

        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("имя не может быть больше 255 символов"));

        verify(userClient, never()).addUser(any());
    }

    @Test
    void shouldFindAllUsers() throws Exception {
        Map<String, Object> firstUser = Map.of(
                "id", 1,
                "email", "ivan@mail.ru",
                "name", "Иван"
        );
        Map<String, Object> secondUser = Map.of(
                "id", 2,
                "email", "petr@mail.ru",
                "name", "Пётр"
        );
        when(userClient.findAll())
                .thenReturn(ResponseEntity.ok(List.of(firstUser, secondUser)));

        mvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].email").value("ivan@mail.ru"))
                .andExpect(jsonPath("$[0].name").value("Иван"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].email").value("petr@mail.ru"))
                .andExpect(jsonPath("$[1].name").value("Пётр"));

        verify(userClient, times(1)).findAll();
    }

    @Test
    void shouldReturnEmptyListWhenNoUsers() throws Exception {
        when(userClient.findAll())
                .thenReturn(ResponseEntity.ok(List.of()));

        mvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(userClient, times(1)).findAll();
    }

    @Test
    void shouldUpdateUser() throws Exception {
        PatchUserRequest patchUser = new PatchUserRequest();
        patchUser.setEmail("ivan.new@mail.ru");
        patchUser.setName("Иван Иванов");

        Map<String, Object> responseBody = Map.of(
                "id", 1,
                "email", "ivan.new@mail.ru",
                "name", "Иван Иванов"
        );
        when(userClient.updateUser(eq(1L), any()))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(patch("/users/{userId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ivan.new@mail.ru"))
                .andExpect(jsonPath("$.name").value("Иван Иванов"));

        verify(userClient, times(1)).updateUser(eq(1L), eq(patchUser));
    }

    @Test
    void shouldReturnNotFoundWhenUpdateUnknownUser() throws Exception {
        PatchUserRequest patchUser = new PatchUserRequest();
        patchUser.setEmail("ivan.new@mail.ru");
        patchUser.setName("Иван Иванов");

        when(userClient.updateUser(eq(99L), any()))
                .thenReturn(ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "пользователь с id 99 не найден")));

        mvc.perform(patch("/users/{userId}", 99L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchUser)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("пользователь с id 99 не найден"));

        verify(userClient, times(1)).updateUser(eq(99L), eq(patchUser));
    }

    @Test
    void shouldReturnBadRequestWhenUpdateUserWithInvalidUserId() throws Exception {
        PatchUserRequest patchUser = new PatchUserRequest();
        patchUser.setEmail("ivan.new@mail.ru");
        patchUser.setName("Иван Иванов");

        mvc.perform(patch("/users/{userId}", "abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchUser)))
                .andExpect(status().isBadRequest());

        verify(userClient, never()).updateUser(anyLong(), any());
    }

    @Test
    void shouldDeleteUser() throws Exception {
        when(userClient.deleteUser(1L))
                .thenReturn(ResponseEntity.ok().build());

        mvc.perform(delete("/users/{userId}", 1L))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(userClient, times(1)).deleteUser(1L);
    }
}
