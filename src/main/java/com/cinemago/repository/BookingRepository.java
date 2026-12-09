package com.cinemago.repository;

import com.cinemago.model.Booking;
import com.cinemago.model.BookingStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Booking> findByShowtimeIdAndStatusNot(Long showtimeId, BookingStatus status);
    List<Booking> findAllByOrderByCreatedAtDesc();
    List<Booking> findTop6ByOrderByCreatedAtDesc();
    long countByStatus(BookingStatus status);

    @Query("select coalesce(sum(b.total),0) from Booking b where b.status = :s")
    BigDecimal revenue(@Param("s") BookingStatus s);

    @Query("select b.showtime.movie.title, count(b) from Booking b where b.status = :s " +
           "group by b.showtime.movie.title order by count(b) desc")
    List<Object[]> topMovies(@Param("s") BookingStatus s, Pageable pageable);
}
