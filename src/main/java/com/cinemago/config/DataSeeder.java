package com.cinemago.config;

import com.cinemago.model.*;
import com.cinemago.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** Seeds demo data on first run (when the users table is empty). */
@Component
public class DataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final MovieRepository movies;
    private final CinemaRepository cinemas;
    private final ShowtimeRepository showtimes;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository users, MovieRepository movies, CinemaRepository cinemas,
                      ShowtimeRepository showtimes, PasswordEncoder encoder) {
        this.users = users; this.movies = movies; this.cinemas = cinemas;
        this.showtimes = showtimes; this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;

        user("Administrator", "admin@cinemago.com", "admin123", "ADMIN");
        user("Sophea Chan", "user@cinemago.com", "user123", "USER");

        Movie m1 = movie("Final Destination: Bloodlines", "Horror & Mystery", 121, "17+", "Adam B. Stein", 9.2,
                "Kaitlyn Santa Juana, Teo Briones, Rya Kihlstedt, Richard Harmon, Owen Patrick Joyner",
                "Plagued by a violent recurring nightmare, college student Stefanie heads home to track down the one person who might be able to break the cycle and save her family from the grisly demise that inevitably awaits them all.",
                MovieStatus.NOW_SHOWING);
        Movie m2 = movie("Elio", "Animation", 98, "7+", "Madeline Sharafian", 8.1,
                "Yonas Kibreab, Zoe Saldana, Remy Edgerly", "A space-obsessed boy is mistakenly beamed up to the Communiverse.", MovieStatus.NOW_SHOWING);
        Movie m3 = movie("Mission: Impossible", "Action", 169, "13+", "Christopher McQuarrie", 8.4,
                "Tom Cruise, Hayley Atwell, Ving Rhames", "Ethan Hunt and his team race against time to stop a global threat.", MovieStatus.NOW_SHOWING);
        movie("28 Years Later", "Horror", 115, "17+", "Danny Boyle", 0.0, "Aaron Taylor-Johnson, Jodie Comer",
                "A new chapter in the infected saga.", MovieStatus.COMING_SOON);
        movie("F1: The Movie", "Action", 155, "13+", "Joseph Kosinski", 0.0, "Brad Pitt, Damson Idris",
                "A veteran driver returns to Formula 1.", MovieStatus.COMING_SOON);

        Cinema c1 = cinema("CINEMA XXI PLAZA INDONESIA", "Plaza Indonesia 6th Fl., Jl. M.H. Thamrin", "Jakarta");
        Cinema c2 = cinema("CGV GRAND INDONESIA", "Grand Indonesia, Jl. M.H. Thamrin", "Jakarta");
        Cinema c3 = cinema("CINÉPOLIS SENAYAN PARK", "Senayan Park Mall", "Jakarta");

        LocalTime[] times = {LocalTime.of(10, 45), LocalTime.of(13, 0), LocalTime.of(15, 45), LocalTime.of(18, 30), LocalTime.of(20, 0)};
        Movie[] ms = {m1, m2, m3};
        Cinema[] cs = {c1, c2, c3};
        for (int d = 0; d < 5; d++) {
            for (Movie m : ms) {
                for (int i = 0; i < times.length; i++) {
                    Showtime s = new Showtime();
                    s.setMovie(m);
                    s.setCinema(cs[(i + d) % cs.length]);
                    s.setStartTime(LocalDate.now().plusDays(d).atTime(times[i]));
                    s.setPrice(new BigDecimal("12.99"));
                    s.setScreen("Studio " + (i % 3 + 1));
                    showtimes.save(s);
                }
            }
        }
    }

    private void user(String name, String email, String pw, String role) {
        User u = new User();
        u.setFullName(name); u.setEmail(email); u.setPassword(encoder.encode(pw)); u.setRole(role);
        users.save(u);
    }

    private Movie movie(String title, String genre, int min, String age, String dir, double rating,
                        String cast, String overview, MovieStatus st) {
        Movie m = new Movie();
        m.setTitle(title); m.setGenre(genre); m.setDurationMinutes(min); m.setAgeRating(age);
        m.setDirector(dir); m.setRating(rating); m.setCastList(cast); m.setOverview(overview); m.setStatus(st);
        return movies.save(m);
    }

    private Cinema cinema(String name, String address, String city) {
        Cinema c = new Cinema();
        c.setName(name); c.setAddress(address); c.setCity(city);
        return cinemas.save(c);
    }
}
