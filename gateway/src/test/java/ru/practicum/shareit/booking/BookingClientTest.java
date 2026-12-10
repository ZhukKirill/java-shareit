package ru.practicum.shareit.booking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.client.MockServerRestTemplateCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import ru.practicum.shareit.booking.dto.BookingState;
import ru.practicum.shareit.booking.dto.NewBookingRequestDto;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

public class BookingClientTest {
    private static final String URL = "http://localhost:9090/bookings";

    private MockRestServiceServer server;
    private BookingClient bookingClient;

    @BeforeEach
    void setUp() {
        MockServerRestTemplateCustomizer customizer = new MockServerRestTemplateCustomizer();
        bookingClient = new BookingClient("http://localhost:9090", new RestTemplateBuilder(customizer));
        server = customizer.getServer();
    }

    @Test
    void shouldAddBooking() {
        NewBookingRequestDto dto = new NewBookingRequestDto();
        dto.setStart(LocalDateTime.now().plusDays(1));
        dto.setEnd(LocalDateTime.now().plusDays(2));
        dto.setItemId(5L);

        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Sharer-User-Id", "1"))
                .andExpect(jsonPath("$.itemId").value(5))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = bookingClient.addBooking(dto, 1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldUpdateBookingStatus() {
        server.expect(requestTo(URL + "/1?approved=true"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(header("X-Sharer-User-Id", "2"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = bookingClient.updateBookingStatus(true, 1L, 2L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldFindBookingById() {
        server.expect(requestTo(URL + "/1"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Sharer-User-Id", "2"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = bookingClient.findById(1L, 2L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldFindBookingsByBooker() {
        server.expect(requestTo(URL + "?state=ALL"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Sharer-User-Id", "1"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = bookingClient.findByBooker(BookingState.ALL, 1L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }

    @Test
    void shouldFindBookingsByOwner() {
        server.expect(requestTo(URL + "/owner?state=WAITING"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Sharer-User-Id", "2"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = bookingClient.findByOwner(BookingState.WAITING, 2L);

        server.verify();
        assertThat(response.getBody())
                .isEqualTo(Map.of("id", 1));
    }
}
