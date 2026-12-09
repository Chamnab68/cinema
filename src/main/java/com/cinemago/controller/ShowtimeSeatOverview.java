package com.cinemago.controller;

import com.cinemago.model.Showtime;

import java.util.List;
import java.util.Set;

public class ShowtimeSeatOverview {
    private final Showtime showtime;
    private final Set<String> bookedSeats;

    public ShowtimeSeatOverview(Showtime showtime, Set<String> bookedSeats) {
        this.showtime = showtime;
        this.bookedSeats = Set.copyOf(bookedSeats);
    }

    public Showtime getShowtime() {
        return showtime;
    }

    public Set<String> getBookedSeats() {
        return bookedSeats;
    }

    public int getBookedSeatCount() {
        return bookedSeats.size();
    }

    public List<String> getBookedSeatLabels() {
        return bookedSeats.stream().sorted().toList();
    }
}
