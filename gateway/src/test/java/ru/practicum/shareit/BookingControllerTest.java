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
import ru.practicum.shareit.booking.BookingClient;
import ru.practicum.shareit.booking.BookingController;
import ru.practicum.shareit.booking.dto.BookingState;
import ru.practicum.shareit.booking.dto.NewBookingRequestDto;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class BookingControllerTest {
    private final MockMvc mvc;
    private final ObjectMapper mapper;

    @MockBean
    private BookingClient bookingClient;

    @Test
    void shouldAddBooking() throws Exception {
        NewBookingRequestDto requestDto = new NewBookingRequestDto();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = now.plusDays(1);
        LocalDateTime end = now.plusDays(3);
        requestDto.setItemId(1L);
        requestDto.setStart(start);
        requestDto.setEnd(end);

        Map<String, Object> responseBody = Map.of(
                "id", 1,
                "status", "WAITING",
                "start", start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "end", end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        );
        when(bookingClient.addBooking(any(), eq(2L))).thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.start").value(start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
                .andExpect(jsonPath("$.end").value(end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)));

        verify(bookingClient, times(1)).addBooking(eq(requestDto), eq(2L));
    }

    @Test
    void shouldReturnBadRequestWhenAddBookingWithoutUserIdHeader() throws Exception {
        NewBookingRequestDto requestDto = new NewBookingRequestDto();
        LocalDateTime now = LocalDateTime.now();
        requestDto.setItemId(1L);
        requestDto.setStart(now.plusDays(1));
        requestDto.setEnd(now.plusDays(3));

        mvc.perform(post("/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest());

        verify(bookingClient, never()).addBooking(any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenAddBookingWithInvalidJson() throws Exception {
        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\": 1, \"start\": "))
                .andExpect(status().isBadRequest());

        verify(bookingClient, never()).addBooking(any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenAddBookingWithUnavailableItem() throws Exception {
        NewBookingRequestDto requestDto = new NewBookingRequestDto();
        LocalDateTime now = LocalDateTime.now();
        requestDto.setItemId(1L);
        requestDto.setStart(now.plusDays(1));
        requestDto.setEnd(now.plusDays(3));
        when(bookingClient.addBooking(any(), eq(2L)))
                .thenReturn(ResponseEntity.badRequest()
                        .body(Map.of("error", "Вещь не доступна для бронирования")));

        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Вещь не доступна для бронирования"));

        verify(bookingClient, times(1)).addBooking(eq(requestDto), eq(2L));
    }

    @Test
    void shouldReturnBadRequestWhenAddBookingWithoutStart() throws Exception {
        NewBookingRequestDto requestDto = new NewBookingRequestDto();
        requestDto.setItemId(1L);
        requestDto.setEnd(LocalDateTime.now().plusDays(3));

        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("начало срока бронирования должно быть указано"));

        verify(bookingClient, never()).addBooking(any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenAddBookingWithStartInPast() throws Exception {
        NewBookingRequestDto requestDto = new NewBookingRequestDto();
        LocalDateTime now = LocalDateTime.now();
        requestDto.setItemId(1L);
        requestDto.setStart(now.minusDays(1));
        requestDto.setEnd(now.plusDays(3));

        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("начало срока бронирования должно быть в будущем"));

        verify(bookingClient, never()).addBooking(any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenAddBookingWithEndBeforeStart() throws Exception {
        NewBookingRequestDto requestDto = new NewBookingRequestDto();
        LocalDateTime now = LocalDateTime.now();
        requestDto.setItemId(1L);
        requestDto.setStart(now.plusDays(3));
        requestDto.setEnd(now.plusDays(1));

        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Дата окончания должна быть позже даты начала"));

        verify(bookingClient, never()).addBooking(any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenAddBookingWithoutEnd() throws Exception {
        NewBookingRequestDto requestDto = new NewBookingRequestDto();
        requestDto.setItemId(1L);
        requestDto.setStart(LocalDateTime.now().plusDays(1));

        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("конец срока бронирования должен быть указан"));

        verify(bookingClient, never()).addBooking(any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenAddBookingWithoutItemId() throws Exception {
        NewBookingRequestDto requestDto = new NewBookingRequestDto();
        LocalDateTime now = LocalDateTime.now();
        requestDto.setStart(now.plusDays(1));
        requestDto.setEnd(now.plusDays(3));

        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verify(bookingClient, never()).addBooking(any(), any());
    }

    @Test
    void shouldUpdateBookingStatus() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = now.plusDays(1);
        LocalDateTime end = now.plusDays(3);
        Map<String, Object> responseBody = Map.of(
                "id", 5,
                "start", start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "end", end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "status", "APPROVED",
                "item", Map.of(
                        "id", 1,
                        "name", "Дрель",
                        "description", "Простая дрель",
                        "available", true
                ),
                "booker", Map.of(
                        "id", 2,
                        "email", "petr@mail.ru",
                        "name", "Пётр"
                )
        );
        when(bookingClient.updateBookingStatus(true, 5L, 1L))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(patch("/bookings/{bookingId}", 5L)
                        .header("X-Sharer-User-Id", 1L)
                        .param("approved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.start").value(start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
                .andExpect(jsonPath("$.end").value(end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
                .andExpect(jsonPath("$.item.id").value(1))
                .andExpect(jsonPath("$.item.name").value("Дрель"))
                .andExpect(jsonPath("$.item.description").value("Простая дрель"))
                .andExpect(jsonPath("$.item.available").value(true))
                .andExpect(jsonPath("$.booker.id").value(2))
                .andExpect(jsonPath("$.booker.email").value("petr@mail.ru"))
                .andExpect(jsonPath("$.booker.name").value("Пётр"));

        verify(bookingClient, times(1))
                .updateBookingStatus(true, 5L, 1L);
    }

    @Test
    void shouldReturnBadRequestWhenUpdateBookingStatusWithInvalidBookingId() throws Exception {
        mvc.perform(patch("/bookings/{bookingId}", "abc")
                        .header("X-Sharer-User-Id", 1L)
                        .param("approved", "true"))
                .andExpect(status().isBadRequest());

        verify(bookingClient, never()).updateBookingStatus(anyBoolean(), any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateBookingStatusWithInvalidApproved() throws Exception {
        mvc.perform(patch("/bookings/{bookingId}", 5L)
                        .header("X-Sharer-User-Id", 1L)
                        .param("approved", "abc"))
                .andExpect(status().isBadRequest());

        verify(bookingClient, never()).updateBookingStatus(anyBoolean(), any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateBookingStatusWithNoApproved() throws Exception {
        mvc.perform(patch("/bookings/{bookingId}", 5L)
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isBadRequest());

        verify(bookingClient, never()).updateBookingStatus(anyBoolean(), any(), any());
    }

    @Test
    void shouldFindById() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = now.plusDays(1);
        LocalDateTime end = now.plusDays(3);
        Map<String, Object> responseBody = Map.of(
                "id", 5,
                "start", start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "end", end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "status", "WAITING",
                "item", Map.of(
                        "id", 1,
                        "name", "Дрель",
                        "description", "Простая дрель",
                        "available", true
                ),
                "booker", Map.of(
                        "id", 2,
                        "email", "petr@mail.ru",
                        "name", "Пётр"
                )
        );
        when(bookingClient.findById(5L, 1L)).thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(get("/bookings/{bookingId}", 5L)
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.start").value(start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
                .andExpect(jsonPath("$.end").value(end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
                .andExpect(jsonPath("$.item.id").value(1))
                .andExpect(jsonPath("$.item.name").value("Дрель"))
                .andExpect(jsonPath("$.item.description").value("Простая дрель"))
                .andExpect(jsonPath("$.item.available").value(true))
                .andExpect(jsonPath("$.booker.id").value(2))
                .andExpect(jsonPath("$.booker.email").value("petr@mail.ru"))
                .andExpect(jsonPath("$.booker.name").value("Пётр"));

        verify(bookingClient, times(1)).findById(5L, 1L);
    }

    @Test
    void shouldReturnNotFoundWhenFindByIdWithUnknownBooking() throws Exception {
        when(bookingClient.findById(99L, 1L))
                .thenReturn(ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Бронирование с id 99 не найдено")));

        mvc.perform(get("/bookings/{bookingId}", 99L)
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Бронирование с id 99 не найдено"));

        verify(bookingClient, times(1)).findById(99L, 1L);
    }

    @Test
    void shouldReturnForbiddenWhenFindByIdByNotBookerOrOwner() throws Exception {
        when(bookingClient.findById(5L, 3L))
                .thenReturn(ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Нет прав на получение информации о бронировании")));

        mvc.perform(get("/bookings/{bookingId}", 5L)
                        .header("X-Sharer-User-Id", 3L))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error")
                        .value("Нет прав на получение информации о бронировании"));

        verify(bookingClient, times(1)).findById(5L, 3L);
    }

    @Test
    void shouldPassStateParamToClientWhenFindByBooker() throws Exception {
        List<Map<String, Object>> responseBody = List.of(Map.of(
                "id", 5,
                "status", "WAITING"
        ));
        when(bookingClient.findByBooker(BookingState.WAITING, 1L))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(get("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .param("state", "WAITING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].status").value("WAITING"));

        verify(bookingClient, times(1)).findByBooker(BookingState.WAITING, 1L);
    }

    @Test
    void shouldUseDefaultStateAllWhenFindByBookerWithoutState() throws Exception {
        List<Map<String, Object>> responseBody = List.of(Map.of(
                "id", 7,
                "status", "APPROVED"
        ));
        when(bookingClient.findByBooker(BookingState.ALL, 1L)).thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(get("/bookings")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].status").value("APPROVED"));

        verify(bookingClient, times(1)).findByBooker(BookingState.ALL, 1L);
    }

    @Test
    void shouldReturnBadRequestWhenFindByBookerWithUnknownState() throws Exception {
        mvc.perform(get("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Неизвестное состояние бронирования: UNKNOWN"));

        verify(bookingClient, never()).findByBooker(any(), any());
    }

    @Test
    void shouldPassStateParamToClientWhenFindByOwner() throws Exception {
        List<Map<String, Object>> responseBody = List.of(Map.of(
                "id", 5,
                "status", "WAITING"
        ));
        when(bookingClient.findByOwner(BookingState.WAITING, 1L))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(get("/bookings/owner")
                        .header("X-Sharer-User-Id", 1L)
                        .param("state", "WAITING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].status").value("WAITING"));

        verify(bookingClient, times(1)).findByOwner(BookingState.WAITING, 1L);
    }

    @Test
    void shouldUseDefaultStateAllWhenFindByOwnerWithoutState() throws Exception {
        List<Map<String, Object>> responseBody = List.of(Map.of(
                "id", 7,
                "status", "APPROVED"
        ));
        when(bookingClient.findByOwner(BookingState.ALL, 1L))
                .thenReturn(ResponseEntity.ok(responseBody));

        mvc.perform(get("/bookings/owner")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].status").value("APPROVED"));

        verify(bookingClient, times(1)).findByOwner(BookingState.ALL, 1L);
    }
}