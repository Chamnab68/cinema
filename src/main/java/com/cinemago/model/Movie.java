package com.cinemago.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter @Setter @NoArgsConstructor
public class Movie {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String title;
    private String genre;
    private Integer durationMinutes;
    private String ageRating;
    private String director;
    private Double rating;
    private String posterUrl;
    private String trailerUrl;
    /** comma separated names */
    private String castList;
    @Column(length = 2000)
    private String overview;
    @Enumerated(EnumType.STRING)
    private MovieStatus status = MovieStatus.NOW_SHOWING;

    public String getDurationText() {
        if (durationMinutes == null) return "";
        return (durationMinutes / 60) + "h " + (durationMinutes % 60) + "m";
    }
    public String[] getCastArray() {
        return (castList == null || castList.isBlank()) ? new String[0] : castList.split("\\s*,\\s*");
    }
}
