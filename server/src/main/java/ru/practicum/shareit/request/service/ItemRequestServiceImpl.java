package ru.practicum.shareit.request.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.storage.ItemStorage;
import ru.practicum.shareit.request.model.ItemRequest;
import ru.practicum.shareit.request.dto.ItemRequestMapper;
import ru.practicum.shareit.request.storage.ItemRequestStorage;
import ru.practicum.shareit.request.dto.ItemInfoDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.storage.UserStorage;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemRequestServiceImpl implements ItemRequestService {
    private final ItemStorage itemStorage;
    private final UserStorage userStorage;
    private final ItemRequestStorage requestStorage;

    @Transactional
    @Override
    public ItemRequestDto addItemRequest(ItemRequestDto requestDto, Long requestorId) {
        ItemRequest itemRequest = ItemRequestMapper.toItemRequest(requestDto);
        checkUser(requestorId);
        itemRequest.setRequestorId(requestorId);
        requestStorage.save(itemRequest);
        return ItemRequestMapper.toRequestDto(itemRequest);
    }

    @Override
    public List<ItemRequestDto> findAllRequestsByUser(Long requestorId) {
        checkUser(requestorId);
        List<ItemRequest> requestList = requestStorage.findAllByRequestorIdOrderByCreatedDesc(requestorId);
        List<Long> requestIds = requestList.stream().map(ItemRequest::getId).toList();

        Map<Long, List<ItemInfoDto>> itemsInfo = itemStorage.findAllByRequestIdIn(requestIds)
                .stream()
                .collect(Collectors.groupingBy(Item::getRequestId,
                        Collectors.mapping(item -> new ItemInfoDto(item.getId(), item.getName(), item.getOwner()),
                                Collectors.toList())));

        return requestList.stream()
                .map(request -> {
                    ItemRequestDto requestDto = ItemRequestMapper.toRequestDto(request);
                    requestDto.setItems(itemsInfo.getOrDefault(request.getId(), List.of()));
                    return requestDto;
                })
                .toList();
    }

    @Override
    public List<ItemRequestDto> findAllRequests(Long requestorId) {
        return requestStorage.findAllByRequestorIdNotOrderByCreatedDesc(requestorId).stream()
                .map(ItemRequestMapper::toRequestDto).toList();
    }

    @Override
    public ItemRequestDto findRequestById(Long requestId) {
        ItemRequest request = requestStorage.findById(requestId)
                .orElseThrow(() -> new NotFoundException("запрос с id = " + requestId + " не найден"));
        List<ItemInfoDto> itemInfoDtos = itemStorage.findByRequestId(requestId).stream()
                .map(item -> new ItemInfoDto(item.getId(), item.getName(), item.getOwner())).toList();
        ItemRequestDto requestDto = ItemRequestMapper.toRequestDto(request);
        requestDto.setItems(itemInfoDtos);
        return requestDto;
    }

    private void checkUser(Long userId) {
        boolean isExists = userStorage.existsById(userId);
        if (!isExists) throw new NotFoundException("пользователь с id " + userId + " не найден");
    }
}
