package ru.practicum.shareit.request;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.dto.ItemInfoDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.model.ItemRequest;
import ru.practicum.shareit.request.service.ItemRequestService;
import ru.practicum.shareit.user.model.User;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class ItemRequestServiceImplTest {

    private final ItemRequestService itemRequestService;
    private final EntityManager em;

    @Test
    void shouldAddItemRequest() {
        Long requestorId = persistUser("requestor", "requestor@mail.ru");
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");

        ItemRequestDto addedRequest = itemRequestService.addItemRequest(requestDto, requestorId);
        em.flush();
        em.clear();

        assertThat(addedRequest.getId(), notNullValue());
        assertThat(addedRequest.getDescription(), equalTo("Нужна дрель"));
        assertThat(addedRequest.getRequestorId(), equalTo(requestorId));
        assertThat(addedRequest.getCreated(), notNullValue());

        ItemRequest savedRequest = em.find(ItemRequest.class, addedRequest.getId());

        assertThat(savedRequest.getId(), notNullValue());
        assertThat(savedRequest.getDescription(), equalTo("Нужна дрель"));
        assertThat(savedRequest.getRequestorId(), equalTo(requestorId));
        assertThat(savedRequest.getCreated(), notNullValue());
    }

    @Test
    void shouldThrowExceptionWhenAddItemRequestByNotExistingUser() {
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");

        assertThrows(NotFoundException.class, () -> itemRequestService.addItemRequest(requestDto, 999L));
    }

    @Test
    void shouldFindAllRequestsByUserWithItem() {
        Long requestorId = persistUser("requestor", "requestor@mail.ru");
        Long firstOwnerId = persistUser("first", "first@mail.ru");
        Long secondOwnerId = persistUser("second", "second@mail.ru");
        Long requestId = persistItemRequest("Нужна дрель", requestorId, LocalDateTime.now());
        Long firstDrillId = persistItem("Дрель мощная", "Мощная дрель", true, firstOwnerId, requestId);
        Long secondDrillId = persistItem("Дрель обычная", "Обычная дрель", true, secondOwnerId, requestId);
        em.flush();
        em.clear();

        List<ItemRequestDto> requests = itemRequestService.findAllRequestsByUser(requestorId);

        assertThat(requests, hasSize(1));
        assertThat(requests.getFirst().getId(), equalTo(requestId));
        assertThat(requests.getFirst().getDescription(), equalTo("Нужна дрель"));
        assertThat(requests.getFirst().getItems(), hasSize(2));
        assertThat(requests.getFirst().getItems(), containsInAnyOrder(
                new ItemInfoDto(firstDrillId, "Дрель мощная", firstOwnerId),
                new ItemInfoDto(secondDrillId, "Дрель обычная", secondOwnerId)));
    }

    @Test
    void shouldFindAllRequestsByUserWithoutItems() {
        Long requestorId = persistUser("requestor", "requestor@mail.ru");
        Long requestId = persistItemRequest("Нужна дрель", requestorId, LocalDateTime.now());
        em.flush();
        em.clear();

        List<ItemRequestDto> requests = itemRequestService.findAllRequestsByUser(requestorId);

        assertThat(requests, hasSize(1));
        assertThat(requests.getFirst().getId(), equalTo(requestId));
        assertThat(requests.getFirst().getDescription(), equalTo("Нужна дрель"));
        assertThat(requests.getFirst().getItems(), empty());
    }

    @Test
    void shouldFindAllRequestsByUserSortedByCreatedDesc() {
        Long requestorId = persistUser("requestor", "requestor@mail.ru");
        LocalDateTime now = LocalDateTime.now();
        Long oldId = persistItemRequest("Старый запрос", requestorId, now.minusDays(2));
        Long middleId = persistItemRequest("Средний запрос", requestorId, now.minusDays(1));
        Long newId = persistItemRequest("Новый запрос", requestorId, now);
        em.flush();
        em.clear();

        List<ItemRequestDto> requests = itemRequestService.findAllRequestsByUser(requestorId);

        assertThat(requests.stream().map(ItemRequestDto::getId).toList(), contains(newId, middleId, oldId));
    }

    @Test
    void shouldFindAllRequestsByUserWithItemsInOwnRequests() {
        Long requestorId = persistUser("requestor", "requestor@mail.ru");
        Long drillOwnerId = persistUser("drillOwner", "drillOwner@mail.ru");
        Long sawOwnerId = persistUser("sawOwner", "sawOwner@mail.ru");
        LocalDateTime now = LocalDateTime.now();
        Long drillRequestId = persistItemRequest("Нужна дрель", requestorId, now.minusDays(1));
        Long sawRequestId = persistItemRequest("Нужна пила", requestorId, now);
        Long drillId = persistItem("Дрель", "Мощная дрель", true, drillOwnerId, drillRequestId);
        Long sawId = persistItem("Пила", "Острая пила", true, sawOwnerId, sawRequestId);
        em.flush();
        em.clear();

        List<ItemRequestDto> requests = itemRequestService.findAllRequestsByUser(requestorId);

        assertThat(requests, hasSize(2));
        assertThat(requests.get(0).getId(), equalTo(sawRequestId));
        assertThat(requests.get(1).getId(), equalTo(drillRequestId));
        assertThat(requests.get(0).getItems(), contains(new ItemInfoDto(sawId, "Пила", sawOwnerId)));
        assertThat(requests.get(1).getItems(), contains(new ItemInfoDto(drillId, "Дрель", drillOwnerId)));
    }

    @Test
    void shouldThrowExceptionWhenFindAllRequestsByNotExistingUser() {
        assertThrows(NotFoundException.class, () -> itemRequestService.findAllRequestsByUser(999L));
    }

    @Test
    void shouldFindAllRequestsOfOtherUsers() {
        Long callerId = persistUser("caller", "caller@mail.ru");
        Long firstUserId = persistUser("first", "first@mail.ru");
        Long secondUserId = persistUser("second", "second@mail.ru");
        LocalDateTime now = LocalDateTime.now();
        Long olderId = persistItemRequest("Нужна дрель", firstUserId, now.minusDays(1));
        Long newerId = persistItemRequest("Нужна пила", secondUserId, now);
        em.flush();
        em.clear();

        List<ItemRequestDto> requests = itemRequestService.findAllRequests(callerId);

        assertThat(requests, hasSize(2));
        assertThat(requests.stream().map(ItemRequestDto::getId).toList(), contains(newerId, olderId));
        assertThat(requests.get(0).getRequestorId(), equalTo(secondUserId));
        assertThat(requests.get(1).getRequestorId(), equalTo(firstUserId));
    }

    @Test
    void shouldNotReturnOwnRequestsInFindAllRequests() {
        Long callerId = persistUser("caller", "caller@mail.ru");
        Long otherUserId = persistUser("other", "other@mail.ru");
        LocalDateTime now = LocalDateTime.now();
        persistItemRequest("Свой старый запрос", callerId, now.minusDays(2));
        persistItemRequest("Свой новый запрос", callerId, now.minusDays(1));
        Long otherRequestId = persistItemRequest("Нужна дрель", otherUserId, now);
        em.flush();
        em.clear();

        List<ItemRequestDto> requests = itemRequestService.findAllRequests(callerId);

        assertThat(requests, hasSize(1));
        assertThat(requests.stream().map(ItemRequestDto::getId).toList(), contains(otherRequestId));
        assertThat(requests.getFirst().getRequestorId(), equalTo(otherUserId));
    }

    @Test
    void shouldReturnEmptyListWhenNoRequestsOfOtherUsers() {
        Long callerId = persistUser("caller", "caller@mail.ru");

        List<ItemRequestDto> requests = itemRequestService.findAllRequests(callerId);

        assertThat(requests, empty());
    }

    @Test
    void shouldFindRequestByIdWithItems() {
        Long requestorId = persistUser("requestor", "requestor@mail.ru");
        Long firstOwnerId = persistUser("first", "first@mail.ru");
        Long secondOwnerId = persistUser("second", "second@mail.ru");
        Long requestId = persistItemRequest("Нужна дрель", requestorId, LocalDateTime.now());
        Long drillId = persistItem("Дрель", "Мощная дрель", true, firstOwnerId, requestId);
        Long sawId = persistItem("Обычная дрель", "дрель обычная",
                true, secondOwnerId, requestId);
        em.flush();
        em.clear();

        ItemRequestDto foundRequest = itemRequestService.findRequestById(requestId);

        assertThat(foundRequest.getId(), equalTo(requestId));
        assertThat(foundRequest.getDescription(), equalTo("Нужна дрель"));
        assertThat(foundRequest.getRequestorId(), equalTo(requestorId));
        assertThat(foundRequest.getItems(), containsInAnyOrder(
                new ItemInfoDto(drillId, "Дрель", firstOwnerId),
                new ItemInfoDto(sawId, "Обычная дрель", secondOwnerId)));
    }

    @Test
    void shouldFindRequestByIdWithoutItems() {
        Long requestorId = persistUser("requestor", "requestor@mail.ru");
        Long requestId = persistItemRequest("Нужна дрель", requestorId, LocalDateTime.now());
        em.flush();
        em.clear();

        ItemRequestDto foundRequest = itemRequestService.findRequestById(requestId);

        assertThat(foundRequest.getId(), equalTo(requestId));
        assertThat(foundRequest.getDescription(), equalTo("Нужна дрель"));
        assertThat(foundRequest.getItems(), empty());
    }

    @Test
    void shouldThrowExceptionWhenFindNotExistingRequest() {
        assertThrows(NotFoundException.class, () -> itemRequestService.findRequestById(999L));
    }

    private Long persistUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        em.persist(user);
        return user.getId();
    }

    private Long persistItem(String name, String description, Boolean available, Long ownerId, Long requestId) {
        Item item = new Item();
        item.setName(name);
        item.setDescription(description);
        item.setIsAvailable(available);
        item.setOwner(ownerId);
        item.setRequestId(requestId);
        em.persist(item);
        return item.getId();
    }

    private Long persistItemRequest(String description, Long requestorId, LocalDateTime created) {
        ItemRequest request = new ItemRequest();
        request.setDescription(description);
        request.setRequestorId(requestorId);
        request.setCreated(created);
        em.persist(request);
        return request.getId();
    }
}
