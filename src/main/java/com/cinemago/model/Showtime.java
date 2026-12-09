package com.cinemago.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor
public class Showtime {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Movie movie;
    @ManyToOne(optional = false)
    private Cinema cinema;
    private LocalDateTime startTime;
    private BigDecimal price = new BigDecimal("12.99");
    private String screen = "Studio 1";
    private String format = "Regular 2D";
}
