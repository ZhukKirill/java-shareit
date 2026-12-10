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
import ru.practicum.shareit.request.ItemRequestController;
import ru.practicum.shareit.request.RequestClient;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemRequestController.class)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class ItemRequestControllerTest {
    private final MockMvc mvc;
    private final ObjectMapper mapper;

    @MockBean
    private RequestClient requestClient;

    @Test
    void shouldAddRequest() throws Exception {
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");

        Map<String, Object> responseBody = Map.of(
                "id", 1,
                "description", "Нужна дрель",
                "requestorId", 1,
                "created", "2026-12-01T12:00:00"
        );
        when(requestClient.addRequest(any(), eq(1L)))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description").value("Нужна дрель"))
                .andExpect(jsonPath("$.requestorId").value(1))
                .andExpect(jsonPath("$.created").value("2026-12-01T12:00:00"))
                .andExpect(jsonPath("$.items").doesNotExist());

        verify(requestClient, times(1)).addRequest(eq(requestDto), eq(1L));
    }

    @Test
    void shouldReturnBadRequestWhenAddRequestWithoutUserIdHeader() throws Exception {
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");

        mvc.perform(post("/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest());

        verify(requestClient, never()).addRequest(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddRequestWithInvalidUserIdHeader() throws Exception {
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");

        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", "abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest());

        verify(requestClient, never()).addRequest(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddRequestWithInvalidJson() throws Exception {
        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest());

        verify(requestClient, never()).addRequest(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddRequestWithBlankDescription() throws Exception {
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription(" ");

        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("описание не должно быть пустым"));

        verify(requestClient, never()).addRequest(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddRequestWithoutDescription() throws Exception {
        ItemRequestDto requestDto = new ItemRequestDto();

        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("описание не должно быть пустым"));

        verify(requestClient, never()).addRequest(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddRequestWithTooLongDescription() throws Exception {
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("а".repeat(1001));

        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("описание не может быть больше 1000 символов"));

        verify(requestClient, never()).addRequest(any(), anyLong());
    }

    @Test
    void shouldReturnNotFoundWhenAddRequestWithUnknownUser() throws Exception {
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");
        when(requestClient.addRequest(any(), eq(99L)))
                .thenReturn(ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "пользователь с id 99 не найден")));

        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 99L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("пользователь с id 99 не найден"));

        verify(requestClient, times(1)).addRequest(eq(requestDto), eq(99L));
    }

    @Test
    void shouldFindAllRequestsByUser() throws Exception {
        Map<String, Object> item = Map.of(
                "itemId", 1,
                "name", "Дрель",
                "ownerId", 2
        );
        Map<String, Object> firstRequest = Map.of(
                "id", 1,
                "description", "Нужна дрель",
                "requestorId", 1,
                "created", "2026-12-01T12:00:00",
                "items", List.of(item)
        );
        Map<String, Object> secondRequest = Map.of(
                "id", 2,
                "description", "Нужна пила",
                "requestorId", 1,
                "created", "2026-12-02T12:00:00",
                "items", List.of()
        );
        when(requestClient.findAllRequestsByUser(1L))
                .thenReturn(ResponseEntity.ok(List.of(firstRequest, secondRequest)));

        mvc.perform(get("/requests")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].description").value("Нужна дрель"))
                .andExpect(jsonPath("$[0].items.length()").value(1))
                .andExpect(jsonPath("$[0].items[0].itemId").value(1))
                .andExpect(jsonPath("$[0].items[0].name").value("Дрель"))
                .andExpect(jsonPath("$[0].items[0].ownerId").value(2))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].description").value("Нужна пила"))
                .andExpect(jsonPath("$[1].items").isArray())
                .andExpect(jsonPath("$[1].items").isEmpty());

        verify(requestClient, times(1)).findAllRequestsByUser(1L);
    }

    @Test
    void shouldFindAllRequests() throws Exception {
        Map<String, Object> firstRequest = Map.of(
                "id", 1,
                "description", "Нужна дрель",
                "requestorId", 2,
                "created", "2026-12-01T12:00:00"
        );
        Map<String, Object> secondRequest = Map.of(
                "id", 2,
                "description", "Нужна пила",
                "requestorId", 3,
                "created", "2026-12-02T12:00:00"
        );
        when(requestClient.findAllRequests(1L))
                .thenReturn(ResponseEntity.ok(List.of(firstRequest, secondRequest)));

        mvc.perform(get("/requests/all")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].requestorId").value(2))
                .andExpect(jsonPath("$[0].items").doesNotExist())
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].requestorId").value(3))
                .andExpect(jsonPath("$[1].items").doesNotExist());

        verify(requestClient, times(1)).findAllRequests(1L);
    }

    @Test
    void shouldReturnEmptyListWhenNoOtherUsersRequests() throws Exception {
        when(requestClient.findAllRequests(1L))
                .thenReturn(ResponseEntity.ok(List.of()));

        mvc.perform(get("/requests/all")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(requestClient, times(1)).findAllRequests(1L);
    }

    @Test
    void shouldFindRequestById() throws Exception {
        Map<String, Object> item = Map.of(
                "itemId", 1,
                "name", "Дрель",
                "ownerId", 2
        );
        Map<String, Object> responseBody = Map.of(
                "id", 1,
                "description", "Нужна дрель",
                "requestorId", 1,
                "created", "2026-12-01T12:00:00",
                "items", List.of(item)
        );
        when(requestClient.findRequestById(1L))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(get("/requests/{requestId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description").value("Нужна дрель"))
                .andExpect(jsonPath("$.requestorId").value(1))
                .andExpect(jsonPath("$.created").value("2026-12-01T12:00:00"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].itemId").value(1))
                .andExpect(jsonPath("$.items[0].name").value("Дрель"))
                .andExpect(jsonPath("$.items[0].ownerId").value(2));

        verify(requestClient, times(1)).findRequestById(1L);
    }

    @Test
    void shouldFindRequestByIdWithoutItems() throws Exception {
        Map<String, Object> responseBody = Map.of(
                "id", 1,
                "description", "Нужна дрель",
                "requestorId", 1,
                "created", "2026-12-01T12:00:00",
                "items", List.of()
        );
        when(requestClient.findRequestById(1L))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(get("/requests/{requestId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items").isEmpty());

        verify(requestClient, times(1)).findRequestById(1L);
    }
}
