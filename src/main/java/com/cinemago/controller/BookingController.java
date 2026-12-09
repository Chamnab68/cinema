package com.cinemago.controller;

import com.cinemago.model.*;
import com.cinemago.repository.*;
import com.cinemago.service.BookingService;
import com.cinemago.service.QrService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class BookingController {
    private final BookingService service;
    private final BookingRepository bookings;
    private final ShowtimeRepository showtimes;
    private final UserRepository users;
    private final QrService qr;

    public BookingController(BookingService service, BookingRepository bookings, ShowtimeRepository showtimes,
                             UserRepository users, QrService qr) {
        this.service = service; this.bookings = bookings; this.showtimes = showtimes; this.users = users; this.qr = qr;
    }

    private Booking owned(Long id, Principal p) {
        Booking b = bookings.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!b.getUser().getEmail().equals(p.getName())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return b;
    }

    @GetMapping("/showtimes/{id}/seats")
    public String seats(@PathVariable Long id, Model model) {
        model.addAttribute("showtime", showtimes.findById(id).orElseThrow());
        model.addAttribute("rows", BookingService.ROWS);
        model.addAttribute("cols", java.util.stream.IntStream.rangeClosed(1, BookingService.COLS).boxed().toList());
        model.addAttribute("taken", service.takenSeats(id));
        model.addAttribute("fee", BookingService.BOOKING_FEE);
        return "seats";
    }

    @PostMapping("/booking/create")
    public String create(@RequestParam Long showtimeId, @RequestParam String seats, Principal p, RedirectAttributes ra) {
        try {
            User u = users.findByEmail(p.getName()).orElseThrow();
            Booking b = service.create(u, showtimeId, seats);
            return "redirect:/booking/" + b.getId() + "/payment";
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/showtimes/" + showtimeId + "/seats";
        }
    }

    @GetMapping("/booking/{id}/payment")
    public String payment(@PathVariable Long id, Principal p, Model model) {
        model.addAttribute("booking", owned(id, p));
        model.addAttribute("fee", BookingService.BOOKING_FEE);
        return "payment";
    }

    @PostMapping("/booking/{id}/pay")
    public String pay(@PathVariable Long id, @RequestParam String method, Principal p) {
        Booking b = owned(id, p);
        if ("CARD".equals(method)) {
            service.markPaid(b, "Credit card");
            return "redirect:/booking/" + id + "/ticket";
        }
        b.setPaymentMethod(method);
        bookings.save(b);
        return "redirect:/booking/" + id + "/scan";
    }

    @GetMapping("/booking/{id}/scan")
    public String scan(@PathVariable Long id, Principal p, Model model) {
        Booking b = owned(id, p);
        model.addAttribute("booking", b);
        model.addAttribute("qr", qr.dataUri("KHQR|CINEMAGO CO., LTD|" + b.getCode() + "|USD " + b.getTotal() + "|" + b.getPaymentMethod(), 260));
        model.addAttribute("khr", b.getTotal().multiply(new java.math.BigDecimal("4000")).setScale(0, java.math.RoundingMode.HALF_UP));
        return "scan";
    }

    /** Demo confirmation. In production, confirm via a bank webhook (e.g. ABA PayWay / Bakong). */
    @PostMapping("/booking/{id}/confirm")
    public String confirm(@PathVariable Long id, Principal p) {
        Booking b = owned(id, p);
        service.markPaid(b, b.getPaymentMethod() == null ? "KHQR" : b.getPaymentMethod());
        return "redirect:/booking/" + id + "/ticket";
    }

    @PostMapping("/booking/{id}/cancel")
    public String cancel(@PathVariable Long id, Principal p, RedirectAttributes ra) {
        service.cancel(owned(id, p));
        ra.addFlashAttribute("msg", "Booking cancelled");
        return "redirect:/my-tickets";
    }

    @GetMapping("/booking/{id}/ticket")
    public String ticket(@PathVariable Long id, Principal p, Model model) {
        Booking b = owned(id, p);
        if (b.getStatus() != BookingStatus.PAID) return "redirect:/booking/" + id + "/payment";
        model.addAttribute("booking", b);
        model.addAttribute("qr", qr.dataUri(b.getCode(), 220));
        return "ticket";
    }

    @GetMapping("/my-tickets")
    public String myTickets(Principal p, Model model) {
        User u = users.findByEmail(p.getName()).orElseThrow();
        model.addAttribute("bookings", bookings.findByUserIdOrderByCreatedAtDesc(u.getId()));
        return "my-tickets";
    }
}
