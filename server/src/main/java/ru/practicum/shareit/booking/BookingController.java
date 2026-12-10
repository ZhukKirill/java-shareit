package ru.practicum.shareit.booking;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import ru.practicum.shareit.booking.dto.BookingResponseDto;
import ru.practicum.shareit.booking.dto.NewBookingRequestDto;
import ru.practicum.shareit.booking.service.BookingService;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/bookings")
public class BookingController {
    private final BookingService bookingService;

    @PostMapping
    BookingResponseDto addBooking(@RequestBody NewBookingRequestDto newBookingRequestDto,
                                  @RequestHeader("X-Sharer-User-Id") Long bookerId) {
        return bookingService.addBooking(newBookingRequestDto, bookerId);
    }

    @PatchMapping("/{bookingId}")
    public BookingResponseDto updateBookingStatus(@RequestParam boolean approved, @PathVariable Long bookingId,
                                    @RequestHeader("X-Sharer-User-Id") Long ownerId) {
        return bookingService.updateBookingStatus(approved,bookingId, ownerId);
    }

    @GetMapping("/{bookingId}")
    public BookingResponseDto findById(@PathVariable Long bookingId,
                                       @RequestHeader("X-Sharer-User-Id") Long requesterId) {
        return bookingService.findById(bookingId, requesterId);
    }

    @GetMapping
    public List<BookingResponseDto> findByBooker(@RequestParam(required = false, defaultValue = "ALL") String state,
                                               @RequestHeader("X-Sharer-User-Id") Long requesterId) {
        return bookingService.findByBooker(state, requesterId);
    }

    @GetMapping("/owner")
    public List<BookingResponseDto> findByOwner(@RequestParam(required = false, defaultValue = "ALL") String state,
                                                @RequestHeader("X-Sharer-User-Id") Long requesterId) {
        return bookingService.findByOwner(state, requesterId);
    }
}
