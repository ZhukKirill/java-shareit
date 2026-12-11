package ru.practicum.shareit.booking;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.shareit.booking.dto.BookingState;
import ru.practicum.shareit.booking.dto.NewBookingRequestDto;

@Slf4j
@RestController
@RequiredArgsConstructor
@Validated
@RequestMapping(path = "/bookings")
public class BookingController {
    private final BookingClient bookingClient;

    @PostMapping
    public ResponseEntity<Object> addBooking(@RequestBody @Valid NewBookingRequestDto newBookingRequestDto,
                                             @RequestHeader("X-Sharer-User-Id") Long bookerId) {
        return bookingClient.addBooking(newBookingRequestDto, bookerId);
    }

    @PatchMapping("/{bookingId}")
    public ResponseEntity<Object> updateBookingStatus(@RequestParam boolean approved,
                                                      @PathVariable Long bookingId,
                                                      @RequestHeader("X-Sharer-User-Id") Long ownerId) {
        return bookingClient.updateBookingStatus(approved, bookingId, ownerId);
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<Object> findById(@PathVariable Long bookingId,
                                           @RequestHeader("X-Sharer-User-Id") Long requesterId) {
        return bookingClient.findById(bookingId, requesterId);
    }

    @GetMapping
    public ResponseEntity<Object> findByBooker(@RequestParam(required = false, defaultValue = "ALL") String state,
                                               @RequestHeader("X-Sharer-User-Id") Long requesterId) {
        BookingState bookingState = BookingState.from(state);
        return bookingClient.findByBooker(bookingState, requesterId);
    }

    @GetMapping("/owner")
    public ResponseEntity<Object> findByOwner(@RequestParam(required = false, defaultValue = "ALL") String state,
                                              @RequestHeader("X-Sharer-User-Id") Long requesterId) {
        BookingState bookingState = BookingState.from(state);
        return bookingClient.findByOwner(bookingState, requesterId);
    }
}
