package com.cinemago.service;

import com.cinemago.model.*;
import com.cinemago.repository.BookingRepository;
import com.cinemago.repository.ShowtimeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class BookingService {
    public static final BigDecimal BOOKING_FEE = new BigDecimal("1.00");
    public static final List<String> ROWS = List.of("A", "B", "C", "D", "E", "F", "G", "H");
    public static final int COLS = 10;
    private static final Pattern SEAT = Pattern.compile("^[A-H](10|[1-9])$");
    private static final int HOLD_MINUTES = 5;

    private final BookingRepository bookings;
    private final ShowtimeRepository showtimes;

    public BookingService(BookingRepository bookings, ShowtimeRepository showtimes) {
        this.bookings = bookings;
        this.showtimes = showtimes;
    }

    /** Seats that are paid, or pending and still held (5 minutes). */
    public Set<String> takenSeats(Long showtimeId) {
        Set<String> taken = new HashSet<>();
        LocalDateTime holdLimit = LocalDateTime.now().minusMinutes(HOLD_MINUTES);
        for (Booking b : bookings.findByShowtimeIdAndStatusNot(showtimeId, BookingStatus.CANCELLED)) {
            boolean active = b.getStatus() == BookingStatus.PAID || b.getCreatedAt().isAfter(holdLimit);
            if (active && b.getSeats() != null) taken.addAll(Arrays.asList(b.getSeats().split(",")));
        }
        return taken;
    }

    @Transactional
    public Booking create(User user, Long showtimeId, String seatsCsv) {
        Showtime st = showtimes.findById(showtimeId).orElseThrow(() -> new IllegalArgumentException("Showtime not found"));
        if (seatsCsv == null || seatsCsv.isBlank()) throw new IllegalArgumentException("Please select at least one seat");
        List<String> seats = Arrays.stream(seatsCsv.split(",")).map(String::trim).distinct().toList();
        for (String s : seats) if (!SEAT.matcher(s).matches()) throw new IllegalArgumentException("Invalid seat " + s);
        Set<String> taken = takenSeats(showtimeId);
        for (String s : seats) if (taken.contains(s)) throw new IllegalArgumentException("Seat " + s + " is already reserved");

        Booking b = new Booking();
        b.setUser(user);
        b.setShowtime(st);
        b.setSeats(String.join(",", seats));
        b.setTotal(st.getPrice().multiply(BigDecimal.valueOf(seats.size())).add(BOOKING_FEE));
        b.setCode("CG" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
        return bookings.save(b);
    }

    @Transactional
    public Booking markPaid(Booking b, String method) {
        b.setPaymentMethod(method);
        b.setStatus(BookingStatus.PAID);
        return bookings.save(b);
    }

    @Transactional
    public Booking cancel(Booking b) {
        b.setStatus(BookingStatus.CANCELLED);
        return bookings.save(b);
    }
}
