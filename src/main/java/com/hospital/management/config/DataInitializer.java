package com.hospital.management.config;

import com.hospital.management.model.*;
import com.hospital.management.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final InvoiceRepository invoiceRepository;

    public DataInitializer(UserRepository userRepository,
                           PatientProfileRepository patientProfileRepository,
                           DoctorRepository doctorRepository,
                           AppointmentRepository appointmentRepository,
                           PrescriptionRepository prescriptionRepository,
                           InvoiceRepository invoiceRepository) {
        this.userRepository = userRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return; // Data already initialized
        }

        // 1. Create Admin Account
        User admin = new User("admin", "admin123", "Dr. Alexander Clark (Medical Director)", "admin@hospitalcare.org", "+1 555-0199", Role.ADMIN);
        userRepository.save(admin);

        // 2. Create Patient Accounts & Profiles
        User patient1 = new User("john_doe", "patient123", "Johnathan Doe", "john.doe@example.com", "+1 555-0142", Role.PATIENT);
        userRepository.save(patient1);
        PatientProfile p1Profile = new PatientProfile(patient1, "O+", LocalDate.of(1990, 5, 14), "Male", "742 Evergreen Terrace, Springfield", "+1 555-0988");
        p1Profile.setAllergies("Penicillin");
        p1Profile.setExistingConditions("Mild Hypertension");
        patientProfileRepository.save(p1Profile);

        User patient2 = new User("sarah_smith", "patient123", "Sarah Smith", "sarah.smith@example.com", "+1 555-0188", Role.PATIENT);
        userRepository.save(patient2);
        PatientProfile p2Profile = new PatientProfile(patient2, "A+", LocalDate.of(1995, 8, 22), "Female", "124 Baker Street, West End", "+1 555-0777");
        p2Profile.setAllergies("None");
        p2Profile.setExistingConditions("Asthma");
        patientProfileRepository.save(p2Profile);

        User patient3 = new User("emma_watson", "patient123", "Emma Watson", "emma.w@example.com", "+1 555-0165", Role.PATIENT);
        userRepository.save(patient3);
        PatientProfile p3Profile = new PatientProfile(patient3, "B-", LocalDate.of(1988, 11, 3), "Female", "58 Sunset Boulevard, Bay Area", "+1 555-0333");
        p3Profile.setAllergies("Sulfa drugs");
        p3Profile.setExistingConditions("None");
        patientProfileRepository.save(p3Profile);

        // 3. Create Doctors
        Doctor d1 = new Doctor("Dr. Robert Chen", "Cardiologist", "Cardiology", "r.chen@hospitalcare.org", "+1 555-0201", "MD, FACC", 15, 150.0, "Monday - Friday", "09:00 AM - 01:00 PM");
        Doctor d2 = new Doctor("Dr. Elena Rostova", "Neurologist", "Neurology", "e.rostova@hospitalcare.org", "+1 555-0202", "MD, PhD", 12, 180.0, "Tuesday - Saturday", "10:00 AM - 03:00 PM");
        Doctor d3 = new Doctor("Dr. Marcus Vance", "Pediatrician", "Pediatrics", "m.vance@hospitalcare.org", "+1 555-0203", "MD, FAAP", 10, 120.0, "Monday - Thursday", "08:30 AM - 02:00 PM");
        Doctor d4 = new Doctor("Dr. Priya Sharma", "Orthopedic Surgeon", "Orthopedics", "p.sharma@hospitalcare.org", "+1 555-0204", "MS (Ortho), Fellowship Spine", 14, 160.0, "Monday - Friday", "11:00 AM - 04:00 PM");
        Doctor d5 = new Doctor("Dr. James Wilson", "Dermatologist", "Dermatology", "j.wilson@hospitalcare.org", "+1 555-0205", "MD, Board Certified", 8, 130.0, "Wednesday - Saturday", "09:00 AM - 02:00 PM");
        Doctor d6 = new Doctor("Dr. Aisha Patel", "General Physician", "General Medicine", "a.patel@hospitalcare.org", "+1 555-0206", "MBBS, MD (Internal Med)", 16, 100.0, "Monday - Saturday", "08:00 AM - 01:00 PM");

        doctorRepository.save(d1);
        doctorRepository.save(d2);
        doctorRepository.save(d3);
        doctorRepository.save(d4);
        doctorRepository.save(d5);
        doctorRepository.save(d6);

        // 4. Create Appointments
        Appointment a1 = new Appointment(patient1, d1, LocalDate.now().plusDays(1), "10:00 AM", "Chest tightness during cardio workout, occasional shortness of breath.");
        a1.setStatus(AppointmentStatus.APPROVED);
        a1.setDoctorNotes("Scheduled for ECG and Stress Echocardiogram upon arrival.");
        appointmentRepository.save(a1);

        Appointment a2 = new Appointment(patient1, d6, LocalDate.now().minusDays(5), "09:00 AM", "Annual routine physical and comprehensive blood panel.");
        a2.setStatus(AppointmentStatus.COMPLETED);
        a2.setDoctorNotes("Vitals stable. Recommended dietary adjustments and regular hydration.");
        appointmentRepository.save(a2);

        Appointment a3 = new Appointment(patient2, d5, LocalDate.now().plusDays(2), "11:30 AM", "Skin allergy and persistent rash on right forearm.");
        a3.setStatus(AppointmentStatus.PENDING);
        appointmentRepository.save(a3);

        Appointment a4 = new Appointment(patient2, d2, LocalDate.now().minusDays(12), "02:00 PM", "Recurring migraine episodes with visual aura.");
        a4.setStatus(AppointmentStatus.COMPLETED);
        a4.setDoctorNotes("Migraine prophylaxis prescribed. Maintain headache diary.");
        appointmentRepository.save(a4);

        Appointment a5 = new Appointment(patient3, d4, LocalDate.now().plusDays(3), "01:00 PM", "Sharp knee pain after marathon running last weekend.");
        a5.setStatus(AppointmentStatus.APPROVED);
        a5.setDoctorNotes("Bring previous X-Ray films if available.");
        appointmentRepository.save(a5);

        // 5. Create Invoices
        Invoice inv1 = new Invoice(patient1, a1, 150.0, "PAID", "Credit Card", "Cardiology Consultation & Assessment");
        Invoice inv2 = new Invoice(patient1, a2, 100.0, "PAID", "Health Insurance", "Annual Physical Examination");
        Invoice inv3 = new Invoice(patient2, a3, 130.0, "PENDING", "Unpaid", "Dermatology Consultation - Pending Confirmation");
        Invoice inv4 = new Invoice(patient2, a4, 180.0, "PAID", "Debit Card", "Neurological Consultation & Diagnostics");
        Invoice inv5 = new Invoice(patient3, a5, 160.0, "PENDING", "Unpaid", "Orthopedic Consultation Fee");

        invoiceRepository.save(inv1);
        invoiceRepository.save(inv2);
        invoiceRepository.save(inv3);
        invoiceRepository.save(inv4);
        invoiceRepository.save(inv5);

        // 6. Create Prescriptions
        Prescription p1 = new Prescription(patient1, d6, a2,
                "Mild Seasonal Allergies & Borderline High Blood Pressure",
                "1. Amlodipine 5mg - 1 tablet once daily in morning\n2. Cetirizine 10mg - 1 tablet at night if needed\n3. Vitamin D3 1000 IU - 1 capsule daily with meal",
                "Follow low-sodium diet, exercise at least 30 minutes 5 days a week, follow up in 3 months.");
        prescriptionRepository.save(p1);

        Prescription p2 = new Prescription(patient2, d2, a4,
                "Episodic Migraine without Aura Complications",
                "1. Sumatriptan 50mg - 1 tablet at earliest onset of acute headache\n2. Propranolol 40mg - 1 tablet daily (Prophylactic)\n3. Magnesium Glycinate 400mg - nightly",
                "Avoid irregular sleep patterns, keep a dietary log to identify headache triggers.");
        prescriptionRepository.save(p2);
    }
}
