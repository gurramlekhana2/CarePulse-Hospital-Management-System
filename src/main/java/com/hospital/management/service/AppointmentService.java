package com.hospital.management.service;

import com.hospital.management.model.Appointment;
import com.hospital.management.model.AppointmentStatus;
import com.hospital.management.model.Invoice;
import com.hospital.management.model.User;
import com.hospital.management.repository.AppointmentRepository;
import com.hospital.management.repository.InvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final InvoiceRepository invoiceRepository;

    public AppointmentService(AppointmentRepository appointmentRepository, InvoiceRepository invoiceRepository) {
        this.appointmentRepository = appointmentRepository;
        this.invoiceRepository = invoiceRepository;
    }

    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAllByOrderByAppointmentDateDescAppointmentTimeDesc();
    }

    public List<Appointment> getAppointmentsByPatient(User patient) {
        return appointmentRepository.findByPatientOrderByAppointmentDateDescAppointmentTimeDesc(patient);
    }

    public Optional<Appointment> getAppointmentById(Long id) {
        return appointmentRepository.findById(id);
    }

    @Transactional
    public Appointment bookAppointment(Appointment appointment) {
        appointment.setStatus(AppointmentStatus.PENDING);
        Appointment saved = appointmentRepository.save(appointment);

        // Auto-generate invoice with doctor's consultation fee
        Invoice invoice = new Invoice(
                saved.getPatient(),
                saved,
                saved.getDoctor().getConsultationFee(),
                "PENDING",
                "Unpaid",
                "Consultation with Dr. " + saved.getDoctor().getName() + " (" + saved.getDoctor().getSpecialization() + ")"
        );
        invoiceRepository.save(invoice);

        return saved;
    }

    @Transactional
    public void updateStatus(Long appointmentId, AppointmentStatus status, String doctorNotes) {
        appointmentRepository.findById(appointmentId).ifPresent(apt -> {
            apt.setStatus(status);
            if (doctorNotes != null && !doctorNotes.isBlank()) {
                apt.setDoctorNotes(doctorNotes);
            }
            appointmentRepository.save(apt);
        });
    }

    public long countPendingAppointments() {
        return appointmentRepository.countByStatus(AppointmentStatus.PENDING);
    }

    public long countTodayAppointments() {
        return appointmentRepository.countByAppointmentDate(LocalDate.now());
    }

    public long countTotalAppointments() {
        return appointmentRepository.count();
    }
}
