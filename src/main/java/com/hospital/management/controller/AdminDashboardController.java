package com.hospital.management.controller;

import com.hospital.management.model.*;
import com.hospital.management.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    private final UserService userService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final BillingService billingService;
    private final PrescriptionService prescriptionService;

    public AdminDashboardController(UserService userService,
                                    DoctorService doctorService,
                                    AppointmentService appointmentService,
                                    BillingService billingService,
                                    PrescriptionService prescriptionService) {
        this.userService = userService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.billingService = billingService;
        this.prescriptionService = prescriptionService;
    }

    private User getAdminUser(HttpSession session) {
        User user = (User) session.getAttribute("currentUser");
        if (user == null || user.getRole() != Role.ADMIN) {
            return null;
        }
        return user;
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User admin = getAdminUser(session);
        if (admin == null) {
            return "redirect:/login?role=admin";
        }

        model.addAttribute("admin", admin);
        model.addAttribute("totalPatients", userService.countPatients());
        model.addAttribute("totalDoctors", doctorService.countActiveDoctors());
        model.addAttribute("pendingAppointments", appointmentService.countPendingAppointments());
        model.addAttribute("todayAppointments", appointmentService.countTodayAppointments());
        model.addAttribute("totalRevenue", billingService.getTotalPaidRevenue());
        model.addAttribute("pendingRevenue", billingService.getTotalPendingRevenue());
        
        // Recent appointments
        model.addAttribute("recentAppointments", appointmentService.getAllAppointments());
        model.addAttribute("doctors", doctorService.getAllActiveDoctors());
        return "admin/dashboard";
    }

    @GetMapping("/doctors")
    public String doctorsList(HttpSession session, Model model) {
        User admin = getAdminUser(session);
        if (admin == null) return "redirect:/login?role=admin";

        model.addAttribute("admin", admin);
        model.addAttribute("doctors", doctorService.getAllDoctors());
        return "admin/doctors";
    }

    @PostMapping("/doctors/add")
    public String addDoctor(@RequestParam("name") String name,
                            @RequestParam("specialization") String specialization,
                            @RequestParam("department") String department,
                            @RequestParam("email") String email,
                            @RequestParam("phone") String phone,
                            @RequestParam("qualification") String qualification,
                            @RequestParam("experienceYears") int experienceYears,
                            @RequestParam("consultationFee") double consultationFee,
                            @RequestParam("availableDays") String availableDays,
                            @RequestParam("availableTime") String availableTime,
                            HttpSession session) {
        if (getAdminUser(session) == null) return "redirect:/login?role=admin";

        Doctor doc = new Doctor(name, specialization, department, email, phone, qualification, experienceYears, consultationFee, availableDays, availableTime);
        doctorService.saveDoctor(doc);
        return "redirect:/admin/doctors?success=added";
    }

    @PostMapping("/doctors/toggle/{id}")
    public String toggleDoctorStatus(@PathVariable("id") Long id, HttpSession session) {
        if (getAdminUser(session) == null) return "redirect:/login?role=admin";

        doctorService.getDoctorById(id).ifPresent(doc -> {
            doc.setActive(!doc.isActive());
            doctorService.saveDoctor(doc);
        });
        return "redirect:/admin/doctors";
    }

    @GetMapping("/patients")
    public String patientsList(HttpSession session, Model model) {
        User admin = getAdminUser(session);
        if (admin == null) return "redirect:/login?role=admin";

        model.addAttribute("admin", admin);
        model.addAttribute("patients", userService.getAllPatients());
        return "admin/patients";
    }

    @GetMapping("/appointments")
    public String appointmentsList(HttpSession session, Model model) {
        User admin = getAdminUser(session);
        if (admin == null) return "redirect:/login?role=admin";

        model.addAttribute("admin", admin);
        model.addAttribute("appointments", appointmentService.getAllAppointments());
        return "admin/appointments";
    }

    @PostMapping("/appointments/update-status")
    public String updateAppointmentStatus(@RequestParam("appointmentId") Long appointmentId,
                                          @RequestParam("status") String statusStr,
                                          @RequestParam(value = "doctorNotes", required = false) String doctorNotes,
                                          HttpSession session) {
        if (getAdminUser(session) == null) return "redirect:/login?role=admin";

        try {
            AppointmentStatus status = AppointmentStatus.valueOf(statusStr.toUpperCase());
            appointmentService.updateStatus(appointmentId, status, doctorNotes);
        } catch (Exception ignored) {}

        return "redirect:/admin/appointments";
    }

    @GetMapping("/billing")
    public String billingList(HttpSession session, Model model) {
        User admin = getAdminUser(session);
        if (admin == null) return "redirect:/login?role=admin";

        model.addAttribute("admin", admin);
        model.addAttribute("invoices", billingService.getAllInvoices());
        model.addAttribute("totalPaid", billingService.getTotalPaidRevenue());
        model.addAttribute("totalPending", billingService.getTotalPendingRevenue());
        return "admin/billing";
    }

    @PostMapping("/billing/mark-paid")
    public String markBillingPaid(@RequestParam("invoiceId") Long invoiceId,
                                  @RequestParam(value = "paymentMethod", defaultValue = "Counter Cash") String paymentMethod,
                                  HttpSession session) {
        if (getAdminUser(session) == null) return "redirect:/login?role=admin";

        billingService.markAsPaid(invoiceId, paymentMethod);
        return "redirect:/admin/billing?success=paid";
    }

    @PostMapping("/prescriptions/add")
    public String addPrescription(@RequestParam("appointmentId") Long appointmentId,
                                  @RequestParam("diagnosis") String diagnosis,
                                  @RequestParam("medicines") String medicines,
                                  @RequestParam("instructions") String instructions,
                                  HttpSession session) {
        if (getAdminUser(session) == null) return "redirect:/login?role=admin";

        Optional<Appointment> aptOpt = appointmentService.getAppointmentById(appointmentId);
        if (aptOpt.isPresent()) {
            Appointment apt = aptOpt.get();
            Prescription p = new Prescription(apt.getPatient(), apt.getDoctor(), apt, diagnosis, medicines, instructions);
            prescriptionService.savePrescription(p);
            // also mark appointment completed
            appointmentService.updateStatus(appointmentId, AppointmentStatus.COMPLETED, "Prescription issued: " + diagnosis);
        }
        return "redirect:/admin/appointments";
    }
}
