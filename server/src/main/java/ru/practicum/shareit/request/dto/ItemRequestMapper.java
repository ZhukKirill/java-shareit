package ru.practicum.shareit.request.dto;

import ru.practicum.shareit.request.model.ItemRequest;
import java.time.LocalDateTime;

public class ItemRequestMapper {
    public static ItemRequestDto toRequestDto(ItemRequest itemRequest) {
        ItemRequestDto dto = new ItemRequestDto();
        dto.setId(itemRequest.getId());
        dto.setDescription(itemRequest.getDescription());
        dto.setRequestorId(itemRequest.getRequestorId());
        dto.setCreated(itemRequest.getCreated());
        return dto;
    }

    public static ItemRequest toItemRequest(ItemRequestDto dto) {
        ItemRequest itemRequest = new ItemRequest();
        itemRequest.setDescription(dto.getDescription());
        itemRequest.setCreated(LocalDateTime.now());
        return itemRequest;
    }
}
