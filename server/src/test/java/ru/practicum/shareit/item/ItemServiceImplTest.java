package ru.practicum.shareit.item;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.dto.BookingDatesDto;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.CommentRequestDto;
import ru.practicum.shareit.item.dto.CommentResponseDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.PatchItemRequest;
import ru.practicum.shareit.item.model.Comment;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.service.ItemService;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.service.ItemRequestService;
import ru.practicum.shareit.user.model.User;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class ItemServiceImplTest {

    private final ItemService itemService;
    private final ItemRequestService itemRequestService;
    private final EntityManager em;

    @Test
    void shouldAddNewItem() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        ItemDto itemDto = createItemDto("Дрель", "Мощная дрель", true);

        ItemDto savedItem = itemService.addItem(itemDto, ownerId);

        assertThat(savedItem.getId(), notNullValue());
        assertThat(savedItem.getName(), equalTo("Дрель"));
        assertThat(savedItem.getDescription(), equalTo("Мощная дрель"));
        assertThat(savedItem.getAvailable(), equalTo(true));

        em.flush();
        em.clear();
        Item itemFromDb = em.find(Item.class, savedItem.getId());
        assertThat(itemFromDb, notNullValue());
        assertThat(itemFromDb.getOwner(), equalTo(ownerId));
        assertThat(itemFromDb.getName(), equalTo("Дрель"));
        assertThat(itemFromDb.getDescription(), equalTo("Мощная дрель"));
        assertThat(itemFromDb.getIsAvailable(), equalTo(true));
        assertThat(itemFromDb.getRequestId(), nullValue());
    }

    @Test
    void shouldThrowWhenAddItemWithNotExistingUser() {
        ItemDto itemDto = createItemDto("Дрель", "Мощная дрель", true);

        assertThrows(NotFoundException.class, () -> itemService.addItem(itemDto, 999L));
    }

    @Test
    void shouldThrowExceptionWhenAddItemWithNotExistingRequest() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        ItemDto itemDto = createItemDto("Дрель", "Мощная дрель", true);
        itemDto.setRequestId(999L);

        assertThrows(NotFoundException.class, () -> itemService.addItem(itemDto, ownerId));
    }

    @Test
    void shouldAddItemWithExistingRequest() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long requestorId = persistUser("requestor", "requestor@mail.ru");
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");
        Long requestId = itemRequestService.addItemRequest(requestDto, requestorId).getId();
        ItemDto itemDto = createItemDto("Дрель", "Мощная дрель", true);
        itemDto.setRequestId(requestId);

        ItemDto savedItem = itemService.addItem(itemDto, ownerId);

        assertThat(savedItem.getRequestId(), equalTo(requestId));

        em.flush();
        em.clear();
        Item itemFromDb = em.find(Item.class, savedItem.getId());
        assertThat(itemFromDb.getRequestId(), equalTo(requestId));
        assertThat(itemFromDb.getOwner(), equalTo(ownerId));
    }

    @Test
    void shouldFindItemByIdWithoutComments() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        em.flush();
        em.clear();

        ItemDetailsDto foundItem = itemService.findById(itemId);

        assertThat(foundItem.getId(), equalTo(itemId));
        assertThat(foundItem.getName(), equalTo("Дрель"));
        assertThat(foundItem.getDescription(), equalTo("Мощная дрель"));
        assertThat(foundItem.getAvailable(), equalTo(true));
        assertThat(foundItem.getComments(), empty());
        assertThat(foundItem.getLastBooking(), nullValue());
        assertThat(foundItem.getNextBooking(), nullValue());
    }

    @Test
    void shouldThrowWhenFindNotExistingItem() {
        assertThrows(NotFoundException.class, () -> itemService.findById(999L));
    }

    @Test
    void shouldFindItemByIdWithComment() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long authorId = persistUser("author", "author@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime created = LocalDateTime.of(2026, 1, 1, 12, 0);
        Comment comment = new Comment();
        comment.setText("Отличная дрель");
        comment.setItem(em.find(Item.class, itemId));
        comment.setAuthor(em.find(User.class, authorId));
        comment.setCreated(created);
        em.persist(comment);
        em.flush();
        em.clear();

        ItemDetailsDto foundItem = itemService.findById(itemId);

        assertThat(foundItem.getId(), equalTo(itemId));
        assertThat(foundItem.getComments(), hasSize(1));
        CommentResponseDto foundComment = foundItem.getComments().get(0);
        assertThat(foundComment.getId(), equalTo(comment.getId()));
        assertThat(foundComment.getText(), equalTo("Отличная дрель"));
        assertThat(foundComment.getAuthorName(), equalTo("author"));
        assertThat(foundComment.getCreated(), equalTo(created));
    }

    @Test
    void shouldUpdateItem() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        PatchItemRequest patch = new PatchItemRequest();
        patch.setName("Перфоратор");
        patch.setDescription("Мощный перфоратор");
        patch.setAvailable(false);

        ItemDto updatedItem = itemService.updateItem(patch, itemId, ownerId);

        assertThat(updatedItem.getId(), equalTo(itemId));
        assertThat(updatedItem.getName(), equalTo("Перфоратор"));
        assertThat(updatedItem.getDescription(), equalTo("Мощный перфоратор"));
        assertThat(updatedItem.getAvailable(), equalTo(false));

        em.flush();
        em.clear();
        Item itemFromDb = em.find(Item.class, itemId);
        assertThat(itemFromDb.getName(), equalTo("Перфоратор"));
        assertThat(itemFromDb.getDescription(), equalTo("Мощный перфоратор"));
        assertThat(itemFromDb.getIsAvailable(), equalTo(false));
        assertThat(itemFromDb.getOwner(), equalTo(ownerId));
    }

    @Test
    void shouldUpdateItemWithNullFields() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        PatchItemRequest patch = new PatchItemRequest();

        ItemDto updatedItem = itemService.updateItem(patch, itemId, ownerId);

        assertThat(updatedItem.getName(), equalTo("Дрель"));
        assertThat(updatedItem.getDescription(), equalTo("Мощная дрель"));
        assertThat(updatedItem.getAvailable(), equalTo(true));

        em.flush();
        em.clear();
        Item itemFromDb = em.find(Item.class, itemId);
        assertThat(itemFromDb.getName(), equalTo("Дрель"));
        assertThat(itemFromDb.getDescription(), equalTo("Мощная дрель"));
        assertThat(itemFromDb.getIsAvailable(), equalTo(true));
    }

    @Test
    void shouldUpdateItemWithBlankFields() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);

        PatchItemRequest emptyPatch = new PatchItemRequest();
        emptyPatch.setName("");
        emptyPatch.setDescription("");
        ItemDto itemAfterEmptyPatch = itemService.updateItem(emptyPatch, itemId, ownerId);
        assertThat(itemAfterEmptyPatch.getName(), equalTo("Дрель"));
        assertThat(itemAfterEmptyPatch.getDescription(), equalTo("Мощная дрель"));

        PatchItemRequest blankPatch = new PatchItemRequest();
        blankPatch.setName("   ");
        blankPatch.setDescription("   ");
        ItemDto itemAfterBlankPatch = itemService.updateItem(blankPatch, itemId, ownerId);
        assertThat(itemAfterBlankPatch.getName(), equalTo("Дрель"));
        assertThat(itemAfterBlankPatch.getDescription(), equalTo("Мощная дрель"));

        em.flush();
        em.clear();
        Item itemFromDb = em.find(Item.class, itemId);
        assertThat(itemFromDb.getName(), equalTo("Дрель"));
        assertThat(itemFromDb.getDescription(), equalTo("Мощная дрель"));
        assertThat(itemFromDb.getIsAvailable(), equalTo(true));
    }

    @Test
    void shouldThrowWhenUpdateByNotExistingUser() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        PatchItemRequest patch = new PatchItemRequest();
        patch.setName("Перфоратор");

        assertThrows(NotFoundException.class, () -> itemService.updateItem(patch, itemId, 999L));

        em.flush();
        em.clear();
        Item itemFromDb = em.find(Item.class, itemId);
        assertThat(itemFromDb.getName(), equalTo("Дрель"));
    }

    @Test
    void shouldThrowExceptionWhenUpdateNotExistingItem() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        PatchItemRequest patch = new PatchItemRequest();

        assertThrows(NotFoundException.class, () -> itemService.updateItem(patch, 999L, ownerId));
    }

    @Test
    void shouldThrowExceptionWhenUpdateByNotOwner() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long otherUserId = persistUser("other", "other@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        PatchItemRequest patch = new PatchItemRequest();
        patch.setName("Перфоратор");

        assertThrows(ForbiddenException.class, () -> itemService.updateItem(patch, itemId, otherUserId));

        em.flush();
        em.clear();
        Item itemFromDb = em.find(Item.class, itemId);
        assertThat(itemFromDb.getName(), equalTo("Дрель"));
    }

    @Test
    void shouldFindAllByUserWithBookingsAndComment() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        Item item = em.find(Item.class, itemId);
        User booker = em.find(User.class, bookerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

        persistBooking(now.minusDays(3), now.minusDays(2), itemId, bookerId, BookingStatus.APPROVED);

        persistBooking(now.plusDays(2), now.plusDays(3), itemId, bookerId, BookingStatus.APPROVED);

        LocalDateTime created = now.minusDays(1);
        Comment comment = new Comment();
        comment.setText("Отличная дрель");
        comment.setItem(item);
        comment.setAuthor(booker);
        comment.setCreated(created);
        em.persist(comment);
        em.flush();
        em.clear();

        List<ItemDetailsDto> items = List.copyOf(itemService.findAllByUser(ownerId));

        CommentResponseDto expectedComment = new CommentResponseDto(comment.getId(),
                "Отличная дрель", "booker", created);

        ItemDetailsDto expectedItem = new ItemDetailsDto(
                new BookingDatesDto(now.minusDays(3), now.minusDays(2)),
                new BookingDatesDto(now.plusDays(2), now.plusDays(3)));
        expectedItem.setId(itemId);
        expectedItem.setName("Дрель");
        expectedItem.setDescription("Мощная дрель");
        expectedItem.setAvailable(true);
        expectedItem.setComments(List.of(expectedComment));

        assertThat(items, equalTo(List.of(expectedItem)));
    }

    @Test
    void shouldFindAllByUserWithoutComments() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        em.flush();
        em.clear();

        List<ItemDetailsDto> items = List.copyOf(itemService.findAllByUser(ownerId));

        assertThat(items, hasSize(1));
        ItemDetailsDto foundItem = items.getFirst();
        assertThat(foundItem.getId(), equalTo(itemId));
        assertThat(foundItem.getComments(), empty());
    }

    @Test
    void shouldThrowExceptionWhenFindAllByNotExistingUser() {
        assertThrows(NotFoundException.class, () -> itemService.findAllByUser(999L));
    }

    @Test
    void shouldReturnEmptyListWhenUserHasNoItems() {
        Long ownerId = persistUser("owner", "owner@mail.ru");

        assertThat(itemService.findAllByUser(ownerId), empty());
    }

    @Test
    void shouldFindOnlyOwnerItems() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long otherUserId = persistUser("other", "other@mail.ru");
        Long ownerItemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        persistItem("Пила", "Острая пила", true, otherUserId);
        em.flush();
        em.clear();

        List<ItemDetailsDto> items = List.copyOf(itemService.findAllByUser(ownerId));

        assertThat(items, hasSize(1));
        assertThat(items.getFirst().getId(), equalTo(ownerItemId));
    }

    @Test
    void shouldFindAllByUserSortedById() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long firstItemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        Long secondItemId = persistItem("Пила", "Острая пила", true, ownerId);
        em.flush();
        em.clear();

        List<Long> itemIds = itemService.findAllByUser(ownerId).stream()
                .map(ItemDetailsDto::getId)
                .toList();

        assertThat(itemIds, contains(firstItemId, secondItemId));
    }

    @Test
    void shouldNotReturnNotApprovedBookings() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

        persistBooking(now.minusDays(3), now.minusDays(2), itemId, bookerId, BookingStatus.WAITING);

        persistBooking(now.plusDays(2), now.plusDays(3), itemId, bookerId, BookingStatus.REJECTED);
        em.flush();
        em.clear();

        List<ItemDetailsDto> items = List.copyOf(itemService.findAllByUser(ownerId));

        assertThat(items, hasSize(1));
        assertThat(items.getFirst().getLastBooking(), nullValue());
        assertThat(items.getFirst().getNextBooking(), nullValue());
    }

    @Test
    void shouldReturnNearestLastAndNextBookings() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

        persistBooking(now.minusDays(3), now.minusDays(2), itemId, bookerId, BookingStatus.APPROVED);

        persistBooking(now.minusDays(6), now.minusDays(5), itemId, bookerId, BookingStatus.APPROVED);

        persistBooking(now.plusDays(5), now.plusDays(6), itemId, bookerId, BookingStatus.APPROVED);

        persistBooking(now.plusDays(2), now.plusDays(3), itemId, bookerId, BookingStatus.APPROVED);
        em.flush();
        em.clear();

        List<ItemDetailsDto> items = List.copyOf(itemService.findAllByUser(ownerId));

        assertThat(items, hasSize(1));
        assertThat(items.getFirst().getLastBooking(),
                equalTo(new BookingDatesDto(now.minusDays(3), now.minusDays(2))));
        assertThat(items.getFirst().getNextBooking(),
                equalTo(new BookingDatesDto(now.plusDays(2), now.plusDays(3))));
    }

    @Test
    void shouldNotReturnCurrentBookingAsLastOrNext() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now();

        persistBooking(now.minusDays(1), now.plusDays(1), itemId, bookerId, BookingStatus.APPROVED);
        em.flush();
        em.clear();

        List<ItemDetailsDto> items = List.copyOf(itemService.findAllByUser(ownerId));

        assertThat(items, hasSize(1));
        assertThat(items.getFirst().getLastBooking(), nullValue());
        assertThat(items.getFirst().getNextBooking(), nullValue());
    }

    @Test
    void shouldFindItemBySearchTextInLowerCase() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощный инструмент", true, ownerId);
        em.flush();
        em.clear();

        List<Long> foundIds1 = itemService.search("дре").stream()
                .map(ItemDto::getId)
                .toList();
        assertThat(foundIds1, contains(itemId));

        List<Long> foundIds2 = itemService.search("инструме").stream()
                .map(ItemDto::getId)
                .toList();
        assertThat(foundIds2, contains(itemId));
    }

    @Test
    void shouldFindItemBySearchTextInUpperCase() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("дрель", "Мощный инструмент", true, ownerId);
        em.flush();
        em.clear();

        List<Long> foundIds1 = itemService.search("РЕ").stream()
                .map(ItemDto::getId)
                .toList();
        assertThat(foundIds1, contains(itemId));

        List<Long> foundIds2 = itemService.search("МОЩН").stream()
                .map(ItemDto::getId)
                .toList();
        assertThat(foundIds2, contains(itemId));
    }

    @Test
    void shouldReturnEmptyListWhenSearchFindsNothing() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        persistItem("Дрель", "Мощный инструмент", true, ownerId);
        em.flush();
        em.clear();

        assertThat(itemService.search("пила"), empty());
    }

    @Test
    void shouldReturnEmptyListWhenSearchTextIsBlank() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        persistItem("Дрель", "Мощный инструмент", true, ownerId);
        em.flush();
        em.clear();

        assertThat(itemService.search(""), empty());
        assertThat(itemService.search("   "), empty());
    }

    @Test
    void shouldFindOnlyMatchingItems() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощный инструмент", true, ownerId);
        persistItem("Пила", "Острая ножовка", true, ownerId);
        em.flush();
        em.clear();

        List<Long> foundIds = itemService.search("дрель").stream()
                .map(ItemDto::getId)
                .toList();

        assertThat(foundIds, contains(itemId));
    }

    @Test
    void shouldNotFindUnavailableItem() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        persistItem("Дрель", "Мощный инструмент", false, ownerId);
        em.flush();
        em.clear();

        assertThat(itemService.search("дрель"), empty());
    }

    @Test
    void shouldAddComment() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now();

        persistBooking(now.minusDays(3), now.minusDays(2), itemId, bookerId, BookingStatus.APPROVED);
        em.flush();
        em.clear();

        CommentRequestDto request = new CommentRequestDto();
        request.setText("Отличная дрель");

        CommentResponseDto addedComment = itemService.addComment(request, bookerId, itemId);
        em.flush();
        em.clear();

        assertThat(addedComment.getId(), notNullValue());
        assertThat(addedComment.getText(), equalTo("Отличная дрель"));
        assertThat(addedComment.getAuthorName(), equalTo("booker"));

        Comment savedComment = em.find(Comment.class, addedComment.getId());
        assertThat(savedComment.getText(), equalTo("Отличная дрель"));
        assertThat(savedComment.getItem().getId(), equalTo(itemId));
        assertThat(savedComment.getAuthor().getId(), equalTo(bookerId));
    }

    @Test
    void shouldThrowExceptionWhenAddCommentToNotExistingItem() {
        Long authorId = persistUser("author", "author@mail.ru");
        CommentRequestDto request = new CommentRequestDto();
        request.setText("Отличная дрель");

        assertThrows(ValidationException.class, () -> itemService.addComment(request, authorId, 999L));
    }

    @Test
    void shouldThrowExceptionWhenAddCommentByNotExistingUser() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        CommentRequestDto request = new CommentRequestDto();
        request.setText("Отличная дрель");

        assertThrows(NotFoundException.class, () -> itemService.addComment(request, 999L, itemId));
    }

    @Test
    void shouldThrowExceptionWhenAddCommentWithRejectedBooking() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now();

        persistBooking(now.minusDays(3), now.minusDays(2), itemId, bookerId, BookingStatus.REJECTED);
        em.flush();
        em.clear();

        CommentRequestDto request = new CommentRequestDto();
        request.setText("Отличная дрель");

        assertThrows(ValidationException.class, () -> itemService.addComment(request, bookerId, itemId));
    }

    @Test
    void shouldThrowExceptionWhenAddCommentWithWaitingBooking() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now();

        persistBooking(now.minusDays(3), now.minusDays(2), itemId, bookerId, BookingStatus.WAITING);
        em.flush();
        em.clear();

        CommentRequestDto request = new CommentRequestDto();
        request.setText("Отличная дрель");

        assertThrows(ValidationException.class, () -> itemService.addComment(request, bookerId, itemId));
    }

    @Test
    void shouldThrowExceptionWhenAddCommentWithNotFinishedBooking() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now();

        persistBooking(now.minusDays(1), now.plusDays(1), itemId, bookerId, BookingStatus.APPROVED);
        em.flush();
        em.clear();

        CommentRequestDto request = new CommentRequestDto();
        request.setText("Отличная дрель");

        assertThrows(ValidationException.class, () -> itemService.addComment(request, bookerId, itemId));
    }

    @Test
    void shouldThrowExceptionWhenAddCommentWithFutureBooking() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long bookerId = persistUser("booker", "booker@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        LocalDateTime now = LocalDateTime.now();

        persistBooking(now.plusDays(1), now.plusDays(2), itemId, bookerId, BookingStatus.APPROVED);
        em.flush();
        em.clear();

        CommentRequestDto request = new CommentRequestDto();
        request.setText("Отличная дрель");

        assertThrows(ValidationException.class, () -> itemService.addComment(request, bookerId, itemId));
    }

    @Test
    void shouldThrowExceptionWhenAddCommentWithoutBooking() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long authorId = persistUser("author", "author@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        CommentRequestDto request = new CommentRequestDto();
        request.setText("Отличная дрель");

        assertThrows(ValidationException.class, () -> itemService.addComment(request, authorId, itemId));
    }

    @Test
    void shouldDeleteItem() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);

        itemService.deleteItem(ownerId, itemId);
        em.flush();
        em.clear();

        assertThat(em.find(Item.class, itemId), nullValue());
    }

    @Test
    void shouldThrowExceptionWhenDeleteItemByNotExistingUser() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);

        assertThrows(NotFoundException.class, () -> itemService.deleteItem(999L, itemId));
    }

    @Test
    void shouldThrowExceptionWhenDeleteItemByNotOwner() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long otherUserId = persistUser("other", "other@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная дрель", true, ownerId);

        assertThrows(ForbiddenException.class, () -> itemService.deleteItem(otherUserId, itemId));
    }

    @Test
    void shouldDeleteOnlySpecifiedItem() {
        Long ownerId = persistUser("owner", "owner@mail.ru");
        Long drillId = persistItem("Дрель", "Мощная дрель", true, ownerId);
        Long sawId = persistItem("Пила", "Острая пила", true, ownerId);

        itemService.deleteItem(ownerId, drillId);
        em.flush();
        em.clear();

        assertThat(em.find(Item.class, drillId), nullValue());
        assertThat(em.find(Item.class, sawId), notNullValue());
    }

    @Test
    void shouldThrowExceptionWhenDeleteNotExistingItem() {
        Long ownerId = persistUser("owner", "owner@mail.ru");

        assertThrows(NotFoundException.class, () -> itemService.deleteItem(ownerId, 999L));
    }

    @Test
    void shouldDeleteOnlyItemsOfSpecifiedUser() {
        Long firstOwnerId = persistUser("first", "first@mail.ru");
        Long secondOwnerId = persistUser("second", "second@mail.ru");
        Long drillId = persistItem("Дрель", "Мощная дрель", true, firstOwnerId);
        Long sawId = persistItem("Пила", "Острая пила", true, firstOwnerId);
        Long hammerId = persistItem("Молоток", "Тяжёлый молоток", true, secondOwnerId);

        itemService.deleteItemsByUser(firstOwnerId);
        em.flush();
        em.clear();

        assertThat(em.find(Item.class, drillId), nullValue());
        assertThat(em.find(Item.class, sawId), nullValue());
        assertThat(em.find(Item.class, hammerId), notNullValue());
    }

    private ItemDto createItemDto(String name, String description, Boolean available) {
        ItemDto itemDto = new ItemDto();
        itemDto.setName(name);
        itemDto.setDescription(description);
        itemDto.setAvailable(available);
        return itemDto;
    }

    private Long persistUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        em.persist(user);
        return user.getId();
    }

    private Long persistItem(String name, String description, Boolean available, Long ownerId) {
        Item item = new Item();
        item.setName(name);
        item.setDescription(description);
        item.setIsAvailable(available);
        item.setOwner(ownerId);
        em.persist(item);
        return item.getId();
    }

    private void persistBooking(LocalDateTime start, LocalDateTime end, Long itemId, Long bookerId,
                                BookingStatus status) {
        Booking booking = new Booking();
        booking.setStart(start);
        booking.setEnd(end);
        booking.setItem(em.find(Item.class, itemId));
        booking.setBooker(em.find(User.class, bookerId));
        booking.setStatus(status);
        em.persist(booking);
    }
}
