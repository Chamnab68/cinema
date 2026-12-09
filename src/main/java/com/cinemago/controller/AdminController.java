package com.cinemago.controller;

import com.cinemago.model.*;
import com.cinemago.repository.*;
import com.cinemago.service.BookingService;
import com.cinemago.service.MovieRatingService;
import com.cinemago.service.PosterStorageService;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final MovieRepository movies;
    private final CinemaRepository cinemas;
    private final ShowtimeRepository showtimes;
    private final BookingRepository bookings;
    private final UserRepository users;
    private final PosterStorageService posters;
    private final BookingService bookingService;
    private final MovieRatingService movieRatings;

    public AdminController(MovieRepository movies, CinemaRepository cinemas, ShowtimeRepository showtimes,
                           BookingRepository bookings, UserRepository users, PosterStorageService posters,
                           BookingService bookingService, MovieRatingService movieRatings) {
        this.movies = movies; this.cinemas = cinemas; this.showtimes = showtimes;
        this.bookings = bookings; this.users = users; this.posters = posters;
        this.bookingService = bookingService;
        this.movieRatings = movieRatings;
    }

    // ---------- Dashboard ----------
    @GetMapping
    public String dashboard(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            @RequestParam(required = false) Long cinemaId,
                            @RequestParam(required = false) String movieQuery, Model model) {
        model.addAttribute("movieCount", movies.count());
        model.addAttribute("cinemaCount", cinemas.count());
        model.addAttribute("showtimeCount", showtimes.count());
        model.addAttribute("userCount", users.count());
        model.addAttribute("bookingCount", bookings.count());
        model.addAttribute("revenue", bookings.revenue(BookingStatus.PAID));
        model.addAttribute("paid", bookings.countByStatus(BookingStatus.PAID));
        model.addAttribute("pending", bookings.countByStatus(BookingStatus.PENDING));
        model.addAttribute("cancelled", bookings.countByStatus(BookingStatus.CANCELLED));
        model.addAttribute("topMovies", bookings.topMovies(BookingStatus.PAID, PageRequest.of(0, 5)));
        model.addAttribute("recent", bookings.findTop6ByOrderByCreatedAtDesc());

        LocalDate selectedDate = date == null ? LocalDate.now() : date;
        List<Cinema> availableCinemas = cinemas.findAll();
        if (cinemaId != null && availableCinemas.stream().noneMatch(cinema -> cinema.getId().equals(cinemaId))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Unknown cinema branch");
        }

        LocalDateTime start = selectedDate.atStartOfDay();
        LocalDateTime end = selectedDate.plusDays(1).atStartOfDay();
        List<Showtime> dailyShowtimes = cinemaId == null
                ? showtimes.findByStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTime(start, end)
                : showtimes.findByCinemaIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTime(
                        cinemaId, start, end);

        String normalizedMovieQuery = movieQuery == null ? "" : movieQuery.trim();
        List<ShowtimeSeatOverview> seatOverviews = dailyShowtimes.stream()
                .map(showtime -> new ShowtimeSeatOverview(showtime, bookingService.takenSeats(showtime.getId())))
                .filter(overview -> overview.getBookedSeatCount() > 0)
                .filter(overview -> normalizedMovieQuery.isEmpty()
                        || overview.getShowtime().getMovie().getTitle().toLowerCase(java.util.Locale.ROOT)
                        .contains(normalizedMovieQuery.toLowerCase(java.util.Locale.ROOT)))
                .toList();
        model.addAttribute("cinemas", availableCinemas);
        model.addAttribute("seatOverviews", seatOverviews);
        model.addAttribute("seatRows", BookingService.ROWS);
        model.addAttribute("seatColumns", java.util.stream.IntStream.rangeClosed(1, BookingService.COLS)
                .boxed().toList());
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("selectedCinemaId", cinemaId);
        model.addAttribute("movieQuery", normalizedMovieQuery);
        return "admin/dashboard";
    }

    // ---------- Movies ----------
    @GetMapping("/movies")
    public String movieList(Model model) {
        List<Movie> movieList = movies.findAll();
        model.addAttribute("movies", movieList);
        model.addAttribute("ratings", movieRatings.summaries(movieList));
        return "admin/movies";
    }

    @GetMapping("/movies/new")
    public String movieNew(Model model) {
        model.addAttribute("movie", new Movie());
        model.addAttribute("statuses", MovieStatus.values());
        return "admin/movie-form";
    }

    @GetMapping("/movies/{id}/edit")
    public String movieEdit(@PathVariable Long id, Model model) {
        model.addAttribute("movie", movies.findById(id).orElseThrow());
        model.addAttribute("statuses", MovieStatus.values());
        return "admin/movie-form";
    }

    @PostMapping("/movies/save")
    public String movieSave(@ModelAttribute Movie movie,
                            @RequestParam(required = false) MultipartFile posterImage,
                            @RequestParam(defaultValue = "false") boolean scheduleAfterSave,
                            Model model, RedirectAttributes ra) throws java.io.IOException {
        if (posterImage != null && !posterImage.isEmpty()) {
            try {
                movie.setPosterUrl(posters.store(posterImage));
            } catch (IllegalArgumentException ex) {
                model.addAttribute("statuses", MovieStatus.values());
                model.addAttribute("error", ex.getMessage());
                return "admin/movie-form";
            }
        }
        Movie savedMovie = movies.save(movie);
        ra.addFlashAttribute("success", "Movie saved");
        if (scheduleAfterSave) {
            return "redirect:/admin/showtimes/new?movieId=" + savedMovie.getId();
        }
        return "redirect:/admin/movies";
    }

    @PostMapping("/movies/{id}/delete")
    public String movieDelete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            movies.deleteById(id);
            ra.addFlashAttribute("msg", "Movie deleted");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Cannot delete: this movie still has showtimes/bookings");
        }
        return "redirect:/admin/movies";
    }

    // ---------- Cinemas ----------
    @GetMapping("/cinemas")
    public String cinemaList(Model model) {
        model.addAttribute("cinemas", cinemas.findAll());
        return "admin/cinemas";
    }

    @GetMapping("/cinemas/new")
    public String cinemaNew(Model model) {
        model.addAttribute("cinema", new Cinema());
        return "admin/cinema-form";
    }

    @GetMapping("/cinemas/{id}/edit")
    public String cinemaEdit(@PathVariable Long id, Model model) {
        model.addAttribute("cinema", cinemas.findById(id).orElseThrow());
        return "admin/cinema-form";
    }

    @PostMapping("/cinemas/save")
    public String cinemaSave(@ModelAttribute Cinema cinema, RedirectAttributes ra) {
        cinemas.save(cinema);
        ra.addFlashAttribute("msg", "Cinema saved");
        return "redirect:/admin/cinemas";
    }

    @PostMapping("/cinemas/{id}/delete")
    public String cinemaDelete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            cinemas.deleteById(id);
            ra.addFlashAttribute("msg", "Cinema deleted");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Cannot delete: this cinema still has showtimes");
        }
        return "redirect:/admin/cinemas";
    }

    // ---------- Showtimes ----------
    @GetMapping("/showtimes")
    public String showtimeList(@RequestParam(required = false) Long movieId, Model model) {
        List<Movie> movieList = movies.findAll();
        if (movieId != null && movieList.stream().noneMatch(movie -> movie.getId().equals(movieId))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND, "Movie not found");
        }
        model.addAttribute("showtimes", movieId == null
                ? showtimes.findAllByOrderByStartTimeDesc()
                : showtimes.findByMovieIdOrderByStartTimeDesc(movieId));
        model.addAttribute("movies", movieList);
        model.addAttribute("selectedMovieId", movieId);
        return "admin/showtimes";
    }

    private void showtimeLookups(Model model) {
        model.addAttribute("movies", movies.findAll());
        model.addAttribute("cinemas", cinemas.findAll());
    }

    @GetMapping("/showtimes/new")
    public String showtimeNew(@RequestParam(required = false) Long movieId, Model model) {
        Showtime showtime = new Showtime();
        if (movieId != null) {
            showtime.setMovie(movies.findById(movieId).orElseThrow());
        }
        model.addAttribute("showtime", showtime);
        showtimeLookups(model);
        return "admin/showtime-form";
    }

    @GetMapping("/showtimes/{id}/edit")
    public String showtimeEdit(@PathVariable Long id, Model model) {
        model.addAttribute("showtime", showtimes.findById(id).orElseThrow());
        showtimeLookups(model);
        return "admin/showtime-form";
    }

    @PostMapping("/showtimes/save")
    public String showtimeSave(@RequestParam(required = false) Long id,
                               @RequestParam Long movieId, @RequestParam Long cinemaId,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
                               @RequestParam java.math.BigDecimal price,
                               @RequestParam String screen, @RequestParam String format,
                               RedirectAttributes ra) {
        Showtime s = id == null ? new Showtime() : showtimes.findById(id).orElseThrow();
        s.setMovie(movies.findById(movieId).orElseThrow());
        s.setCinema(cinemas.findById(cinemaId).orElseThrow());
        s.setStartTime(startTime); s.setPrice(price); s.setScreen(screen); s.setFormat(format);
        showtimes.save(s);
        ra.addFlashAttribute("msg", "Showtime saved");
        return "redirect:/admin/showtimes";
    }

    @PostMapping("/showtimes/{id}/delete")
    public String showtimeDelete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            showtimes.deleteById(id);
            ra.addFlashAttribute("msg", "Showtime deleted");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Cannot delete: this showtime has bookings");
        }
        return "redirect:/admin/showtimes";
    }

    // ---------- Bookings ----------
    @GetMapping("/bookings")
    public String bookingList(Model model) {
        model.addAttribute("bookings", bookings.findAllByOrderByCreatedAtDesc());
        return "admin/bookings";
    }

    @PostMapping("/bookings/{id}/status")
    public String bookingStatus(@PathVariable Long id, @RequestParam BookingStatus status, RedirectAttributes ra) {
        Booking b = bookings.findById(id).orElseThrow();
        b.setStatus(status);
        bookings.save(b);
        ra.addFlashAttribute("msg", "Booking " + b.getCode() + " set to " + status);
        return "redirect:/admin/bookings";
    }

    // ---------- Users ----------
    @GetMapping("/users")
    public String userList(Model model) {
        model.addAttribute("users", users.findAll());
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String userToggle(@PathVariable Long id, Principal me, RedirectAttributes ra) {
        User u = users.findById(id).orElseThrow();
        if (u.getEmail().equals(me.getName())) {
            ra.addFlashAttribute("error", "You cannot disable your own account");
        } else {
            u.setEnabled(!u.isEnabled());
            users.save(u);
            ra.addFlashAttribute("msg", "User updated");
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/role")
    public String userRole(@PathVariable Long id, @RequestParam String role, Principal me, RedirectAttributes ra) {
        User u = users.findById(id).orElseThrow();
        if (u.getEmail().equals(me.getName())) {
            ra.addFlashAttribute("error", "You cannot change your own role");
        } else {
            u.setRole("ADMIN".equals(role) ? "ADMIN" : "USER");
            users.save(u);
            ra.addFlashAttribute("msg", "Role updated");
        }
        return "redirect:/admin/users";
    }
}
