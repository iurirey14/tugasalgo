package com.example.TugasAlgo.controller;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class BilliardController {

    private final com.example.TugasAlgo.repository.BookingRepository bookingRepository;

    public BilliardController(com.example.TugasAlgo.repository.BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    private final Map<Integer, Integer> tablePrices = Map.of(
        1, 50000, 
        2, 50000, 
        3, 75000, 
        4, 50000
    );

    // List pesanan makanan & minuman disimpan di memory secara dinamis
    private static final List<Map<String, Object>> foodOrders = new ArrayList<>();
    static {
        // Data pesanan contoh awal agar halaman admin tidak kosong saat pertama run
        Map<String, Object> order1 = new HashMap<>();
        order1.put("id", 1001L);
        order1.put("customerName", "Andi Pratama");
        order1.put("tableNumber", 2);
        order1.put("items", "2x Es Kopi Susu CueMaster, 1x French Fries Gold");
        order1.put("totalPrice", 45000);
        order1.put("status", "DIPROSES");
        order1.put("time", LocalDateTime.now().minusMinutes(10));
        foodOrders.add(order1);
    }

    private static final Map<Long, String> dynamicPaymentStatus = new HashMap<>();

    // 1. HALAMAN UTAMA (TAMPILAN MEJA DAN CAFE MENU)
    @GetMapping("/")
    public String index(Model model) {
        List<com.example.TugasAlgo.model.Booking> dbBookings = new ArrayList<>();
        try {
            Iterable<?> data = bookingRepository.findAll();
            if (data != null) {
                for (Object obj : data) {
                    if (obj instanceof com.example.TugasAlgo.model.Booking) {
                        dbBookings.add((com.example.TugasAlgo.model.Booking) obj);
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Gagal load data index: " + e.getMessage());
        }
        model.addAttribute("bookings", dbBookings);

        Map<Integer, String> tableStatus = new HashMap<>();
        tableStatus.put(1, "KOSONG");
        tableStatus.put(2, "KOSONG");
        tableStatus.put(3, "KOSONG");
        tableStatus.put(4, "KOSONG");

        for (com.example.TugasAlgo.model.Booking b : dbBookings) {
            if ("APPROVED".equals(b.getStatus()) && tableStatus.containsKey(b.getTableNumber())) {
                tableStatus.put(b.getTableNumber(), "TERISI");
            }
        }

        model.addAttribute("tableStatus", tableStatus);
        model.addAttribute("foodOrders", foodOrders); // Mengirim list order makanan ke UI jika dibutuhkan
        return "index";
    }

    // NEW FEATURE: PROSES SUBMIT PESANAN MAKANAN BARU DARI PELANGGAN
    @PostMapping("/order/food")
    public String placeFoodOrder(@RequestParam("customerName") String customerName,
                                 @RequestParam("tableNumber") int tableNumber,
                                 @RequestParam("itemsOrdered") String itemsOrdered,
                                 @RequestParam("totalPrice") int totalPrice) {
        try {
            Map<String, Object> newOrder = new HashMap<>();
            newOrder.put("id", System.currentTimeMillis());
            newOrder.put("customerName", customerName);
            newOrder.put("tableNumber", tableNumber);
            newOrder.put("items", itemsOrdered);
            newOrder.put("totalPrice", totalPrice);
            newOrder.put("status", "DIPROSES");
            newOrder.put("time", LocalDateTime.now());
            
            foodOrders.add(newOrder);
        } catch (Exception e) {
            System.out.println("Gagal menambahkan pesanan makanan: " + e.getMessage());
        }
        return "redirect:/?orderSuccess=true"; // Beri parameter sukses untuk notifikasi UI
    }

    // 2. FORM RESERVASI
    @GetMapping("/book/form")
    public String showBookingForm(@RequestParam("tableNum") int tableNum, Model model) {
        model.addAttribute("tableNum", tableNum);
        model.addAttribute("pricePerHour", tablePrices.getOrDefault(tableNum, 50000));
        return "booking_form";
    }

    // 3. PROSES SIMPAN RESERVASI
    @PostMapping("/book/process")
    public String saveBooking(@RequestParam("name") String name, 
                              @RequestParam("table") int table, 
                              @RequestParam("time") String time, 
                              @RequestParam("duration") int duration) {
        try {
            com.example.TugasAlgo.model.Booking b = new com.example.TugasAlgo.model.Booking();
            b.setCustomerName(name);
            b.setTableNumber(table);
            b.setBookingTime(LocalDateTime.parse(time));
            b.setDuration(duration);
            b.setStatus("PENDING");
            bookingRepository.save(b);
        } catch (Exception e) {
            System.out.println("Gagal save booking: " + e.getMessage());
        }
        return "redirect:/";
    }

    // 4. DASHBOARD ADMIN
    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {
        List<Map<String, Object>> mappedBookings = new ArrayList<>();
        try {
            Iterable<?> data = bookingRepository.findAll();
            if (data != null) {
                for (Object obj : data) {
                    if (obj instanceof com.example.TugasAlgo.model.Booking) {
                        com.example.TugasAlgo.model.Booking b = (com.example.TugasAlgo.model.Booking) obj;
                        
                        Map<String, Object> map = new HashMap<>();
                        map.put("id", b.getId());
                        map.put("customerName", b.getCustomerName());
                        map.put("tableNumber", b.getTableNumber());
                        map.put("bookingTime", b.getBookingTime());
                        map.put("duration", b.getDuration());
                        map.put("status", b.getStatus());
                        
                        String infoWaktuString = b.getBookingTime() != null ? b.getBookingTime().toString() : "00:00";
                        map.put("infoWaktu", infoWaktuString);
                        
                        String pStatus = dynamicPaymentStatus.getOrDefault(b.getId(), "BELUM BAYAR");
                        map.put("paymentStatus", pStatus);
                        
                        mappedBookings.add(map);
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Gagal load dashboard admin: " + e.getMessage());
        }
        model.addAttribute("bookings", mappedBookings);
        model.addAttribute("foodOrders", foodOrders); // Kirim data pesanan makanan ke dashboard admin
        return "admin_dashboard";
    }

    // 5. APPROVE BOOKING OLEH ADMIN
    @GetMapping("/admin/approve/{id}")
    public String approve(@PathVariable("id") Long id) {
        try {
            bookingRepository.findById(id).ifPresent(obj -> {
                if (obj instanceof com.example.TugasAlgo.model.Booking) {
                    com.example.TugasAlgo.model.Booking booking = (com.example.TugasAlgo.model.Booking) obj;
                    booking.setStatus("APPROVED");
                    bookingRepository.save(booking);
                }
            });
        } catch (Exception e) {
            System.out.println("Gagal approve booking: " + e.getMessage());
        }
        return "redirect:/admin/dashboard";
    }

    // 6. TOGGLE PAYMENT STATUS
    @GetMapping("/admin/toggle-pay/{id}")
    public String togglePay(@PathVariable("id") Long id) {
        try {
            String current = dynamicPaymentStatus.getOrDefault(id, "BELUM BAYAR");
            if ("LUNAS".equals(current)) {
                dynamicPaymentStatus.put(id, "BELUM BAYAR");
            } else {
                dynamicPaymentStatus.put(id, "LUNAS");
            }
        } catch (Exception e) {
            System.out.println("Gagal toggle payment status: " + e.getMessage());
        }
        return "redirect:/admin/dashboard";
    }

    // NEW FEATURE: SELESAIKAN PESANAN MAKANAN OLEH ADMIN/KASIR
    @GetMapping("/admin/complete-order/{id}")
    public String completeFoodOrder(@PathVariable("id") Long id) {
        try {
            for (Map<String, Object> order : foodOrders) {
                if (order.get("id").equals(id)) {
                    order.put("status", "SELESAI");
                    break;
                }
            }
        } catch (Exception e) {
            System.out.println("Gagal update status pesanan makanan: " + e.getMessage());
        }
        return "redirect:/admin/dashboard";
    }
}
