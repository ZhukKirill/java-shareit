package ru.practicum.shareit.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.client.MockServerRestTemplateCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.user.dto.PatchUserRequest;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

public class UserClientTest {
    private static final String URL = "http://localhost:9090/users";

    private MockRestServiceServer server;
    private UserClient userClient;

    @BeforeEach
    void setUp() {
        MockServerRestTemplateCustomizer customizer = new MockServerRestTemplateCustomizer();
        userClient = new UserClient("http://localhost:9090", new RestTemplateBuilder(customizer));
        server = customizer.getServer();
    }

    @Test
    void shouldAddUser() {
        UserDto userDto = new UserDto();
        userDto.setEmail("ivan@mail.ru");
        userDto.setName("Иван");

        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(headerDoesNotExist("X-Sharer-User-Id"))
                .andExpect(jsonPath("$.email").value("ivan@mail.ru"))
                .andExpect(jsonPath("$.name").value("Иван"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":1,\"email\":\"ivan@mail.ru\",\"name\":\"Иван\"}"));

        ResponseEntity<Object> response = userClient.addUser(userDto);

        server.verify();
        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1, "email", "ivan@mail.ru", "name", "Иван"));
    }

    @Test
    void shouldFindAllUsers() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[{\"id\":1}]", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = userClient.findAll();

        server.verify();
        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .isEqualTo(List.of(Map.of("id", 1)));
    }

    @Test
    void shouldFindUserById() {
        server.expect(requestTo(URL + "/1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = userClient.findById(1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldUpdateUser() {
        PatchUserRequest request = new PatchUserRequest();
        request.setName("Пётр");

        server.expect(requestTo(URL + "/1"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(jsonPath("$.name").value("Пётр"))
                .andRespond(withSuccess("{\"id\":1,\"name\":\"Пётр\"}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = userClient.updateUser(1L, request);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1, "name", "Пётр"));
    }

    @Test
    void shouldDeleteUser() {
        server.expect(requestTo(URL + "/1"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withSuccess());

        ResponseEntity<Object> response = userClient.deleteUser(1L);

        server.verify();
        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }
}
