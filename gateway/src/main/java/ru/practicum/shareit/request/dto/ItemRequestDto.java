package ru.practicum.shareit.request.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ItemRequestDto {
    @NotBlank(message = "описание не должно быть пустым")
    @Size(max = 1000, message = "описание не может быть больше 1000 символов")
    private String description;
}
