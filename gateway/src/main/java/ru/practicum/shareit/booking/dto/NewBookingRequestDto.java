package ru.practicum.shareit.booking.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NewBookingRequestDto {

    @NotNull(message = "начало срока бронирования должно быть указано")
    @FutureOrPresent(message = "начало срока бронирования должно быть в будущем")
    private LocalDateTime start;

    @NotNull(message = "конец срока бронирования должен быть указан")
    @Future(message = "конец срока бронирования должен быть в будущем")
    private LocalDateTime end;

    @NotNull
    private Long itemId;

    @JsonIgnore
    @AssertTrue(message = "Дата окончания должна быть позже даты начала")
    private boolean isValideBookingTime() {
        return start == null || end == null || end.isAfter(start);
    }

}
