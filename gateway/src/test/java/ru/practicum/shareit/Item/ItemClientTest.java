package ru.practicum.shareit.Item;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.client.MockServerRestTemplateCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.item.ItemClient;
import ru.practicum.shareit.item.dto.CommentRequestDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.PatchItemRequest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

public class ItemClientTest {
    private static final String URL = "http://localhost:9090/items";

    private MockRestServiceServer server;
    private ItemClient itemClient;

    @BeforeEach
    void setUp() {
        MockServerRestTemplateCustomizer customizer = new MockServerRestTemplateCustomizer();
        itemClient = new ItemClient("http://localhost:9090", new RestTemplateBuilder(customizer));
        server = customizer.getServer();
    }

    @Test
    void shouldAddItem() {
        ItemDto itemDto = new ItemDto();
        itemDto.setName("Дрель");
        itemDto.setDescription("Ударная дрель");
        itemDto.setAvailable(true);

        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Sharer-User-Id", "1"))
                .andExpect(jsonPath("$.name").value("Дрель"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.addItem(itemDto, 1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldFindItemById() {
        server.expect(requestTo(URL + "/1"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(headerDoesNotExist("X-Sharer-User-Id"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.findById(1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldUpdateItem() {
        PatchItemRequest request = new PatchItemRequest();
        request.setAvailable(false);

        server.expect(requestTo(URL + "/1"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(header("X-Sharer-User-Id", "2"))
                .andExpect(jsonPath("$.available").value(false))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.updateItem(request, 1L, 2L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldFindItemsByUser() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Sharer-User-Id", "1"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.findItemsByUser(1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldSearchItems() {
        server.expect(requestTo(URL + "/search?text=drill"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(headerDoesNotExist("X-Sharer-User-Id"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.search("drill");

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldAddComment() {
        CommentRequestDto commentRequest = new CommentRequestDto();
        commentRequest.setText("Отличная дрель");

        server.expect(requestTo(URL + "/1/comment"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Sharer-User-Id", "2"))
                .andExpect(jsonPath("$.text").value("Отличная дрель"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = itemClient.addComments(commentRequest, 2L, 1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldDeleteItem() {
        server.expect(requestTo(URL + "/1"))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header("X-Sharer-User-Id", "2"))
                .andRespond(withSuccess());

        ResponseEntity<Object> response = itemClient.deleteItem(1L, 2L);

        server.verify();
        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    void shouldDeleteItemsByUser() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header("X-Sharer-User-Id", "2"))
                .andRespond(withSuccess());

        ResponseEntity<Object> response = itemClient.deleteItemsByUser(2L);

        server.verify();
        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }
}
