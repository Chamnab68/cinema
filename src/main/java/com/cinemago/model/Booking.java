package com.cinemago.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true)
    private String code;
    @ManyToOne(optional = false)
    private User user;
    @ManyToOne(optional = false)
    private Showtime showtime;
    /** e.g. "C1,C2,C3" */
    private String seats;
    private BigDecimal total;
    private String paymentMethod;
    @Enumerated(EnumType.STRING)
    private BookingStatus status = BookingStatus.PENDING;
    private LocalDateTime createdAt = LocalDateTime.now();

    public int getSeatCount() {
        return seats == null || seats.isBlank() ? 0 : seats.split(",").length;
    }
}
