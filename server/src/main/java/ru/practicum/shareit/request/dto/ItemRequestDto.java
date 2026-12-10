package ru.practicum.shareit.request.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ItemRequestDto {

    private Long id;
    private String description;
    private Long requestorId;
    private LocalDateTime created;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<ItemInfoDto> items;
}
