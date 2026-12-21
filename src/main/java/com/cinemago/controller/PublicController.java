package com.cinemago.controller;

import com.cinemago.model.*;
import com.cinemago.repository.*;
import com.cinemago.service.MovieRatingService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Controller
public class PublicController {
    private final MovieRepository movies;
    private final ShowtimeRepository showtimes;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final MovieRatingService movieRatings;

    public PublicController(MovieRepository movies, ShowtimeRepository showtimes, UserRepository users,
                            PasswordEncoder encoder, MovieRatingService movieRatings) {
        this.movies = movies; this.showtimes = showtimes; this.users = users; this.encoder = encoder;
        this.movieRatings = movieRatings;
    }

    @GetMapping("/")
    public String home(Model model) {
        List<Movie> nowShowing = movies.findByStatus(MovieStatus.NOW_SHOWING);
        List<Movie> comingSoon = movies.findByStatus(MovieStatus.COMING_SOON);
        model.addAttribute("nowShowing", nowShowing);
        model.addAttribute("comingSoon", comingSoon);
        model.addAttribute("ratings", movieRatings.summaries(
                java.util.stream.Stream.concat(nowShowing.stream(), comingSoon.stream()).toList()));
        return "index";
    }

    @GetMapping("/movies")
    public String list(@RequestParam(required = false) String q, Model model) {
        List<Movie> list = (q == null || q.isBlank()) ? movies.findAll() : movies.findByTitleContainingIgnoreCase(q);
        model.addAttribute("movies", list);
        model.addAttribute("ratings", movieRatings.summaries(list));
        model.addAttribute("q", q);
        return "movies";
    }

    @GetMapping("/movies/{id}")
    public String detail(@PathVariable Long id, Principal principal, Model model) {
        Movie movie = movies.findById(id).orElseThrow();
        Map<LocalDate, List<Showtime>> byDate = new TreeMap<>();
        for (Showtime s : showtimes.findByMovieIdAndStartTimeAfterOrderByStartTime(id, LocalDateTime.now())) {
            byDate.computeIfAbsent(s.getStartTime().toLocalDate(), k -> new ArrayList<>()).add(s);
        }
        model.addAttribute("movie", movie);
        model.addAttribute("byDate", byDate);
        model.addAttribute("ratingAverage", movieRatings.average(id));
        model.addAttribute("ratingCount", movieRatings.count(id));
        java.util.OptionalInt userRating = principal == null ? java.util.OptionalInt.empty()
                : movieRatings.userScore(id, users.findByEmail(principal.getName()).orElseThrow().getId());
        model.addAttribute("hasRated", userRating.isPresent());
        model.addAttribute("userRating", userRating.isPresent() ? userRating.getAsInt() : null);
        return "movie-detail";
    }

    @PostMapping("/movies/{id}/rating")
    public String rateMovie(@PathVariable Long id, @RequestParam int score, Principal principal,
                            RedirectAttributes redirectAttributes) {
        try {
            movieRatings.rate(id, principal.getName(), score);
            redirectAttributes.addFlashAttribute("success", "Thanks for rating this movie!");
        } catch (IllegalArgumentException | IllegalStateException | DataIntegrityViolationException ex) {
            if (ex instanceof DataIntegrityViolationException) {
                redirectAttributes.addFlashAttribute("error", "You have already rated this movie.");
                return "redirect:/movies/" + id;
            }
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/movies/" + id;
    }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/register")
    public String registerForm() { return "register"; }

    @PostMapping("/register")
    public String register(@RequestParam String fullName, @RequestParam String email,
                           @RequestParam String password, RedirectAttributes ra) {
        if (users.existsByEmail(email)) {
            ra.addFlashAttribute("error", "Email already registered");
            return "redirect:/register";
        }
        User u = new User();
        u.setFullName(fullName); u.setEmail(email); u.setPassword(encoder.encode(password)); u.setRole("USER");
        users.save(u);
        ra.addFlashAttribute("success", "Account created. Please sign in.");
        return "redirect:/login";
    }
}
