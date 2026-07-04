package com.example.TugasAlgo.controller;

import com.example.TugasAlgo.model.Booking;
import com.example.TugasAlgo.repository.BookingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class BilliardController {

    @Autowired
    private BookingRepository bookingRepository;

    private final Map<Integer, Integer> tablePrices = Map.of(1, 50000, 2, 50000, 3, 50000, 4, 50000);
    
    // List Sementara untuk Menyimpan Review Komentar (Simulasi Database Review)
    private static final List<Map<String, String>> reviews = new ArrayList<>();
    static {
        reviews.add(Map.of("name", "Andi Pratama", "comment", "Tempatnya bersih banget, stik biliar masih lurus semua! Mantap main di sini.", "rating", "⭐️⭐️⭐️⭐️⭐️"));
        reviews.add(Map.of("name", "Siti Rahma", "comment", "Meja VIP-nya nyaman, AC dingin. Pelayanan kasirnya ramah.", "rating", "⭐️⭐️⭐️⭐️⭐️"));
    }

    @GetMapping("/")
    public String index(Model model) {
        List<Booking> allBookings = bookingRepository.findAll();
        Map<Integer, String> tableStatus = new HashMap<>();
        tableStatus.put(1, "KOSONG");
        tableStatus.put(2, "KOSONG");
        tableStatus.put(3, "KOSONG");
        tableStatus.put(4, "KOSONG");

        LocalDateTime sekarang = LocalDateTime.now();
        for (Booking b : allBookings) {
            if ("APPROVED".equals(b.getStatus())) {
                LocalDateTime waktuMulai = b.getBookingTime();
                LocalDateTime waktuSelesai = waktuMulai.plusHours(b.getDuration());
                if (sekarang.isAfter(waktuMulai) && sekarang.isBefore(waktuSelesai)) {
                    tableStatus.put(b.getTableNumber(), "TERISI");
                }
            }
        }

        model.addAttribute("tableStatus", tableStatus);
        model.addAttribute("reviews", reviews); // Kirim data review ke HTML
        return "index";
    }

    // FITUR SIMPAN KOMENTAR BARU
    @PostMapping("/review/add")
    public String addReview(@RequestParam String reviewerName, @RequestParam String comment, @RequestParam String rating) {
        reviews.add(0, Map.of("name", reviewerName, "comment", comment, "rating", rating));
        return "redirect:/?tab=review";
    }

    @GetMapping("/book/form")
    public String bookingForm(@RequestParam int tableNum, Model model) {
        model.addAttribute("tableNum", tableNum);
        model.addAttribute("pricePerHour", tablePrices.get(tableNum));
        return "booking_form";
    }

    @PostMapping("/book/process")
    public String processBooking(@RequestParam String name, @RequestParam int table, 
                                 @RequestParam String time, @RequestParam int duration,
                                 @RequestParam String paymentMethod) {
        Booking b = new Booking();
        b.setCustomerName(name);
        b.setTableNumber(table);
        b.setBookingTime(LocalDateTime.parse(time));
        b.setDuration(duration);
        b.setStatus("PENDING (" + paymentMethod + ")");
        b.setPaymentStatus("BELUM BAYAR");
        
        bookingRepository.save(b);
        return "redirect:/?success";
    }
}