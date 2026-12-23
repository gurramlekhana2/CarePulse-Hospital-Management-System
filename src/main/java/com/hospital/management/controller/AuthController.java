package com.hospital.management.controller;

import com.hospital.management.model.PatientProfile;
import com.hospital.management.model.Role;
import com.hospital.management.model.User;
import com.hospital.management.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Optional;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "logout", required = false) String logout,
                            @RequestParam(value = "role", required = false) String role,
                            Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "Invalid username or password. Please try again.");
        }
        if (logout != null) {
            model.addAttribute("successMessage", "You have been logged out successfully.");
        }
        model.addAttribute("preselectedRole", role);
        return "auth/login";
    }

    @PostMapping("/login")
    public String handleLogin(@RequestParam("username") String username,
                              @RequestParam("password") String password,
                              HttpSession session,
                              Model model) {
        Optional<User> userOpt = userService.authenticate(username, password);

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            session.setAttribute("currentUser", user);

            if (user.getRole() == Role.ADMIN) {
                return "redirect:/admin/dashboard";
            } else {
                return "redirect:/patient/dashboard";
            }
        } else {
            model.addAttribute("errorMessage", "Invalid username or password.");
            return "auth/login";
        }
    }

    // Quick demo login helper
    @GetMapping("/demo-login")
    public String demoLogin(@RequestParam("role") String role, HttpSession session) {
        if ("admin".equalsIgnoreCase(role)) {
            userService.findByUsername("admin").ifPresent(u -> session.setAttribute("currentUser", u));
            return "redirect:/admin/dashboard";
        } else {
            userService.findByUsername("john_doe").ifPresent(u -> session.setAttribute("currentUser", u));
            return "redirect:/patient/dashboard";
        }
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        return "auth/register";
    }

    @PostMapping("/register")
    public String handleRegister(@RequestParam("username") String username,
                                 @RequestParam("password") String password,
                                 @RequestParam("fullName") String fullName,
                                 @RequestParam("email") String email,
                                 @RequestParam("phone") String phone,
                                 @RequestParam(value = "bloodGroup", required = false) String bloodGroup,
                                 @RequestParam(value = "gender", required = false) String gender,
                                 @RequestParam(value = "dob", required = false) String dob,
                                 @RequestParam(value = "address", required = false) String address,
                                 @RequestParam(value = "emergencyContact", required = false) String emergencyContact,
                                 HttpSession session,
                                 Model model) {
        if (userService.findByUsername(username).isPresent()) {
            model.addAttribute("errorMessage", "Username '" + username + "' is already taken.");
            return "auth/register";
        }

        User newUser = new User(username, password, fullName, email, phone, Role.PATIENT);
        PatientProfile profile = new PatientProfile();
        profile.setBloodGroup(bloodGroup != null ? bloodGroup : "O+");
        profile.setGender(gender != null ? gender : "Other");
        if (dob != null && !dob.isBlank()) {
            try {
                profile.setDateOfBirth(LocalDate.parse(dob));
            } catch (Exception ignored) {}
        }
        profile.setAddress(address != null ? address : "Not provided");
        profile.setEmergencyContact(emergencyContact != null ? emergencyContact : phone);

        User savedUser = userService.registerPatient(newUser, profile);
        session.setAttribute("currentUser", savedUser);

        return "redirect:/patient/dashboard";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login?logout=true";
    }
}
