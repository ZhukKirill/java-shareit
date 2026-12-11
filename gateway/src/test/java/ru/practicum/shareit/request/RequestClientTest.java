package ru.practicum.shareit.request;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.client.MockServerRestTemplateCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

public class RequestClientTest {
    private static final String URL = "http://localhost:9090/requests";

    private MockRestServiceServer server;
    private RequestClient requestClient;

    @BeforeEach
    void setUp() {
        MockServerRestTemplateCustomizer customizer = new MockServerRestTemplateCustomizer();
        requestClient = new RequestClient("http://localhost:9090", new RestTemplateBuilder(customizer));
        server = customizer.getServer();
    }

    @Test
    void shouldAddRequest() {
        ItemRequestDto request = new ItemRequestDto();
        request.setDescription("Нужна дрель");

        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Sharer-User-Id", "1"))
                .andExpect(jsonPath("$.description").value("Нужна дрель"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = requestClient.addRequest(request, 1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldFindAllRequestsByUser() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Sharer-User-Id", "1"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = requestClient.findAllRequestsByUser(1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldFindAllRequests() {
        server.expect(requestTo(URL + "/all"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Sharer-User-Id", "1"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = requestClient.findAllRequests(1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldFindRequestById() {
        server.expect(requestTo(URL + "/1"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(headerDoesNotExist("X-Sharer-User-Id"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = requestClient.findRequestById(1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }
}
