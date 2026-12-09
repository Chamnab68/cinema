package com.cinemago.service;

import com.cinemago.model.Movie;
import com.cinemago.model.MovieRating;
import com.cinemago.model.User;
import com.cinemago.repository.MovieRatingRepository;
import com.cinemago.repository.MovieRepository;
import com.cinemago.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

@Service
public class MovieRatingService {
    private final MovieRatingRepository ratings;
    private final MovieRepository movies;
    private final UserRepository users;

    public MovieRatingService(MovieRatingRepository ratings, MovieRepository movies, UserRepository users) {
        this.ratings = ratings;
        this.movies = movies;
        this.users = users;
    }

    public long count(Long movieId) {
        return ratings.countByMovieId(movieId);
    }

    public double average(Long movieId) {
        Double average = ratings.averageScoreByMovieId(movieId);
        return average == null ? 0 : average;
    }

    public OptionalInt userScore(Long movieId, Long userId) {
        return ratings.findByMovieIdAndUserId(movieId, userId)
                .map(rating -> OptionalInt.of(rating.getScore()))
                .orElseGet(OptionalInt::empty);
    }

    public Map<Long, RatingSummary> summaries(List<Movie> movieList) {
        if (movieList.isEmpty()) {
            return Map.of();
        }

        List<Long> movieIds = movieList.stream().map(Movie::getId).toList();
        Map<Long, RatingSummary> summaries = new HashMap<>();
        for (Object[] row : ratings.summarizeByMovieIds(movieIds)) {
            summaries.put((Long) row[0], new RatingSummary((Double) row[1], (Long) row[2]));
        }
        return summaries;
    }

    @Transactional
    public void rate(Long movieId, String email, int score) {
        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("Choose a rating from 1 to 5 stars.");
        }

        Movie movie = movies.findById(movieId).orElseThrow();
        if (movie.getStatus() != com.cinemago.model.MovieStatus.NOW_SHOWING) {
            throw new IllegalArgumentException("Only movies that are now showing can be rated.");
        }
        User user = users.findByEmail(email).orElseThrow();
        if (ratings.findByMovieIdAndUserId(movieId, user.getId()).isPresent()) {
            throw new IllegalStateException("You have already rated this movie.");
        }

        MovieRating rating = new MovieRating();
        rating.setMovie(movie);
        rating.setUser(user);
        rating.setScore(score);
        ratings.save(rating);
    }

    public record RatingSummary(double average, long count) {
    }
}
