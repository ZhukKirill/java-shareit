package ru.practicum.shareit.booking;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.dto.BookingResponseDto;
import ru.practicum.shareit.booking.dto.NewBookingRequestDto;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.booking.service.BookingService;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.ItemNotAvailableException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.model.User;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class BookingServiceImpTest {

    private final BookingService bookingService;
    private final EntityManager em;

    @Test
    void shouldAddBooking() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime end = start.plusDays(2);
        NewBookingRequestDto request = createBookingRequest(start, end, itemId);

        BookingResponseDto savedBooking = bookingService.addBooking(request, bookerId);

        assertThat(savedBooking.getId(), notNullValue());
        assertThat(savedBooking.getStatus(), equalTo(BookingStatus.WAITING));
        assertThat(savedBooking.getStart(), equalTo(start));
        assertThat(savedBooking.getEnd(), equalTo(end));
        assertThat(savedBooking.getItem().getId(), equalTo(itemId));
        assertThat(savedBooking.getBooker().getId(), equalTo(bookerId));

        em.flush();
        em.clear();

        Booking bookingFromDb = em.find(Booking.class, savedBooking.getId());
        assertThat(bookingFromDb, notNullValue());
        assertThat(bookingFromDb.getStatus(), equalTo(BookingStatus.WAITING));
        assertThat(bookingFromDb.getStart(), equalTo(start));
        assertThat(bookingFromDb.getEnd(), equalTo(end));
        assertThat(bookingFromDb.getItem().getId(), equalTo(itemId));
        assertThat(bookingFromDb.getBooker().getId(), equalTo(bookerId));
    }

    @Test
    void shouldThrowExceptionWhenAddBookingForNotExistingItem() {
        Long bookerId = persistUser("booker", "booker@mail.ru");
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        NewBookingRequestDto request = createBookingRequest(start, start.plusDays(2), 999L);

        assertThrows(NotFoundException.class, () -> bookingService.addBooking(request, bookerId));
    }

    @Test
    void shouldThrowExceptionWhenOwnerBooksOwnItem() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        NewBookingRequestDto request = createBookingRequest(start, start.plusDays(2), itemId);

        assertThrows(ValidationException.class, () -> bookingService.addBooking(request, ownerId));
    }

    @Test
    void shouldThrowExceptionWhenAddBookingByNotExistingUser() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        NewBookingRequestDto request = createBookingRequest(start, start.plusDays(2), itemId);

        assertThrows(NotFoundException.class, () -> bookingService.addBooking(request, 999L));
    }

    @Test
    void shouldThrowExceptionWhenAddBookingForNotAvailableItem() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", false, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        NewBookingRequestDto request = createBookingRequest(start, start.plusDays(2), itemId);

        assertThrows(ItemNotAvailableException.class, () -> bookingService.addBooking(request, bookerId));
    }

    @Test
    void shouldApproveBooking() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        Long bookingId = persistBooking(start, start.plusDays(2), itemId, bookerId, BookingStatus.WAITING);

        BookingResponseDto updatedBooking = bookingService.updateBookingStatus(true, bookingId, ownerId);

        assertThat(updatedBooking.getStatus(), equalTo(BookingStatus.APPROVED));

        em.flush();
        em.clear();

        assertThat(em.find(Booking.class, bookingId).getStatus(), equalTo(BookingStatus.APPROVED));
    }

    @Test
    void shouldRejectBooking() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        Long bookingId = persistBooking(start, start.plusDays(2), itemId, bookerId, BookingStatus.WAITING);

        BookingResponseDto updatedBooking = bookingService.updateBookingStatus(false, bookingId, ownerId);

        assertThat(updatedBooking.getStatus(), equalTo(BookingStatus.REJECTED));

        em.flush();
        em.clear();

        assertThat(em.find(Booking.class, bookingId).getStatus(), equalTo(BookingStatus.REJECTED));
    }

    @Test
    void shouldThrowExceptionWhenUpdateStatusOfNotExistingBooking() {
        Long ownerId = persistUser("owner", "owner@mail.ru");

        assertThrows(NotFoundException.class,
                () -> bookingService.updateBookingStatus(true, 999L, ownerId));
    }

    @Test
    void shouldThrowExceptionWhenUpdateStatusByNotOwner() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        Long bookingId = persistBooking(start, start.plusDays(2), itemId, bookerId, BookingStatus.WAITING);

        assertThrows(ForbiddenException.class,
                () -> bookingService.updateBookingStatus(true, bookingId, bookerId));

        em.flush();
        em.clear();

        assertThat(em.find(Booking.class, bookingId).getStatus(), equalTo(BookingStatus.WAITING));
    }

    @Test
    void shouldFindBookingByIdForBooker() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime end = start.plusDays(2);
        Long bookingId = persistBooking(start, end, itemId, bookerId, BookingStatus.WAITING);
        em.flush();
        em.clear();

        BookingResponseDto foundBooking = bookingService.findById(bookingId, bookerId);

        assertThat(foundBooking.getId(), equalTo(bookingId));
        assertThat(foundBooking.getStatus(), equalTo(BookingStatus.WAITING));
        assertThat(foundBooking.getStart(), equalTo(start));
        assertThat(foundBooking.getEnd(), equalTo(end));
        assertThat(foundBooking.getItem().getId(), equalTo(itemId));
        assertThat(foundBooking.getBooker().getId(), equalTo(bookerId));
    }

    @Test
    void shouldFindBookingByIdForOwner() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime end = start.plusDays(2);
        Long bookingId = persistBooking(start, end, itemId, bookerId, BookingStatus.WAITING);
        em.flush();
        em.clear();

        BookingResponseDto foundBooking = bookingService.findById(bookingId, ownerId);

        assertThat(foundBooking.getId(), equalTo(bookingId));
        assertThat(foundBooking.getStatus(), equalTo(BookingStatus.WAITING));
        assertThat(foundBooking.getStart(), equalTo(start));
        assertThat(foundBooking.getEnd(), equalTo(end));
        assertThat(foundBooking.getItem().getId(), equalTo(itemId));
        assertThat(foundBooking.getBooker().getId(), equalTo(bookerId));
    }

    @Test
    void shouldThrowExceptionWhenFindBookingByNotExistingUser() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        Long bookingId = persistBooking(start, start.plusDays(2), itemId, bookerId, BookingStatus.WAITING);

        assertThrows(NotFoundException.class,
                () -> bookingService.findById(bookingId, 999L));
    }

    @Test
    void shouldThrowExceptionWhenFindNotExistingBooking() {
        Long userId = persistUser("user", "user@mail.ru");

        assertThrows(NotFoundException.class,
                () -> bookingService.findById(999L, userId));
    }

    @Test
    void shouldThrowExceptionWhenFindBookingByStranger() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long strangerId = persistUser("stranger", "stranger@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        Long bookingId = persistBooking(start, start.plusDays(2), itemId, bookerId, BookingStatus.WAITING);

        assertThrows(ForbiddenException.class,
                () -> bookingService.findById(bookingId, strangerId));
    }

    @Test
    void shouldFindAllBookingsByBookerSortedByStartDesc() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

        Long pastId = persistBooking(now.minusDays(5), now.minusDays(3), itemId, bookerId, BookingStatus.REJECTED);
        Long futureId = persistBooking(now.plusDays(5), now.plusDays(7), itemId, bookerId, BookingStatus.APPROVED);
        Long currentId = persistBooking(now.minusDays(3), now.plusDays(2), itemId, bookerId, BookingStatus.WAITING);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByBooker("ALL", bookerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(futureId, currentId, pastId));
        assertBooking(bookings.get(0), futureId, now.plusDays(5), now.plusDays(7),
                BookingStatus.APPROVED, itemId, bookerId);
        assertBooking(bookings.get(1), currentId, now.minusDays(3), now.plusDays(2),
                BookingStatus.WAITING, itemId, bookerId);
        assertBooking(bookings.get(2), pastId, now.minusDays(5), now.minusDays(3),
                BookingStatus.REJECTED, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByBooker("all", bookerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(),
                contains(futureId, currentId, pastId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldFindCurrentBookingsByBooker() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long currentId = persistBooking(now.minusDays(1), now.plusDays(1), itemId, bookerId, BookingStatus.APPROVED);
        persistBooking(now.plusDays(3), now.plusDays(4), itemId, bookerId, BookingStatus.APPROVED);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByBooker("CURRENT", bookerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(currentId));
        assertBooking(bookings.getFirst(), currentId, now.minusDays(1), now.plusDays(1),
                BookingStatus.APPROVED, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByBooker("current", bookerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(), contains(currentId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldFindPastBookingsByBooker() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long pastId = persistBooking(now.minusDays(5), now.minusDays(4), itemId, bookerId, BookingStatus.APPROVED);
        persistBooking(now.plusDays(3), now.plusDays(4), itemId, bookerId, BookingStatus.APPROVED);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByBooker("PAST", bookerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(pastId));
        assertBooking(bookings.getFirst(), pastId, now.minusDays(5), now.minusDays(4),
                BookingStatus.APPROVED, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByBooker("past", bookerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(), contains(pastId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldFindFutureBookingsByBooker() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long approvedId = persistBooking(now.plusDays(3), now.plusDays(4), itemId, bookerId, BookingStatus.APPROVED);
        persistBooking(now.plusDays(5), now.plusDays(6), itemId, bookerId, BookingStatus.WAITING);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByBooker("FUTURE", bookerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(approvedId));
        assertBooking(bookings.getFirst(), approvedId, now.plusDays(3), now.plusDays(4),
                BookingStatus.APPROVED, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByBooker("future", bookerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(), contains(approvedId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldFindWaitingBookingsByBooker() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long futureId = persistBooking(now.plusDays(3), now.plusDays(4), itemId, bookerId, BookingStatus.WAITING);
        persistBooking(now.minusDays(5), now.minusDays(4), itemId, bookerId, BookingStatus.WAITING);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByBooker("WAITING", bookerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(futureId));
        assertBooking(bookings.getFirst(), futureId, now.plusDays(3), now.plusDays(4),
                BookingStatus.WAITING, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByBooker("waiting", bookerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(), contains(futureId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldFindRejectedBookingsByBooker() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long rejectedId = persistBooking(now.plusDays(3), now.plusDays(4), itemId, bookerId, BookingStatus.REJECTED);
        persistBooking(now.plusDays(6), now.plusDays(7), itemId, bookerId, BookingStatus.APPROVED);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByBooker("REJECTED", bookerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(rejectedId));
        assertBooking(bookings.getFirst(), rejectedId, now.plusDays(3), now.plusDays(4),
                BookingStatus.REJECTED, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByBooker("rejected", bookerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(), contains(rejectedId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldNotReturnBookingsOfOtherBookers() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long otherBookerId = persistUser("other", "other@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.SECONDS);
        persistBooking(start, start.plusDays(2), itemId, otherBookerId, BookingStatus.WAITING);

        List<BookingResponseDto> bookings = bookingService.findByBooker("ALL", bookerId);

        assertThat(bookings, empty());
    }

    @Test
    void shouldThrowExceptionWhenFindBookingsByNotExistingBooker() {
        assertThrows(NotFoundException.class,
                () -> bookingService.findByBooker("ALL", 999L));
    }

    @Test
    void shouldThrowExceptionWhenFindBookingsByBookerWithUnknownState() {
        Long bookerId = persistUser("booker", "booker@mail.ru");

        assertThrows(ValidationException.class,
                () -> bookingService.findByBooker("UNKNOWN", bookerId));
    }

    @Test
    void shouldFindAllBookingsByOwnerSortedByStartDesc() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long firstBookerId = persistUser("firstBooker", "first@mail.ru");
        Long secondBookerId = persistUser("secondBooker", "second@mail.ru");
        Long drillId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        Long sawId = persistItem("Пила", "Острая пила", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long pastId = persistBooking(now.minusDays(5), now.minusDays(3), drillId, firstBookerId,
                BookingStatus.REJECTED);
        Long futureId = persistBooking(now.plusDays(5), now.plusDays(7), sawId, secondBookerId, BookingStatus.APPROVED);
        Long currentId = persistBooking(now.minusDays(2), now.plusDays(2), sawId, firstBookerId,
                BookingStatus.WAITING);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByOwner("ALL", ownerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(),
                contains(futureId, currentId, pastId));
        assertBooking(bookings.get(0), futureId, now.plusDays(5), now.plusDays(7),
                BookingStatus.APPROVED, sawId, secondBookerId);
        assertBooking(bookings.get(1), currentId, now.minusDays(2), now.plusDays(2),
                BookingStatus.WAITING, sawId, firstBookerId);
        assertBooking(bookings.get(2), pastId, now.minusDays(5), now.minusDays(3),
                BookingStatus.REJECTED, drillId, firstBookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByOwner("all", ownerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(),
                contains(futureId, currentId, pastId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldFindCurrentBookingsByOwner() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long currentId = persistBooking(now.minusDays(1), now.plusDays(1), itemId, bookerId, BookingStatus.APPROVED);
        persistBooking(now.plusDays(3), now.plusDays(4), itemId, bookerId, BookingStatus.APPROVED);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByOwner("CURRENT", ownerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(currentId));
        assertBooking(bookings.getFirst(), currentId, now.minusDays(1), now.plusDays(1),
                BookingStatus.APPROVED, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByOwner("current", ownerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(), contains(currentId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldFindPastBookingsByOwner() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long pastId = persistBooking(now.minusDays(5), now.minusDays(4), itemId, bookerId, BookingStatus.APPROVED);
        persistBooking(now.plusDays(3), now.plusDays(4), itemId, bookerId, BookingStatus.APPROVED);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByOwner("PAST", ownerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(pastId));
        assertBooking(bookings.getFirst(), pastId, now.minusDays(5), now.minusDays(4),
                BookingStatus.APPROVED, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByOwner("past", ownerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(), contains(pastId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldFindFutureBookingsByOwner() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long approvedId = persistBooking(now.plusDays(3), now.plusDays(4), itemId, bookerId, BookingStatus.APPROVED);
        persistBooking(now.plusDays(5), now.plusDays(6), itemId, bookerId, BookingStatus.WAITING);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByOwner("FUTURE", ownerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(approvedId));
        assertBooking(bookings.getFirst(), approvedId, now.plusDays(3), now.plusDays(4),
                BookingStatus.APPROVED, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByOwner("future", ownerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(), contains(approvedId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldFindWaitingBookingsByOwner() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long futureId = persistBooking(now.plusDays(3), now.plusDays(4), itemId, bookerId, BookingStatus.WAITING);
        persistBooking(now.minusDays(5), now.minusDays(4), itemId, bookerId, BookingStatus.WAITING);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByOwner("WAITING", ownerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(futureId));
        assertBooking(bookings.getFirst(), futureId, now.plusDays(3), now.plusDays(4),
                BookingStatus.WAITING, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByOwner("waiting", ownerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(), contains(futureId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldFindRejectedBookingsByOwner() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Long rejectedId = persistBooking(now.plusDays(3), now.plusDays(4), itemId, bookerId, BookingStatus.REJECTED);
        persistBooking(now.plusDays(5), now.plusDays(6), itemId, bookerId, BookingStatus.APPROVED);

        em.flush();
        em.clear();

        List<BookingResponseDto> bookings = bookingService.findByOwner("REJECTED", ownerId);

        assertThat(bookings.stream().map(BookingResponseDto::getId).toList(), contains(rejectedId));
        assertBooking(bookings.getFirst(), rejectedId, now.plusDays(3), now.plusDays(4),
                BookingStatus.REJECTED, itemId, bookerId);

        List<BookingResponseDto> lowerCaseBookings = bookingService.findByOwner("rejected", ownerId);

        assertThat(lowerCaseBookings.stream().map(BookingResponseDto::getId).toList(), contains(rejectedId));
        assertThat(lowerCaseBookings, equalTo(bookings));
    }

    @Test
    void shouldNotReturnBookingsOfOtherOwnersItems() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long otherOwnerId = persistUser("otherOwner", "other@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        persistItem("Дрель", "Мощная дрель", true, ownerId);
        Long otherItemId = persistItem("Пила", "Острая пила", true, otherOwnerId);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        persistBooking(start, start.plusDays(2), otherItemId, bookerId, BookingStatus.WAITING);

        List<BookingResponseDto> bookings = bookingService.findByOwner("ALL", ownerId);

        assertThat(bookings, empty());
    }

    @Test
    void shouldThrowExceptionWhenFindBookingsByNotExistingOwner() {
        assertThrows(NotFoundException.class,
                () -> bookingService.findByOwner("ALL", 999L));
    }

    @Test
    void shouldThrowExceptionWhenFindBookingsByOwnerWithUnknownState() {
        Long ownerId = persistUser("owner", "owner@mail.ru");

        assertThrows(ValidationException.class,
                () -> bookingService.findByOwner("UNKNOWN", ownerId));
    }

    private NewBookingRequestDto createBookingRequest(LocalDateTime start, LocalDateTime end, Long itemId) {
        NewBookingRequestDto request = new NewBookingRequestDto();
        request.setStart(start);
        request.setEnd(end);
        request.setItemId(itemId);
        return request;
    }

    private Long persistUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        em.persist(user);
        return user.getId();
    }

    private Long persistItem(String name, String description, Boolean available, Long ownerId) {
        Item item = new Item();
        item.setName(name);
        item.setDescription(description);
        item.setIsAvailable(available);
        item.setOwner(ownerId);
        em.persist(item);
        return item.getId();
    }

    private Long persistBooking(LocalDateTime start, LocalDateTime end, Long itemId, Long bookerId,
                                BookingStatus status) {
        Booking booking = new Booking();
        booking.setStart(start);
        booking.setEnd(end);
        booking.setItem(em.find(Item.class, itemId));
        booking.setBooker(em.find(User.class, bookerId));
        booking.setStatus(status);
        em.persist(booking);
        return booking.getId();
    }

    private void assertBooking(BookingResponseDto booking, Long id, LocalDateTime start, LocalDateTime end,
                               BookingStatus status, Long itemId, Long bookerId) {
        Item item = em.find(Item.class, itemId);
        User booker = em.find(User.class, bookerId);
        assertThat(booking.getId(), equalTo(id));
        assertThat(booking.getStart(), equalTo(start));
        assertThat(booking.getEnd(), equalTo(end));
        assertThat(booking.getStatus(), equalTo(status));
        assertThat(booking.getItem().getId(), equalTo(itemId));
        assertThat(booking.getItem().getName(), equalTo(item.getName()));
        assertThat(booking.getItem().getDescription(), equalTo(item.getDescription()));
        assertThat(booking.getItem().getAvailable(), equalTo(item.getIsAvailable()));
        assertThat(booking.getBooker().getId(), equalTo(bookerId));
        assertThat(booking.getBooker().getName(), equalTo(booker.getName()));
        assertThat(booking.getBooker().getEmail(), equalTo(booker.getEmail()));
    }
}
