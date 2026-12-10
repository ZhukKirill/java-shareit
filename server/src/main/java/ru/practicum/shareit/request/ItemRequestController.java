package ru.practicum.shareit.request;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.service.ItemRequestService;
import java.util.Collection;

@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/requests")
public class ItemRequestController {
    private final ItemRequestService requestService;

    @PostMapping
    public ItemRequestDto addRequest(@RequestBody ItemRequestDto request,
                                     @RequestHeader("X-Sharer-User-Id") Long requestorId) {
        return requestService.addItemRequest(request, requestorId);
    }

    @GetMapping
    public Collection<ItemRequestDto> findAllRequestsByUser(@RequestHeader("X-Sharer-User-Id") Long requestorId) {
        return requestService.findAllRequestsByUser(requestorId);
    }

    @GetMapping("/all")
    public Collection<ItemRequestDto> findAllRequests(@RequestHeader("X-Sharer-User-Id") Long requestorId) {
        return requestService.findAllRequests(requestorId);
    }

    @GetMapping("/{requestId}")
    public ItemRequestDto findRequestById(@PathVariable Long requestId) {
        return requestService.findRequestById(requestId);
    }
}