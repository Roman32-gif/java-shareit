package ru.practicum.shareit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.BookingService;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.exceptions.ForbiddenException;
import ru.practicum.shareit.exceptions.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.user.model.User;

import java.time.LocalDateTime;
import java.util.List;

import static org.hibernate.validator.internal.util.Contracts.assertNotNull;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class BookingServiceImplTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Test
    void create_SavesBookingAndReturnsBookingDto() {
        User owner = createUser("Owner", "owner@example.com");
        User booker = createUser("Booker", "booker@example.com");
        Item item = createItem(owner, "Drill");

        LocalDateTime start = LocalDateTime.now().plusDays(2);
        LocalDateTime end = LocalDateTime.now().plusDays(3);

        BookingCreateDto dto = new BookingCreateDto();
        dto.setItemId(item.getId());
        dto.setStart(start);
        dto.setEnd(end);

        BookingDto created = bookingService.create(dto, booker.getId());

        assertNotNull(created);
        assertNotNull(created.getId());
        assertEquals(item.getId(), created.getItem().getId());
        assertEquals(booker.getId(), created.getBooker().getId());
        assertEquals(start, created.getStart());
        assertEquals(end, created.getEnd());

        Booking saved = bookingRepository.findById(created.getId()).orElseThrow();
        assertEquals(item.getId(), saved.getItem().getId());
        assertEquals(booker.getId(), saved.getBooker().getId());
    }

    @Test
    void approveBooking_ChangesBookingStatus() {
        User owner = createUser("Owner", "owner2@example.com");
        User booker = createUser("Booker", "booker2@example.com");
        Item item = createItem(owner, "Hammer");
        Booking booking = createBooking(item, booker);

        BookingDto approved = bookingService.approveBooking(
                booking.getId(), owner.getId(), true);

        assertNotNull(approved);
        assertEquals(BookingStatus.APPROVED, approved.getStatus());

        Booking saved = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.APPROVED, saved.getStatus());
    }

    @Test
    void getBookingById_ReturnsBookingDto() {
        User owner = createUser("Owner", "owner3@example.com");
        User booker = createUser("Booker", "booker3@example.com");
        Item item = createItem(owner, "Saw");
        Booking booking = createBooking(item, booker);

        BookingDto result = bookingService.getBookingById(
                booking.getId(), booker.getId());

        assertNotNull(result);
        assertEquals(booking.getId(), result.getId());
        assertEquals(item.getId(), result.getItem().getId());
        assertEquals(booker.getId(), result.getBooker().getId());
        assertEquals(BookingStatus.WAITING, result.getStatus());
    }

    @Test
    void getAllBookingsByUserId_ReturnsBookerBookings() {
        User owner = createUser("Owner", "owner4@example.com");
        User booker = createUser("Booker", "booker4@example.com");
        User anotherBooker = createUser("Another", "another4@example.com");

        Item item = createItem(owner, "Drill");
        Item anotherItem = createItem(owner, "Saw");

        createBooking(item, booker);
        createBooking(anotherItem, anotherBooker);

        List<BookingDto> bookings =
                bookingService.getAllBookingsByUserId(booker.getId(), "ALL");

        assertEquals(1, bookings.size());
        assertEquals(booker.getId(), bookings.get(0).getBooker().getId());
        assertEquals(item.getId(), bookings.get(0).getItem().getId());
    }

    @Test
    void getAllBookingsByOwnerId_ReturnsBookingsForOwnedItems() {
        User owner = createUser("Owner", "owner5@example.com");
        User anotherOwner = createUser("Another", "another5@example.com");
        User booker = createUser("Booker", "booker5@example.com");

        Item item = createItem(owner, "Drill");
        Item anotherItem = createItem(anotherOwner, "Saw");

        createBooking(item, booker);
        createBooking(anotherItem, booker);

        List<BookingDto> bookings =
                bookingService.getAllBookingsByOwnerId(owner.getId(), "ALL");

        assertEquals(1, bookings.size());
        assertEquals(item.getId(), bookings.get(0).getItem().getId());
        assertEquals(booker.getId(), bookings.get(0).getBooker().getId());
    }

    private User createUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        return userRepository.save(user);
    }

    private Item createItem(User owner, String name) {
        Item item = new Item();
        item.setName(name);
        item.setDescription("Test description");
        item.setAvailable(true);
        item.setOwner(owner);
        return itemRepository.save(item);
    }

    private Booking createBooking(Item item, User booker) {
        Booking booking = new Booking();
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStart(LocalDateTime.now().plusDays(2));
        booking.setEnd(LocalDateTime.now().plusDays(3));
        booking.setStatus(BookingStatus.WAITING);
        return bookingRepository.save(booking);
    }

    @Test
    void create_WithUnavailableItem_ThrowsException() {
        User owner = createUser("Owner", "owner@example.com");
        User booker = createUser("Booker", "booker@example.com");
        Item item = createItem(owner, "Drill");

        item.setAvailable(false);
        itemRepository.save(item);

        BookingCreateDto dto = new BookingCreateDto();
        dto.setItemId(item.getId());
        dto.setStart(LocalDateTime.now().plusDays(1));
        dto.setEnd(LocalDateTime.now().plusDays(2));

        assertThrows(IllegalArgumentException.class,
                () -> bookingService.create(dto, booker.getId()));
    }

    @Test
    void create_WithOwnItem_ThrowsException() {
        User owner = createUser("Owner", "owner@example.com");
        Item item = createItem(owner, "Drill");

        BookingCreateDto dto = new BookingCreateDto();
        dto.setItemId(item.getId());
        dto.setStart(LocalDateTime.now().plusDays(1));
        dto.setEnd(LocalDateTime.now().plusDays(2));

        assertThrows(NotFoundException.class,
                () -> bookingService.create(dto, owner.getId()));
    }

    @Test
    void create_WithInvalidDates_ThrowsException() {
        User owner = createUser("Owner", "owner@example.com");
        User booker = createUser("Booker", "booker@example.com");
        Item item = createItem(owner, "Drill");

        BookingCreateDto dto = new BookingCreateDto();
        dto.setItemId(item.getId());
        dto.setStart(LocalDateTime.now().plusDays(2));
        dto.setEnd(LocalDateTime.now().plusDays(1));

        assertThrows(IllegalArgumentException.class,
                () -> bookingService.create(dto, booker.getId()));
    }

    @Test
    void create_WithUnknownUser_ThrowsException() {
        BookingCreateDto dto = new BookingCreateDto();

        assertThrows(NotFoundException.class,
                () -> bookingService.create(dto, Long.MAX_VALUE));
    }

    @Test
    void create_WithUnknownItem_ThrowsException() {
        User booker = createUser("Booker", "booker@example.com");

        BookingCreateDto dto = new BookingCreateDto();
        dto.setItemId(Long.MAX_VALUE);

        assertThrows(NotFoundException.class,
                () -> bookingService.create(dto, booker.getId()));
    }

    @Test
    void approveBooking_ByNonOwner_ThrowsException() {
        User owner = createUser("Owner", "owner@example.com");
        User booker = createUser("Booker", "booker@example.com");
        Item item = createItem(owner, "Drill");
        Booking booking = createBooking(item, booker);

        assertThrows(ForbiddenException.class,
                () -> bookingService.approveBooking(
                        booking.getId(), booker.getId(), true));
    }

    @Test
    void approveBooking_AlreadyProcessed_ThrowsException() {
        User owner = createUser("Owner", "owner@example.com");
        User booker = createUser("Booker", "booker@example.com");
        Item item = createItem(owner, "Drill");
        Booking booking = createBooking(item, booker);

        booking.setStatus(BookingStatus.APPROVED);
        bookingRepository.save(booking);

        assertThrows(IllegalArgumentException.class,
                () -> bookingService.approveBooking(
                        booking.getId(), owner.getId(), true));
    }

    @Test
    void approveBooking_Rejected_ReturnsRejectedStatus() {
        User owner = createUser("Owner", "owner@example.com");
        User booker = createUser("Booker", "booker@example.com");
        Item item = createItem(owner, "Drill");
        Booking booking = createBooking(item, booker);

        BookingDto result = bookingService.approveBooking(
                booking.getId(), owner.getId(), false);

        assertEquals(BookingStatus.REJECTED, result.getStatus());
    }

    @Test
    void getBookingById_WithUnknownBooking_ThrowsException() {
        User user = createUser("User", "user@example.com");

        assertThrows(NotFoundException.class,
                () -> bookingService.getBookingById(
                        Long.MAX_VALUE, user.getId()));
    }

    @Test
    void getBookingById_ByUnrelatedUser_ThrowsException() {
        User owner = createUser("Owner", "owner@example.com");
        User booker = createUser("Booker", "booker@example.com");
        User stranger = createUser("Stranger", "stranger@example.com");

        Item item = createItem(owner, "Drill");
        Booking booking = createBooking(item, booker);

        assertThrows(NotFoundException.class,
                () -> bookingService.getBookingById(
                        booking.getId(), stranger.getId()));
    }

    @Test
    void getBookingById_ByOwner_ReturnsBooking() {
        User owner = createUser("Owner", "owner@example.com");
        User booker = createUser("Booker", "booker@example.com");
        Item item = createItem(owner, "Drill");
        Booking booking = createBooking(item, booker);

        BookingDto result = bookingService.getBookingById(
                booking.getId(), owner.getId());

        assertEquals(booking.getId(), result.getId());
    }

    @Test
    void getAllBookings_WithInvalidState_ThrowsException() {
        User user = createUser("User", "user@example.com");

        assertThrows(IllegalArgumentException.class,
                () -> bookingService.getAllBookingsByUserId(
                        user.getId(), "UNKNOWN"));
    }

    @Test
    void getAllBookingsByUserId_FiltersByState() {
        User owner = createUser("Owner", "owner@example.com");
        User booker = createUser("Booker", "booker@example.com");
        Item item = createItem(owner, "Drill");
        Booking booking = createBooking(item, booker);

        Long userId = booker.getId();

        assertEquals(1, bookingService
                .getAllBookingsByUserId(userId, "FUTURE").size());

        assertEquals(1, bookingService
                .getAllBookingsByUserId(userId, "WAITING").size());

        assertTrue(bookingService
                .getAllBookingsByUserId(userId, "CURRENT").isEmpty());

        assertTrue(bookingService
                .getAllBookingsByUserId(userId, "PAST").isEmpty());

        assertTrue(bookingService
                .getAllBookingsByUserId(userId, "REJECTED").isEmpty());

        booking.setStatus(BookingStatus.REJECTED);
        bookingRepository.save(booking);

        assertEquals(1, bookingService
                .getAllBookingsByUserId(userId, "REJECTED").size());

        assertTrue(bookingService
                .getAllBookingsByUserId(userId, "WAITING").isEmpty());
    }

    @Test
    void getAllBookingsByOwnerId_FiltersByState() {
        User owner = createUser("Owner", "owner@example.com");
        User booker = createUser("Booker", "booker@example.com");
        Item item = createItem(owner, "Drill");
        Booking booking = createBooking(item, booker);

        Long userId = owner.getId();

        assertEquals(1, bookingService
                .getAllBookingsByOwnerId(userId, "FUTURE").size());

        assertEquals(1, bookingService
                .getAllBookingsByOwnerId(userId, "WAITING").size());

        assertTrue(bookingService
                .getAllBookingsByOwnerId(userId, "CURRENT").isEmpty());

        assertTrue(bookingService
                .getAllBookingsByOwnerId(userId, "PAST").isEmpty());

        assertTrue(bookingService
                .getAllBookingsByOwnerId(userId, "REJECTED").isEmpty());

        booking.setStatus(BookingStatus.REJECTED);
        bookingRepository.save(booking);

        assertEquals(1, bookingService
                .getAllBookingsByOwnerId(userId, "REJECTED").size());

        assertTrue(bookingService
                .getAllBookingsByOwnerId(userId, "WAITING").isEmpty());
    }
}
