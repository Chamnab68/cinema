package com.cinemago.repository;

import com.cinemago.model.Showtime;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {
    List<Showtime> findByMovieIdAndStartTimeAfterOrderByStartTime(Long movieId, LocalDateTime after);
    List<Showtime> findAllByOrderByStartTimeDesc();
    List<Showtime> findByStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTime(
            LocalDateTime start, LocalDateTime end);
    List<Showtime> findByCinemaIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTime(
            Long cinemaId, LocalDateTime start, LocalDateTime end);
    List<Showtime> findByMovieIdOrderByStartTimeDesc(Long movieId);
}
