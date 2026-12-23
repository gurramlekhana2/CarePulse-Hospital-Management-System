package com.hospital.management.service;

import com.hospital.management.model.Prescription;
import com.hospital.management.model.User;
import com.hospital.management.repository.PrescriptionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;

    public PrescriptionService(PrescriptionRepository prescriptionRepository) {
        this.prescriptionRepository = prescriptionRepository;
    }

    public List<Prescription> getAllPrescriptions() {
        return prescriptionRepository.findAllByOrderByPrescribedDateDesc();
    }

    public List<Prescription> getPrescriptionsByPatient(User patient) {
        return prescriptionRepository.findByPatientOrderByPrescribedDateDesc(patient);
    }

    public Optional<Prescription> getPrescriptionById(Long id) {
        return prescriptionRepository.findById(id);
    }

    public Prescription savePrescription(Prescription prescription) {
        return prescriptionRepository.save(prescription);
    }
}
