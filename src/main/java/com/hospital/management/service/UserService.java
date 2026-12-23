package com.hospital.management.service;

import com.hospital.management.model.PatientProfile;
import com.hospital.management.model.Role;
import com.hospital.management.model.User;
import com.hospital.management.repository.PatientProfileRepository;
import com.hospital.management.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PatientProfileRepository patientProfileRepository;

    public UserService(UserRepository userRepository, PatientProfileRepository patientProfileRepository) {
        this.userRepository = userRepository;
        this.patientProfileRepository = patientProfileRepository;
    }

    public List<User> getAllPatients() {
        return userRepository.findByRole(Role.PATIENT);
    }

    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<User> authenticate(String username, String password) {
        return userRepository.findByUsername(username)
                .filter(u -> u.getPassword().equals(password));
    }

    @Transactional
    public User registerPatient(User user, PatientProfile profile) {
        user.setRole(Role.PATIENT);
        User savedUser = userRepository.save(user);
        if (profile != null) {
            profile.setUser(savedUser);
            patientProfileRepository.save(profile);
        }
        return savedUser;
    }

    public Optional<PatientProfile> getPatientProfile(User user) {
        return patientProfileRepository.findByUser(user);
    }

    @Transactional
    public PatientProfile savePatientProfile(PatientProfile profile) {
        return patientProfileRepository.save(profile);
    }

    public long countPatients() {
        return userRepository.countByRole(Role.PATIENT);
    }
}
