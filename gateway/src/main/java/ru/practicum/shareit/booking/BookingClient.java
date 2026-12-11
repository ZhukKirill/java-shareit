package ru.practicum.shareit.booking;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.util.DefaultUriBuilderFactory;
import ru.practicum.shareit.booking.dto.BookingState;
import ru.practicum.shareit.booking.dto.NewBookingRequestDto;
import ru.practicum.shareit.client.BaseClient;

import java.util.Map;

@Service
public class BookingClient extends BaseClient {
    private static final String API_PREFIX = "/bookings";

    @Autowired
    public BookingClient(@Value("${shareit-server.url}") String serverUrl, RestTemplateBuilder builder) {
        super(
                builder
                        .uriTemplateHandler(new DefaultUriBuilderFactory(serverUrl + API_PREFIX))
                        .requestFactory(() -> new HttpComponentsClientHttpRequestFactory())
                        .build()
        );
    }

    public ResponseEntity<Object> addBooking(NewBookingRequestDto newBookingRequestDto, Long bookerId) {
        return post("", bookerId, newBookingRequestDto);
    }

    public ResponseEntity<Object> updateBookingStatus(boolean approved, Long bookingId, Long ownerId) {
        Map<String, Object> parameters = Map.of(
                "approved", approved
        );
        return patch("/" + bookingId + "?approved={approved}", ownerId, parameters, null);
    }

    public ResponseEntity<Object> findById(Long bookingId, Long requesterId) {
        return get("/" + bookingId, requesterId);
    }

    public ResponseEntity<Object> findByBooker(BookingState state, Long requesterId) {
        Map<String, Object> parameters = Map.of(
                "state", state.name()
        );
        return get("?state={state}", requesterId, parameters);
    }

    public ResponseEntity<Object> findByOwner(BookingState state, Long requesterId) {
        Map<String, Object> parameters = Map.of(
                "state", state.name()
        );
        return get("/owner?state={state}", requesterId, parameters);
    }
}
