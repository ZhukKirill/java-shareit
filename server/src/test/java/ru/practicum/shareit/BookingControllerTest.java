package ru.practicum.shareit;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.BookingController;
import ru.practicum.shareit.booking.dto.BookingResponseDto;
import ru.practicum.shareit.booking.dto.NewBookingRequestDto;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.booking.service.BookingService;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.ItemNotAvailableException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class BookingControllerTest {
    private final MockMvc mvc;
    private final ObjectMapper mapper;

    @MockBean
    private BookingService bookingService;

    @Test
    void shouldAddBooking() throws Exception {
        NewBookingRequestDto requestDto = new NewBookingRequestDto();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = now.plusDays(1);
        LocalDateTime end = now.plusDays(3);
        requestDto.setItemId(1L);
        requestDto.setStart(start);
        requestDto.setEnd(end);

        BookingResponseDto responseDto = new BookingResponseDto();
        responseDto.setId(1L);
        responseDto.setStatus(BookingStatus.WAITING);
        responseDto.setStart(start);
        responseDto.setEnd(end);
        when(bookingService.addBooking(any(), eq(2L))).thenReturn(responseDto);

        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.start").value(start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
                .andExpect(jsonPath("$.end").value(end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)));

        verify(bookingService, times(1)).addBooking(eq(requestDto), eq(2L));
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

        verify(bookingService, never()).addBooking(any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenAddBookingWithInvalidJson() throws Exception {
        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\": 1, \"start\": "))
                .andExpect(status().isBadRequest());

        verify(bookingService, never()).addBooking(any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenAddBookingWithUnavailableItem() throws Exception {
        NewBookingRequestDto requestDto = new NewBookingRequestDto();
        LocalDateTime now = LocalDateTime.now();
        requestDto.setItemId(1L);
        requestDto.setStart(now.plusDays(1));
        requestDto.setEnd(now.plusDays(3));
        when(bookingService.addBooking(any(), eq(2L)))
                .thenThrow(new ItemNotAvailableException("Вещь не доступна для бронирования"));

        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestDto)))
                .andExpect(status().isBadRequest());

        verify(bookingService, times(1)).addBooking(eq(requestDto), eq(2L));
    }

    @Test
    void shouldUpdateBookingStatus() throws Exception {
        BookingResponseDto responseDto = new BookingResponseDto();
        responseDto.setId(5L);
        responseDto.setStatus(BookingStatus.APPROVED);
        when(bookingService.updateBookingStatus(true, 5L, 1L)).thenReturn(responseDto);

        mvc.perform(patch("/bookings/{bookingId}", 5L)
                        .header("X-Sharer-User-Id", 1L)
                        .param("approved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.status").value("APPROVED"));

        verify(bookingService, times(1))
                .updateBookingStatus(true, 5L, 1L);
    }

    @Test
    void shouldReturnBadRequestWhenUpdateBookingStatusWithInvalidBookingId() throws Exception {
        mvc.perform(patch("/bookings/{bookingId}", "abc")
                        .header("X-Sharer-User-Id", 1L)
                        .param("approved", "true"))
                .andExpect(status().isBadRequest());

        verify(bookingService, never()).updateBookingStatus(anyBoolean(), any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateBookingStatusWithInvalidApproved() throws Exception {
        mvc.perform(patch("/bookings/{bookingId}", 5L)
                        .header("X-Sharer-User-Id", 1L)
                        .param("approved", "abc"))
                .andExpect(status().isBadRequest());

        verify(bookingService, never()).updateBookingStatus(anyBoolean(), any(), any());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateBookingStatusWithNoApproved() throws Exception {
        mvc.perform(patch("/bookings/{bookingId}", 5L)
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isBadRequest());

        verify(bookingService, never()).updateBookingStatus(anyBoolean(), any(), any());
    }

    @Test
    void shouldFindById() throws Exception {
        BookingResponseDto responseDto = new BookingResponseDto();
        responseDto.setId(5L);
        responseDto.setStatus(BookingStatus.WAITING);

        when(bookingService.findById(5L, 1L)).thenReturn(responseDto);

        mvc.perform(get("/bookings/{bookingId}", 5L)
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5L))
                .andExpect(jsonPath("$.status").value("WAITING"));

        verify(bookingService, times(1)).findById(5L, 1L);
    }

    @Test
    void shouldReturnNotFoundWhenFindByIdWithUnknownBooking() throws Exception {
        when(bookingService.findById(99L, 1L))
                .thenThrow(new NotFoundException("Бронирование с id 99 не найдено"));

        mvc.perform(get("/bookings/{bookingId}", 99L)
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isNotFound());

        verify(bookingService, times(1)).findById(99L, 1L);
    }

    @Test
    void shouldReturnForbiddenWhenFindByIdByNotBookerOrOwner() throws Exception {
        when(bookingService.findById(5L, 3L))
                .thenThrow(new ForbiddenException("Нет прав на получение информации о бронировании"));

        mvc.perform(get("/bookings/{bookingId}", 5L)
                        .header("X-Sharer-User-Id", 3L))
                .andExpect(status().isForbidden());

        verify(bookingService, times(1)).findById(5L, 3L);
    }

    @Test
    void shouldPassStateParamToServiceWhenFindByBooker() throws Exception {
        BookingResponseDto responseDto = new BookingResponseDto();
        responseDto.setId(5L);
        responseDto.setStatus(BookingStatus.WAITING);
        when(bookingService.findByBooker("WAITING", 1L)).thenReturn(List.of(responseDto));

        mvc.perform(get("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .param("state", "WAITING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].status").value("WAITING"));

        verify(bookingService, times(1)).findByBooker("WAITING", 1L);
    }

    @Test
    void shouldUseDefaultStateAllWhenFindByBookerWithoutState() throws Exception {
        BookingResponseDto responseDto = new BookingResponseDto();
        responseDto.setId(7L);
        responseDto.setStatus(BookingStatus.APPROVED);
        when(bookingService.findByBooker("ALL", 1L)).thenReturn(List.of(responseDto));

        mvc.perform(get("/bookings")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].status").value("APPROVED"));

        verify(bookingService, times(1)).findByBooker("ALL", 1L);
    }

    @Test
    void shouldReturnBadRequestWhenFindByBookerWithUnknownState() throws Exception {
        when(bookingService.findByBooker("UNKNOWN", 1L))
                .thenThrow(new ValidationException("Неизвестное состояние бронирования: UNKNOWN"));

        mvc.perform(get("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest());

        verify(bookingService, times(1)).findByBooker("UNKNOWN", 1L);
    }

    @Test
    void shouldPassStateParamToServiceWhenFindByOwner() throws Exception {
        BookingResponseDto responseDto = new BookingResponseDto();
        responseDto.setId(5L);
        responseDto.setStatus(BookingStatus.WAITING);
        when(bookingService.findByOwner("WAITING", 1L)).thenReturn(List.of(responseDto));

        mvc.perform(get("/bookings/owner")
                        .header("X-Sharer-User-Id", 1L)
                        .param("state", "WAITING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].status").value("WAITING"));

        verify(bookingService, times(1)).findByOwner("WAITING", 1L);
    }

    @Test
    void shouldUseDefaultStateAllWhenFindByOwnerWithoutState() throws Exception {
        BookingResponseDto responseDto = new BookingResponseDto();
        responseDto.setId(7L);
        responseDto.setStatus(BookingStatus.APPROVED);
        when(bookingService.findByOwner("ALL", 1L)).thenReturn(List.of(responseDto));

        mvc.perform(get("/bookings/owner")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].status").value("APPROVED"));

        verify(bookingService, times(1)).findByOwner("ALL", 1L);
    }

}