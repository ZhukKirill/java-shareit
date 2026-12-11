package ru.practicum.shareit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import ru.practicum.shareit.client.BaseClient;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

public class BaseClientTest {
    private static final String URL = "http://localhost:9090/test";

    private MockRestServiceServer server;
    private TestClient client;

    @BeforeEach
    void setUp() {
        RestTemplate rest = new RestTemplateBuilder()
                .rootUri("http://localhost:9090")
                .build();
        server = MockRestServiceServer.bindTo(rest).build();
        client = new TestClient(rest);
    }

    @Test
    void shouldReturnStatusAndBodyWhenServerReturnsError() {
        String errorBody = "{\"error\":\"Вещь не найдена\"}";
        server.expect(requestTo(URL))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(errorBody));

        ResponseEntity<Object> response = client.callGet("/test");

        server.verify();
        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat((byte[]) response.getBody())
                .isEqualTo(errorBody.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void shouldSendPatchRequestWithoutBody() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(header("X-Sharer-User-Id", "1"))
                .andRespond(withSuccess());

        ResponseEntity<Object> response = client.callPatch("/test", 1L);

        server.verify();
        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    private static class TestClient extends BaseClient {
        TestClient(RestTemplate rest) {
            super(rest);
        }

        ResponseEntity<Object> callGet(String path) {
            return get(path);
        }

        ResponseEntity<Object> callPatch(String path, long userId) {
            return patch(path, userId);
        }
    }
}
