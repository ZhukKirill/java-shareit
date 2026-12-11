package ru.practicum.shareit.request;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;
import ru.practicum.shareit.request.dto.ItemInfoDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class ItemRequestDtoJsonTest {
    private final JacksonTester<ItemRequestDto> json;

    @Test
    void shouldNotSerializeItemsWhenNull() throws Exception {
        ItemRequestDto dto = createDto();
        dto.setItems(null);

        JsonContent<ItemRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.id").isEqualTo(1);
        assertThat(result).extractingJsonPathStringValue("$.description")
                .isEqualTo("Нужна дрель");
        assertThat(result).extractingJsonPathNumberValue("$.requestorId").isEqualTo(2);
        assertThat(result).extractingJsonPathStringValue("$.created")
                .isEqualTo("2026-12-08T12:00:00");
        assertThat(result).doesNotHaveJsonPath("$.items");
    }

    @Test
    void shouldSerializeItemsWhenNotNull() throws Exception {
        ItemRequestDto dto = createDto();
        dto.setItems(List.of(new ItemInfoDto(3L, "Дрель", 4L)));

        JsonContent<ItemRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.id").isEqualTo(1);
        assertThat(result).extractingJsonPathStringValue("$.description")
                .isEqualTo("Нужна дрель");
        assertThat(result).extractingJsonPathNumberValue("$.requestorId").isEqualTo(2);
        assertThat(result).extractingJsonPathStringValue("$.created")
                .isEqualTo("2026-12-08T12:00:00");
        assertThat(result).extractingJsonPathArrayValue("$.items").hasSize(1);
        assertThat(result).extractingJsonPathNumberValue("$.items[0].itemId").isEqualTo(3);
        assertThat(result).extractingJsonPathStringValue("$.items[0].name")
                .isEqualTo("Дрель");
        assertThat(result).extractingJsonPathNumberValue("$.items[0].ownerId").isEqualTo(4);
    }

    @Test
    void shouldSerializeEmptyItems() throws Exception {
        ItemRequestDto dto = createDto();
        dto.setItems(List.of());

        JsonContent<ItemRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathArrayValue("$.items").isEmpty();
    }

    private ItemRequestDto createDto() {
        ItemRequestDto dto = new ItemRequestDto();
        dto.setId(1L);
        dto.setDescription("Нужна дрель");
        dto.setRequestorId(2L);
        dto.setCreated(LocalDateTime.of(2026, 12, 8, 12, 0, 0));
        return dto;
    }
}
