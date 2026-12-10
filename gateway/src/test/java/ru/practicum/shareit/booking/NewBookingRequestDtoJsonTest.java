package ru.practicum.shareit.booking;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;
import ru.practicum.shareit.booking.dto.NewBookingRequestDto;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class NewBookingRequestDtoJsonTest {
    private final JacksonTester<NewBookingRequestDto> json;

    @Test
    void shouldDeserializeNewBookingRequestDto() throws Exception {
        String content = "{"
                + "\"start\": \"2030-12-10T12:00:00\", "
                + "\"end\": \"2030-12-11T12:00:00\", "
                + "\"itemId\": 1"
                + "}";

        NewBookingRequestDto dto = json.parseObject(content);

        assertThat(dto.getStart())
                .isEqualTo(LocalDateTime.of(2030, 12, 10, 12, 0, 0));
        assertThat(dto.getEnd())
                .isEqualTo(LocalDateTime.of(2030, 12, 11, 12, 0, 0));
        assertThat(dto.getItemId()).isEqualTo(1L);
    }

    @Test
    void shouldNotSerializeValideBookingTime() throws Exception {
        NewBookingRequestDto dto = new NewBookingRequestDto();
        dto.setStart(LocalDateTime.of(2030, 12, 10, 12, 0, 0));
        dto.setEnd(LocalDateTime.of(2030, 12, 11, 12, 0, 0));
        dto.setItemId(1L);

        JsonContent<NewBookingRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathStringValue("$.start")
                .isEqualTo("2030-12-10T12:00:00");
        assertThat(result).extractingJsonPathStringValue("$.end")
                .isEqualTo("2030-12-11T12:00:00");
        assertThat(result).extractingJsonPathNumberValue("$.itemId").isEqualTo(1);
        assertThat(result).doesNotHaveJsonPath("$.valideBookingTime");
    }
}
