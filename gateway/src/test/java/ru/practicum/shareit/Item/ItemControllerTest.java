package ru.practicum.shareit.Item;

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
import ru.practicum.shareit.item.ItemClient;
import ru.practicum.shareit.item.ItemController;
import ru.practicum.shareit.item.dto.CommentRequestDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.PatchItemRequest;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class ItemControllerTest {
    private final MockMvc mvc;
    private final ObjectMapper mapper;

    @MockBean
    private ItemClient itemClient;

    @Test
    void shouldAddItem() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName("Дрель");
        requestDto.setDescription("Аккумуляторная дрель");
        requestDto.setAvailable(true);
        requestDto.setRequestId(3L);

        Map<String, Object> responseBody = Map.of(
                "id", 1,
                "name", "Дрель",
                "description", "Аккумуляторная дрель",
                "available", true,
                "requestId", 3
        );
        when(itemClient.addItem(any(), eq(1L)))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body(responseBody));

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

        verify(itemClient, times(1)).addItem(eq(requestDto), eq(1L));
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

        verify(itemClient, never()).addItem(any(), anyLong());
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

        verify(itemClient, never()).addItem(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddItemWithInvalidJson() throws Exception {
        String invalidJson = "{\"name\": \"Дрель\", \"description\": \"Дрель\", \"available\": \"abc\"}";

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest());

        verify(itemClient, never()).addItem(any(), anyLong());
    }

    @Test
    void shouldReturnNotFoundWhenAddItemWithUnknownUser() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName("Дрель");
        requestDto.setDescription("Аккумуляторная дрель");
        requestDto.setAvailable(true);
        when(itemClient.addItem(any(), eq(99L)))
                .thenReturn(ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "пользователь с id 99 не найден")));

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 99L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("пользователь с id 99 не найден"));

        verify(itemClient, times(1)).addItem(eq(requestDto), eq(99L));
    }

    @Test
    void shouldReturnBadRequestWhenAddItemWithBlankName() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName(" ");
        requestDto.setDescription("Аккумуляторная дрель");
        requestDto.setAvailable(true);

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("название предмета не должно быть пустым"));

        verify(itemClient, never()).addItem(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddItemWithTooLongName() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName("а".repeat(256));
        requestDto.setDescription("Аккумуляторная дрель");
        requestDto.setAvailable(true);

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("название не может быть больше 255 символов"));

        verify(itemClient, never()).addItem(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddItemWithBlankDescription() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName("Дрель");
        requestDto.setDescription(" ");
        requestDto.setAvailable(true);

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("описание не должно быть пустым"));

        verify(itemClient, never()).addItem(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddItemWithTooLongDescription() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName("Дрель");
        requestDto.setDescription("а".repeat(1001));
        requestDto.setAvailable(true);

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("описание не может быть больше 1000 символов"));

        verify(itemClient, never()).addItem(any(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddItemWithoutAvailable() throws Exception {
        ItemDto requestDto = new ItemDto();
        requestDto.setName("Дрель");
        requestDto.setDescription("Аккумуляторная дрель");

        mvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verify(itemClient, never()).addItem(any(), anyLong());
    }

    @Test
    void shouldFindItemById() throws Exception {
        Map<String, Object> comment = Map.of(
                "id", 1,
                "text", "Отличная дрель",
                "authorName", "Иван",
                "created", "2026-12-01T12:00:00"
        );
        Map<String, Object> responseBody = Map.of(
                "id", 1,
                "name", "Дрель",
                "description", "Аккумуляторная дрель",
                "available", true,
                "comments", List.of(comment)
        );
        when(itemClient.findById(1L))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(get("/items/{itemId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Дрель"))
                .andExpect(jsonPath("$.description").value("Аккумуляторная дрель"))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.comments.length()").value(1))
                .andExpect(jsonPath("$.comments[0].id").value(1))
                .andExpect(jsonPath("$.comments[0].text").value("Отличная дрель"))
                .andExpect(jsonPath("$.comments[0].authorName").value("Иван"))
                .andExpect(jsonPath("$.comments[0].created").value("2026-12-01T12:00:00"));

        verify(itemClient, times(1)).findById(1L);
    }

    @Test
    void shouldReturnBadRequestWhenFindItemByIdWithInvalidItemId() throws Exception {
        mvc.perform(get("/items/{itemId}", "abc"))
                .andExpect(status().isBadRequest());

        verify(itemClient, never()).findById(anyLong());
    }

    @Test
    void shouldUpdateItem() throws Exception {
        PatchItemRequest patchItem = new PatchItemRequest();
        patchItem.setName("Новая дрель");

        Map<String, Object> responseBody = Map.of(
                "id", 1,
                "name", "Новая дрель",
                "description", "Аккумуляторная дрель",
                "available", true
        );
        when(itemClient.updateItem(any(), eq(1L), eq(2L)))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(patch("/items/{itemId}", 1L)
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchItem)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Новая дрель"))
                .andExpect(jsonPath("$.description").value("Аккумуляторная дрель"))
                .andExpect(jsonPath("$.available").value(true));

        verify(itemClient, times(1)).updateItem(eq(patchItem), eq(1L), eq(2L));
    }

    @Test
    void shouldReturnForbiddenWhenUpdateItemByNotOwner() throws Exception {
        PatchItemRequest patchItem = new PatchItemRequest();
        patchItem.setName("Новая дрель");
        when(itemClient.updateItem(any(), eq(1L), eq(3L)))
                .thenReturn(ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Нет прав на изменение вещи")));

        mvc.perform(patch("/items/{itemId}", 1L)
                        .header("X-Sharer-User-Id", 3L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchItem)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Нет прав на изменение вещи"));

        verify(itemClient, times(1)).updateItem(eq(patchItem), eq(1L), eq(3L));
    }

    @Test
    void shouldReturnBadRequestWhenUpdateItemWithTooLongName() throws Exception {
        PatchItemRequest patchItem = new PatchItemRequest();
        patchItem.setName("а".repeat(101));

        mvc.perform(patch("/items/{itemId}", 1L)
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchItem)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("имя не может быть больше 100 символов"));

        verify(itemClient, never()).updateItem(any(), anyLong(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateItemWithTooLongDescription() throws Exception {
        PatchItemRequest patchItem = new PatchItemRequest();
        patchItem.setDescription("а".repeat(256));

        mvc.perform(patch("/items/{itemId}", 1L)
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(patchItem)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("описание не может быть больше 255 символов"));

        verify(itemClient, never()).updateItem(any(), anyLong(), anyLong());
    }

    @Test
    void shouldFindItemsByUser() throws Exception {
        Map<String, Object> firstItem = Map.of(
                "id", 1,
                "name", "Дрель",
                "available", true
        );
        Map<String, Object> secondItem = Map.of(
                "id", 2,
                "name", "Отвёртка",
                "available", false
        );
        when(itemClient.findItemsByUser(1L))
                .thenReturn(ResponseEntity.ok(List.of(firstItem, secondItem)));

        mvc.perform(get("/items")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Дрель"))
                .andExpect(jsonPath("$[0].available").value(true))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].name").value("Отвёртка"))
                .andExpect(jsonPath("$[1].available").value(false));

        verify(itemClient, times(1)).findItemsByUser(1L);
    }

    @Test
    void shouldSearchItems() throws Exception {
        Map<String, Object> item = Map.of(
                "id", 1,
                "name", "Дрель",
                "description", "Аккумуляторная дрель",
                "available", true
        );
        when(itemClient.search("дрель"))
                .thenReturn(ResponseEntity.ok(List.of(item)));

        mvc.perform(get("/items/search")
                        .param("text", "дрель"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Дрель"))
                .andExpect(jsonPath("$[0].description").value("Аккумуляторная дрель"))
                .andExpect(jsonPath("$[0].available").value(true));

        verify(itemClient, times(1)).search("дрель");
    }

    @Test
    void shouldReturnBadRequestWhenSearchWithoutText() throws Exception {
        mvc.perform(get("/items/search"))
                .andExpect(status().isBadRequest());

        verify(itemClient, never()).search(anyString());
    }

    @Test
    void shouldDeleteItem() throws Exception {
        when(itemClient.deleteItem(1L, 2L))
                .thenReturn(ResponseEntity.ok().build());

        mvc.perform(delete("/items/{itemId}", 1L)
                        .header("X-Sharer-User-Id", 2L))
                .andExpect(status().isOk());

        verify(itemClient, times(1)).deleteItem(eq(1L), eq(2L));
    }

    @Test
    void shouldDeleteItemsByUser() throws Exception {
        when(itemClient.deleteItemsByUser(1L))
                .thenReturn(ResponseEntity.ok().build());

        mvc.perform(delete("/items")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk());

        verify(itemClient, times(1)).deleteItemsByUser(1L);
    }

    @Test
    void shouldAddComment() throws Exception {
        CommentRequestDto requestDto = new CommentRequestDto();
        requestDto.setText("Отличная дрель");

        Map<String, Object> responseBody = Map.of(
                "id", 1,
                "text", "Отличная дрель",
                "authorName", "Иван",
                "created", "2026-12-01T12:00:00"
        );
        when(itemClient.addComments(any(), eq(2L), eq(1L)))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(post("/items/{itemId}/comment", 1L)
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.text").value("Отличная дрель"))
                .andExpect(jsonPath("$.authorName").value("Иван"))
                .andExpect(jsonPath("$.created").value("2026-12-01T12:00:00"));

        verify(itemClient, times(1)).addComments(eq(requestDto), eq(2L), eq(1L));
    }

    @Test
    void shouldReturnBadRequestWhenAddCommentWithBlankText() throws Exception {
        CommentRequestDto requestDto = new CommentRequestDto();
        requestDto.setText(" ");

        mvc.perform(post("/items/{itemId}/comment", 1L)
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("отзыв не должен быть пустым"));

        verify(itemClient, never()).addComments(any(), anyLong(), anyLong());
    }

    @Test
    void shouldReturnBadRequestWhenAddCommentWithTooLongText() throws Exception {
        CommentRequestDto requestDto = new CommentRequestDto();
        requestDto.setText("а".repeat(1001));

        mvc.perform(post("/items/{itemId}/comment", 1L)
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("текст отзыва не должен превышать 1000 символов"));

        verify(itemClient, never()).addComments(any(), anyLong(), anyLong());
    }
}
