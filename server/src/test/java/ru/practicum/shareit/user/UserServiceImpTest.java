package ru.practicum.shareit.user;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.dto.PatchUserRequest;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.service.UserService;
import java.util.Collection;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class UserServiceImpTest {

    private final UserService userService;
    private final EntityManager em;

	@Test
	void shouldAddNewUser() {
        UserDto userDto = createUserDto("name", "email@mail.ru");
        UserDto returnedUser = userService.addUser(userDto);
        assertThat(returnedUser.getEmail(), equalTo("email@mail.ru"));
        assertThat(returnedUser.getName(), equalTo("name"));

        em.flush();
        em.clear();
        User returnedUserDb = em.find(User.class, returnedUser.getId());
        assertThat(returnedUserDb.getName(), equalTo(userDto.getName()));
        assertThat(returnedUserDb.getEmail(), equalTo(userDto.getEmail()));
	}

    @Test
    void shouldThrowExceptionWhenAddWithEmailDuplicated() {
        persistUser("name1", "email@mail.ru");
        UserDto duplicate  = createUserDto("name2", "email@mail.ru");
        assertThrows(ConflictException.class, () -> userService.addUser(duplicate));
    }

    @Test
    void shouldReturnAllUsers() {
        persistUser("name1", "email1@mail.ru");
        persistUser("name2", "email2@mail.ru");
        Collection<UserDto> userList = userService.findAll();
        assertThat(userList, hasSize(2));
        assertThat(userList.stream().map(UserDto::getEmail).toList(),
                containsInAnyOrder("email1@mail.ru", "email2@mail.ru"));
    }

    @Test
    void shouldReturnEmptyListWhenNoUsers() {
        Collection<UserDto> users = userService.findAll();
        assertThat(users, empty());
    }

    @Test
    void shouldUpdateUser() {
        Long id = persistUser("name1", "email1@mail.ru");

        PatchUserRequest patch  = new PatchUserRequest("email2@mail.ru", "name2");
        UserDto updatedUser = userService.updateUser(id, patch);

        assertThat(updatedUser.getEmail(), equalTo("email2@mail.ru"));
        assertThat(updatedUser.getName(), equalTo("name2"));

        em.flush();
        em.clear();
        User updatedUserFromDb = em.find(User.class, id);
        assertThat(updatedUserFromDb.getEmail(), equalTo("email2@mail.ru"));
        assertThat(updatedUserFromDb.getName(), equalTo("name2"));
    }

    @Test
    void shouldUpdateUserWithNoEmail() {
        Long id = persistUser("name1", "email1@mail.ru");

        UserDto updatedWithNullEmail = userService.updateUser(id, new PatchUserRequest(null, "name2"));
        assertThat(updatedWithNullEmail.getName(), equalTo("name2"));
        assertThat(updatedWithNullEmail.getEmail(), equalTo("email1@mail.ru"));

        UserDto updatedWithBlankEmail = userService.updateUser(id, new PatchUserRequest("", "name3"));
        assertThat(updatedWithBlankEmail.getName(), equalTo("name3"));
        assertThat(updatedWithBlankEmail.getEmail(), equalTo("email1@mail.ru"));

        UserDto updatedWithSpacesEmail = userService.updateUser(id, new PatchUserRequest("   ", "name4"));
        assertThat(updatedWithSpacesEmail.getName(), equalTo("name4"));
        assertThat(updatedWithSpacesEmail.getEmail(), equalTo("email1@mail.ru"));

        em.flush();
        em.clear();
        User userFromDb = em.find(User.class, id);
        assertThat(userFromDb.getName(), equalTo("name4"));
        assertThat(userFromDb.getEmail(), equalTo("email1@mail.ru"));
    }

    @Test
    void shouldUpdateWithNoName() {
        Long id = persistUser("name1", "email1@mail.ru");

        UserDto updatedWithNullName = userService
                .updateUser(id, new PatchUserRequest("email2@mail.ru", null));
        assertThat(updatedWithNullName.getEmail(), equalTo("email2@mail.ru"));
        assertThat(updatedWithNullName.getName(), equalTo("name1"));

        UserDto updatedWithBlankName = userService
                .updateUser(id, new PatchUserRequest("email3@mail.ru", ""));
        assertThat(updatedWithBlankName.getEmail(), equalTo("email3@mail.ru"));
        assertThat(updatedWithBlankName.getName(), equalTo("name1"));

        UserDto updatedWithSpacesName = userService
                .updateUser(id, new PatchUserRequest("email4@mail.ru", "   "));
        assertThat(updatedWithSpacesName.getEmail(), equalTo("email4@mail.ru"));
        assertThat(updatedWithSpacesName.getName(), equalTo("name1"));

        em.flush();
        em.clear();
        User userFromDb = em.find(User.class, id);
        assertThat(userFromDb.getEmail(), equalTo("email4@mail.ru"));
        assertThat(userFromDb.getName(), equalTo("name1"));
    }

    @Test
    void shouldUpdateUserWithOwnEmail() {
        Long id = persistUser("name1", "email1@mail.ru");
        UserDto updatedWithSameEmail = userService
                .updateUser(id, new PatchUserRequest("email1@mail.ru", "name2"));

        assertThat(updatedWithSameEmail.getEmail(), equalTo("email1@mail.ru"));
        assertThat(updatedWithSameEmail.getName(), equalTo("name2"));

        em.flush();
        em.clear();
        User userFromDb = em.find(User.class, id);
        assertThat(userFromDb.getEmail(), equalTo("email1@mail.ru"));
        assertThat(userFromDb.getName(), equalTo("name2"));
    }

    @Test
    void shouldThrowExceptionWhenUpdateWithEmailDuplicated() {
        Long id = persistUser("name1", "email1@mail.ru");

        persistUser("name3", "email3@mail.ru");
        assertThrows(ConflictException.class,
                () -> userService.updateUser(id, new PatchUserRequest("email3@mail.ru", "name2")));
        assertThrows(ConflictException.class,
                () -> userService.updateUser(id, new PatchUserRequest("EMAIL3@mail.ru", "name2")));

        em.flush();
        em.clear();
        User userFromDb = em.find(User.class, id);
        assertThat(userFromDb.getEmail(), equalTo("email1@mail.ru"));
        assertThat(userFromDb.getName(), equalTo("name1"));
    }

    @Test
    void shouldThrowExceptionWhenUpdateNotExistingUser() {
        assertThrows(NotFoundException.class,
                () -> userService.updateUser(999L, new PatchUserRequest("email1@mail.ru", "name1")));
    }

    @Test
    void shouldDeleteUser() {
        Long id = persistUser("name1", "email1@mail.ru");

        userService.deleteUser(id);
        assertThrows(NotFoundException.class,
                () -> userService.findById(id));

        em.flush();
        em.clear();
        assertThat(em.find(User.class, id), nullValue());
    }

    @Test
    void shouldDeleteUserWithItems() {
        Long ownerId = persistUser("name1", "email1@mail.ru");
        Long itemId = persistItem("Дрель", "Мощная", true, ownerId);

        userService.deleteUser(ownerId);
        em.flush();
        em.clear();

        assertThat(em.find(User.class, ownerId), nullValue());
        assertThat(em.find(Item.class, itemId), nullValue());
    }

    @Test
    void shouldFindUserById() {
        Long id = persistUser("name1", "email1@mail.ru");

        UserDto foundUser = userService.findById(id);

        assertThat(foundUser.getId(), equalTo(id));
        assertThat(foundUser.getName(), equalTo("name1"));
        assertThat(foundUser.getEmail(), equalTo("email1@mail.ru"));
    }

    @Test
    void shouldThrowExceptionWhenFindNotExistingUser() {
        assertThrows(NotFoundException.class, () -> userService.findById(999L));
    }

    private UserDto createUserDto(String name, String email) {
        UserDto userDto = new UserDto();
        userDto.setName(name);
        userDto.setEmail(email);
        return userDto;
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
}
