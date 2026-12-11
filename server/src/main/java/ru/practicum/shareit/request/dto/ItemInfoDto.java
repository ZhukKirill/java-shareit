package ru.practicum.shareit.request.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ItemInfoDto {
    Long itemId;
    String name;
    Long ownerId;
}
