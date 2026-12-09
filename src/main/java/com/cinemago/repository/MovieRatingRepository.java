package com.cinemago.repository;

import com.cinemago.model.MovieRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MovieRatingRepository extends JpaRepository<MovieRating, Long> {
    long countByMovieId(Long movieId);
    Optional<MovieRating> findByMovieIdAndUserId(Long movieId, Long userId);

    @Query("select avg(r.score) from MovieRating r where r.movie.id = :movieId")
    Double averageScoreByMovieId(@Param("movieId") Long movieId);

    @Query("select r.movie.id, avg(r.score), count(r) from MovieRating r " +
           "where r.movie.id in :movieIds group by r.movie.id")
    List<Object[]> summarizeByMovieIds(@Param("movieIds") List<Long> movieIds);
}
