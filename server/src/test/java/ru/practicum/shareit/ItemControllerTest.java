package ru.practicum.shareit;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemController;
import ru.practicum.shareit.item.dto.CommentRequestDto;
import ru.practicum.shareit.item.dto.CommentResponseDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.PatchItemRequest;
import ru.practicum.shareit.item.service.ItemService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class ItemControllerTest {
    private final MockMvc mvc;
    private final ObjectMapper mapper;

    @MockBean
    private ItemService itemService;

    @Test
    void shouldAddItem() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName("Дрель");
        requestDto.setDescription("Аккумуляторная дрель");
        requestDto.setAvailable(true);
        requestDto.setRequestId(3L);

        ItemDto responseDto = new ItemDto();
        responseDto.setId(1L);
        responseDto.setName("Дрель");
        responseDto.setDescription("Аккумуляторная дрель");
        responseDto.setAvailable(true);
        responseDto.setRequestId(3L);
        when(itemService.addItem(any(), eq(1L))).thenReturn(responseDto);

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Дрель"))
                .andExpect(jsonPath("$.description").value("Аккумуляторная дрель"))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.requestId").value(3));

        verify(itemService, times(1)).addItem(eq(requestDto), eq(1L));
    }

    @Test
    void shouldReturnBadRequestWhenAddItemWithoutUserIdHeader() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName("Дрель");
        requestDto.setDescription("Аккумуляторная дрель");
        requestDto.setAvailable(true);

        mvc.perform(post("/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest());

        verify(itemService, never()).addItem(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddItemWithInvalidUserIdHeader() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName("Дрель");
        requestDto.setDescription("Аккумуляторная дрель");
        requestDto.setAvailable(true);

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", "abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest());

        verify(itemService, never()).addItem(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddItemWithInvalidJson() throws Exception {
        String invalidJson = "{\"name\": \"Дрель\", \"description\": \"Дрель\", \"available\": \"abc\"}";

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest());

        verify(itemService, never()).addItem(any(), anyLong());
    }

    @Test
    void shouldReturnNotFoundWhenAddItemWithUnknownUser() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName("Дрель");
        requestDto.setDescription("Аккумуляторная дрель");
        requestDto.setAvailable(true);
        when(itemService.addItem(any(), eq(99L)))
                .thenThrow(new NotFoundException("пользователь с id 99 не найден"));

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 99L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isNotFound());

        verify(itemService, times(1)).addItem(eq(requestDto), eq(99L));
    }

    @Test
    void shouldFindItemById() throws Exception {
        CommentResponseDto comment = new CommentResponseDto(1L, "Отличная дрель", "Иван", LocalDateTime.now());

        ItemDetailsDto responseDto = new ItemDetailsDto();
        responseDto.setId(1L);
        responseDto.setName("Дрель");
        responseDto.setDescription("Аккумуляторная дрель");
        responseDto.setAvailable(true);
        responseDto.setComments(List.of(comment));
        when(itemService.findById(1L)).thenReturn(responseDto);

        mvc.perform(get("/items/{itemId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Дрель"))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.comments.length()").value(1))
                .andExpect(jsonPath("$.comments[0].text").value("Отличная дрель"))
                .andExpect(jsonPath("$.comments[0].authorName").value("Иван"));

        verify(itemService, times(1)).findById(1L);
    }

    @Test
    void shouldReturnBadRequestWhenFindItemByIdWithInvalidItemId() throws Exception {
        mvc.perform(get("/items/{itemId}", "abc"))
                .andExpect(status().isBadRequest());

        verify(itemService, never()).findById(anyLong());
    }

    @Test
    void shouldUpdateItem() throws Exception {
        PatchItemRequest patchItem = new PatchItemRequest();
        patchItem.setName("Новая дрель");

        ItemDto responseDto = new ItemDto();
        responseDto.setId(1L);
        responseDto.setName("Новая дрель");
        responseDto.setDescription("Аккумуляторная дрель");
        responseDto.setAvailable(true);
        when(itemService.updateItem(any(), eq(1L), eq(2L))).thenReturn(responseDto);

        mvc.perform(patch("/items/{itemId}", 1L)
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchItem)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Новая дрель"))
                .andExpect(jsonPath("$.available").value(true));

        verify(itemService, times(1)).updateItem(eq(patchItem), eq(1L), eq(2L));
    }

    @Test
    void shouldReturnForbiddenWhenUpdateItemByNotOwner() throws Exception {
        PatchItemRequest patchItem = new PatchItemRequest();
        patchItem.setName("Новая дрель");
        when(itemService.updateItem(any(), eq(1L), eq(3L)))
                .thenThrow(new ForbiddenException("Нет прав на изменение вещи"));

        mvc.perform(patch("/items/{itemId}", 1L)
                        .header("X-Sharer-User-Id", 3L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchItem)))
                .andExpect(status().isForbidden());

        verify(itemService, times(1)).updateItem(eq(patchItem), eq(1L), eq(3L));
    }

    @Test
    void shouldFindItemsByUser() throws Exception {
        ItemDetailsDto firstItem = new ItemDetailsDto();
        firstItem.setId(1L);
        firstItem.setName("Дрель");
        firstItem.setAvailable(true);

        ItemDetailsDto secondItem = new ItemDetailsDto();
        secondItem.setId(2L);
        secondItem.setName("Отвёртка");
        secondItem.setAvailable(false);
        when(itemService.findAllByUser(1L)).thenReturn(List.of(firstItem, secondItem));

        mvc.perform(get("/items")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].id").value(2));

        verify(itemService, times(1)).findAllByUser(1L);
    }

    @Test
    void shouldSearchItems() throws Exception {
        ItemDto item = new ItemDto();
        item.setId(1L);
        item.setName("Дрель");
        item.setDescription("Аккумуляторная дрель");
        item.setAvailable(true);
        when(itemService.search("дрель")).thenReturn(List.of(item));

        mvc.perform(get("/items/search")
                        .param("text", "дрель"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Дрель"));

        verify(itemService, times(1)).search("дрель");
    }

    @Test
    void shouldReturnBadRequestWhenSearchWithoutText() throws Exception {
        mvc.perform(get("/items/search"))
                .andExpect(status().isBadRequest());

        verify(itemService, never()).search(anyString());
    }

    @Test
    void shouldDeleteItem() throws Exception {
        mvc.perform(delete("/items/{itemId}", 1L)
                        .header("X-Sharer-User-Id", 2L))
                .andExpect(status().isOk());

        verify(itemService, times(1)).deleteItem(eq(2L), eq(1L));
    }

    @Test
    void shouldDeleteItemsByUser() throws Exception {
        mvc.perform(delete("/items")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk());

        verify(itemService, times(1)).deleteItemsByUser(1L);
    }

    @Test
    void shouldAddComment() throws Exception {
        CommentRequestDto requestDto = new CommentRequestDto();
        requestDto.setText("Отличная дрель");

        CommentResponseDto responseDto = new CommentResponseDto(1L, "Отличная дрель", "Иван",
                LocalDateTime.now());
        when(itemService.addComment(any(), eq(2L), eq(1L))).thenReturn(responseDto);

        mvc.perform(post("/items/{itemId}/comment", 1L)
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.text").value("Отличная дрель"))
                .andExpect(jsonPath("$.authorName").value("Иван"));

        verify(itemService, times(1)).addComment(eq(requestDto), eq(2L), eq(1L));
    }
}