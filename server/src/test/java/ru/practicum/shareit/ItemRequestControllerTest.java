package ru.practicum.shareit;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.request.ItemRequestController;
import ru.practicum.shareit.request.dto.ItemInfoDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.service.ItemRequestService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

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
    private ItemRequestService requestService;

    @Test
    void shouldAddRequest() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");

        ItemRequestDto responseDto = new ItemRequestDto();
        responseDto.setId(1L);
        responseDto.setDescription("Нужна дрель");
        responseDto.setRequestorId(1L);
        responseDto.setCreated(now);

        when(requestService.addItemRequest(any(), eq(1L))).thenReturn(responseDto);

        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description").value("Нужна дрель"))
                .andExpect(jsonPath("$.requestorId").value(1))
                .andExpect(jsonPath("$.created").value(now.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
                .andExpect(jsonPath("$.items").doesNotExist());

        verify(requestService, times(1)).addItemRequest(eq(requestDto), eq(1L));
    }

    @Test
    void shouldReturnBadRequestWhenAddRequestWithoutUserIdHeader() throws Exception {
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");

        mvc.perform(post("/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest());

        verify(requestService, never()).addItemRequest(any(), anyLong());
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

        verify(requestService, never()).addItemRequest(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddRequestWithInvalidJson() throws Exception {
        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest());

        verify(requestService, never()).addItemRequest(any(), anyLong());
    }

    @Test
    void shouldReturnNotFoundWhenAddRequestWithUnknownUser() throws Exception {
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");
        when(requestService.addItemRequest(any(), eq(99L)))
                .thenThrow(new NotFoundException("пользователь с id 99 не найден"));

        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 99L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("пользователь с id 99 не найден"));

        verify(requestService, times(1)).addItemRequest(eq(requestDto), eq(99L));
    }

    @Test
    void shouldFindAllRequestsByUser() throws Exception {
        ItemRequestDto firstRequest = new ItemRequestDto();
        firstRequest.setId(1L);
        firstRequest.setDescription("Нужна дрель");
        firstRequest.setRequestorId(1L);
        firstRequest.setCreated(LocalDateTime.now());
        firstRequest.setItems(List.of(new ItemInfoDto(1L, "Дрель", 2L)));

        ItemRequestDto secondRequest = new ItemRequestDto();
        secondRequest.setId(2L);
        secondRequest.setDescription("Нужна пила");
        secondRequest.setRequestorId(1L);
        secondRequest.setCreated(LocalDateTime.now());
        secondRequest.setItems(List.of());

        when(requestService.findAllRequestsByUser(1L)).thenReturn(List.of(firstRequest, secondRequest));

        mvc.perform(get("/requests")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].items.length()").value(1))
                .andExpect(jsonPath("$[0].items[0].itemId").value(1))
                .andExpect(jsonPath("$[0].items[0].name").value("Дрель"))
                .andExpect(jsonPath("$[0].items[0].ownerId").value(2))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].items").isArray())
                .andExpect(jsonPath("$[1].items").isEmpty());

        verify(requestService, times(1)).findAllRequestsByUser(1L);
    }

    @Test
    void shouldFindAllRequests() throws Exception {
        ItemRequestDto firstRequest = new ItemRequestDto();
        firstRequest.setId(1L);
        firstRequest.setDescription("Нужна дрель");
        firstRequest.setRequestorId(2L);
        firstRequest.setCreated(LocalDateTime.now());

        ItemRequestDto secondRequest = new ItemRequestDto();
        secondRequest.setId(2L);
        secondRequest.setDescription("Нужна пила");
        secondRequest.setRequestorId(3L);
        secondRequest.setCreated(LocalDateTime.now());

        when(requestService.findAllRequests(1L)).thenReturn(List.of(firstRequest, secondRequest));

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


        verify(requestService, times(1)).findAllRequests(1L);
    }

    @Test
    void shouldReturnEmptyListWhenNoOtherUsersRequests() throws Exception {
        when(requestService.findAllRequests(1L)).thenReturn(List.of());

        mvc.perform(get("/requests/all")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(requestService, times(1)).findAllRequests(1L);
    }

    @Test
    void shouldFindRequestById() throws Exception {
        ItemRequestDto responseDto = new ItemRequestDto();
        responseDto.setId(1L);
        responseDto.setDescription("Нужна дрель");
        responseDto.setRequestorId(1L);
        responseDto.setCreated(LocalDateTime.now());
        responseDto.setItems(List.of(new ItemInfoDto(1L, "Дрель", 2L)));

        when(requestService.findRequestById(1L)).thenReturn(responseDto);

        mvc.perform(get("/requests/{requestId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description").value("Нужна дрель"))
                .andExpect(jsonPath("$.requestorId").value(1))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].itemId").value(1))
                .andExpect(jsonPath("$.items[0].name").value("Дрель"))
                .andExpect(jsonPath("$.items[0].ownerId").value(2));

        verify(requestService, times(1)).findRequestById(1L);
    }

    @Test
    void shouldFindRequestByIdWithoutItems() throws Exception {
        ItemRequestDto responseDto = new ItemRequestDto();
        responseDto.setId(1L);
        responseDto.setDescription("Нужна дрель");
        responseDto.setRequestorId(1L);
        responseDto.setCreated(LocalDateTime.now());
        responseDto.setItems(List.of());

        when(requestService.findRequestById(1L)).thenReturn(responseDto);

        mvc.perform(get("/requests/{requestId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items").isEmpty());

        verify(requestService, times(1)).findRequestById(1L);
    }
}
