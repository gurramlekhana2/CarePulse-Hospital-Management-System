package com.hospital.management.controller;

import com.hospital.management.model.*;
import com.hospital.management.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/patient")
public class PatientDashboardController {

    private final UserService userService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final PrescriptionService prescriptionService;
    private final BillingService billingService;

    public PatientDashboardController(UserService userService,
                                      DoctorService doctorService,
                                      AppointmentService appointmentService,
                                      PrescriptionService prescriptionService,
                                      BillingService billingService) {
        this.userService = userService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.prescriptionService = prescriptionService;
        this.billingService = billingService;
    }

    private User getPatientUser(HttpSession session) {
        User user = (User) session.getAttribute("currentUser");
        if (user == null || user.getRole() != Role.PATIENT) {
            return null;
        }
        return user;
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User patient = getPatientUser(session);
        if (patient == null) return "redirect:/login?role=patient";

        List<Appointment> appointments = appointmentService.getAppointmentsByPatient(patient);
        List<Prescription> prescriptions = prescriptionService.getPrescriptionsByPatient(patient);
        List<Invoice> invoices = billingService.getInvoicesByPatient(patient);
        Optional<PatientProfile> profileOpt = userService.getPatientProfile(patient);

        model.addAttribute("patient", patient);
        model.addAttribute("profile", profileOpt.orElse(new PatientProfile()));
        model.addAttribute("appointments", appointments);
        model.addAttribute("prescriptions", prescriptions);
        model.addAttribute("invoices", invoices);

        long upcomingCount = appointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.APPROVED || a.getStatus() == AppointmentStatus.PENDING)
                .count();
        long pendingBillsCount = invoices.stream()
                .filter(i -> "PENDING".equalsIgnoreCase(i.getPaymentStatus()))
                .count();

        model.addAttribute("upcomingCount", upcomingCount);
        model.addAttribute("prescriptionsCount", prescriptions.size());
        model.addAttribute("pendingBillsCount", pendingBillsCount);

        return "patient/dashboard";
    }

    @GetMapping("/book-appointment")
    public String bookAppointmentPage(HttpSession session, Model model) {
        User patient = getPatientUser(session);
        if (patient == null) return "redirect:/login?role=patient";

        model.addAttribute("patient", patient);
        model.addAttribute("doctors", doctorService.getAllActiveDoctors());
        return "patient/book-appointment";
    }

    @PostMapping("/book-appointment")
    public String handleBookAppointment(@RequestParam("doctorId") Long doctorId,
                                        @RequestParam("appointmentDate") String dateStr,
                                        @RequestParam("appointmentTime") String appointmentTime,
                                        @RequestParam("symptoms") String symptoms,
                                        HttpSession session,
                                        Model model) {
        User patient = getPatientUser(session);
        if (patient == null) return "redirect:/login?role=patient";

        Optional<Doctor> doctorOpt = doctorService.getDoctorById(doctorId);
        if (doctorOpt.isEmpty()) {
            model.addAttribute("errorMessage", "Selected doctor is not available.");
            return "patient/book-appointment";
        }

        LocalDate appDate = LocalDate.parse(dateStr);
        Appointment appointment = new Appointment(patient, doctorOpt.get(), appDate, appointmentTime, symptoms);
        appointmentService.bookAppointment(appointment);

        return "redirect:/patient/appointments?booked=true";
    }

    @GetMapping("/appointments")
    public String myAppointments(HttpSession session, Model model,
                                 @RequestParam(value = "booked", required = false) String booked) {
        User patient = getPatientUser(session);
        if (patient == null) return "redirect:/login?role=patient";

        model.addAttribute("patient", patient);
        model.addAttribute("appointments", appointmentService.getAppointmentsByPatient(patient));
        if (booked != null) {
            model.addAttribute("successMessage", "Your appointment request has been submitted successfully! Waiting for admin approval.");
        }
        return "patient/appointments";
    }

    @PostMapping("/appointments/cancel/{id}")
    public String cancelAppointment(@PathVariable("id") Long id, HttpSession session) {
        User patient = getPatientUser(session);
        if (patient == null) return "redirect:/login?role=patient";

        appointmentService.getAppointmentById(id).ifPresent(apt -> {
            if (apt.getPatient().getId().equals(patient.getId()) && apt.getStatus() == AppointmentStatus.PENDING) {
                appointmentService.updateStatus(id, AppointmentStatus.CANCELLED, "Cancelled by patient");
            }
        });
        return "redirect:/patient/appointments";
    }

    @GetMapping("/prescriptions")
    public String myPrescriptions(HttpSession session, Model model) {
        User patient = getPatientUser(session);
        if (patient == null) return "redirect:/login?role=patient";

        model.addAttribute("patient", patient);
        model.addAttribute("prescriptions", prescriptionService.getPrescriptionsByPatient(patient));
        return "patient/prescriptions";
    }

    @GetMapping("/bills")
    public String myBills(HttpSession session, Model model,
                          @RequestParam(value = "paid", required = false) String paid) {
        User patient = getPatientUser(session);
        if (patient == null) return "redirect:/login?role=patient";

        model.addAttribute("patient", patient);
        model.addAttribute("invoices", billingService.getInvoicesByPatient(patient));
        if (paid != null) {
            model.addAttribute("successMessage", "Payment processed successfully! Your receipt is updated.");
        }
        return "patient/bills";
    }

    @PostMapping("/bills/pay/{id}")
    public String payBill(@PathVariable("id") Long id,
                          @RequestParam(value = "paymentMethod", defaultValue = "Online Portal (Card/UPI)") String paymentMethod,
                          HttpSession session) {
        User patient = getPatientUser(session);
        if (patient == null) return "redirect:/login?role=patient";

        billingService.getInvoiceById(id).ifPresent(inv -> {
            if (inv.getPatient().getId().equals(patient.getId())) {
                billingService.markAsPaid(id, paymentMethod);
            }
        });
        return "redirect:/patient/bills?paid=true";
    }

    @GetMapping("/profile")
    public String myProfile(HttpSession session, Model model,
                            @RequestParam(value = "saved", required = false) String saved) {
        User patient = getPatientUser(session);
        if (patient == null) return "redirect:/login?role=patient";

        PatientProfile profile = userService.getPatientProfile(patient).orElse(new PatientProfile(patient, "", null, "", "", ""));
        model.addAttribute("patient", patient);
        model.addAttribute("profile", profile);
        if (saved != null) {
            model.addAttribute("successMessage", "Your medical profile has been updated successfully.");
        }
        return "patient/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@RequestParam("fullName") String fullName,
                                @RequestParam("phone") String phone,
                                @RequestParam("bloodGroup") String bloodGroup,
                                @RequestParam("gender") String gender,
                                @RequestParam("address") String address,
                                @RequestParam("emergencyContact") String emergencyContact,
                                @RequestParam(value = "allergies", required = false) String allergies,
                                @RequestParam(value = "existingConditions", required = false) String existingConditions,
                                HttpSession session) {
        User patient = getPatientUser(session);
        if (patient == null) return "redirect:/login?role=patient";

        patient.setFullName(fullName);
        patient.setPhone(phone);

        PatientProfile profile = userService.getPatientProfile(patient).orElse(new PatientProfile());
        profile.setUser(patient);
        profile.setBloodGroup(bloodGroup);
        profile.setGender(gender);
        profile.setAddress(address);
        profile.setEmergencyContact(emergencyContact);
        profile.setAllergies(allergies);
        profile.setExistingConditions(existingConditions);

        userService.savePatientProfile(profile);
        session.setAttribute("currentUser", patient);

        return "redirect:/patient/profile?saved=true";
    }
}
