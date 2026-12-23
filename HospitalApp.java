import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * CarePulse Hospital Management System
 * Standalone Zero-Dependency Java Web Application (Java 17+)
 * No Maven or external server required!
 */
public class HospitalApp {

    // --- In-Memory Models & Database ---
    public record User(long id, String username, String password, String fullName, String email, String phone, String role) {}
    
    public static class PatientProfile {
        public long userId;
        public String bloodGroup = "O+";
        public String gender = "Male";
        public String dob = "1992-05-14";
        public String address = "742 Evergreen Terrace, Springfield";
        public String emergencyContact = "+1 555-0988";
        public String allergies = "Penicillin";
        public String existingConditions = "Mild Hypertension";

        public PatientProfile(long userId) { this.userId = userId; }
    }

    public static class Doctor {
        public long id;
        public String name;
        public String specialization;
        public String department;
        public String email;
        public String phone;
        public String qualification;
        public int experienceYears;
        public double consultationFee;
        public String availableDays;
        public String availableTime;
        public boolean active = true;

        public Doctor(long id, String name, String specialization, String department, String email, String phone,
                      String qualification, int experienceYears, double consultationFee, String availableDays, String availableTime) {
            this.id = id;
            this.name = name;
            this.specialization = specialization;
            this.department = department;
            this.email = email;
            this.phone = phone;
            this.qualification = qualification;
            this.experienceYears = experienceYears;
            this.consultationFee = consultationFee;
            this.availableDays = availableDays;
            this.availableTime = availableTime;
        }
    }

    public static class Appointment {
        public long id;
        public long patientId;
        public String patientName;
        public long doctorId;
        public String doctorName;
        public String doctorSpecialty;
        public String appointmentDate;
        public String appointmentTime;
        public String symptoms;
        public String status = "PENDING"; // PENDING, APPROVED, COMPLETED, CANCELLED
        public String doctorNotes = "";

        public Appointment(long id, long patientId, String patientName, long doctorId, String doctorName,
                           String doctorSpecialty, String appointmentDate, String appointmentTime, String symptoms) {
            this.id = id;
            this.patientId = patientId;
            this.patientName = patientName;
            this.doctorId = doctorId;
            this.doctorName = doctorName;
            this.doctorSpecialty = doctorSpecialty;
            this.appointmentDate = appointmentDate;
            this.appointmentTime = appointmentTime;
            this.symptoms = symptoms;
        }
    }

    public static class Prescription {
        public long id;
        public long appointmentId;
        public long patientId;
        public String doctorName;
        public String diagnosis;
        public String medicines;
        public String instructions;
        public String date = LocalDate.now().toString();

        public Prescription(long id, long appointmentId, long patientId, String doctorName, String diagnosis, String medicines, String instructions) {
            this.id = id;
            this.appointmentId = appointmentId;
            this.patientId = patientId;
            this.doctorName = doctorName;
            this.diagnosis = diagnosis;
            this.medicines = medicines;
            this.instructions = instructions;
        }
    }

    public static class Invoice {
        public long id;
        public long appointmentId;
        public long patientId;
        public String patientName;
        public double amount;
        public String status = "PENDING"; // PAID, PENDING
        public String paymentMethod = "Unpaid";
        public String date = LocalDate.now().toString();
        public String description;

        public Invoice(long id, long appointmentId, long patientId, String patientName, double amount, String description) {
            this.id = id;
            this.appointmentId = appointmentId;
            this.patientId = patientId;
            this.patientName = patientName;
            this.amount = amount;
            this.description = description;
        }
    }

    // Storage
    static final Map<String, User> users = new ConcurrentHashMap<>();
    static final Map<Long, PatientProfile> patientProfiles = new ConcurrentHashMap<>();
    static final List<Doctor> doctors = new CopyOnWriteArrayList<>();
    static final List<Appointment> appointments = new CopyOnWriteArrayList<>();
    static final List<Prescription> prescriptions = new CopyOnWriteArrayList<>();
    static final List<Invoice> invoices = new CopyOnWriteArrayList<>();

    // Simple Session Store (Cookie -> User)
    static final Map<String, User> sessions = new ConcurrentHashMap<>();

    static final AtomicLong idGen = new AtomicLong(100);

    public static void main(String[] args) throws IOException {
        initSampleData();

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", new MainHandler());

        System.out.println("==================================================================");
        System.out.println("   CAREPULSE HOSPITAL MANAGEMENT SYSTEM (PURE JAVA)");
        System.out.println("==================================================================");
        System.out.println("   Status: SERVER STARTED SUCCESSFULLY");
        System.out.println("   Port:   http://localhost:" + port);
        System.out.println("   Admin Demo:   Username: admin    / Password: admin123");
        System.out.println("   Patient Demo: Username: john_doe / Password: patient123");
        System.out.println("==================================================================");
        System.out.println("   Open your browser and navigate to: http://localhost:" + port);
        System.out.println("==================================================================");

        server.setExecutor(null);
        server.start();
    }

    static void initSampleData() {
        // Users
        User admin = new User(1, "admin", "admin123", "Dr. Alexander Clark (Medical Director)", "admin@hospitalcare.org", "+1 555-0199", "ADMIN");
        User patient1 = new User(2, "john_doe", "patient123", "Johnathan Doe", "john.doe@example.com", "+1 555-0142", "PATIENT");
        User patient2 = new User(3, "sarah_smith", "patient123", "Sarah Smith", "sarah.smith@example.com", "+1 555-0188", "PATIENT");

        users.put(admin.username(), admin);
        users.put(patient1.username(), patient1);
        users.put(patient2.username(), patient2);

        PatientProfile p1 = new PatientProfile(2);
        p1.bloodGroup = "O+";
        p1.allergies = "Penicillin";
        p1.existingConditions = "Mild Hypertension";
        patientProfiles.put(2L, p1);

        PatientProfile p2 = new PatientProfile(3);
        p2.bloodGroup = "A+";
        p2.gender = "Female";
        p2.dob = "1995-08-22";
        p2.address = "124 Baker Street, West End";
        p2.emergencyContact = "+1 555-0777";
        p2.allergies = "None";
        p2.existingConditions = "Asthma";
        patientProfiles.put(3L, p2);

        // Doctors
        Doctor d1 = new Doctor(1, "Dr. Robert Chen", "Cardiologist", "Cardiology", "r.chen@hospitalcare.org", "+1 555-0201", "MD, FACC", 15, 150.0, "Monday - Friday", "09:00 AM - 01:00 PM");
        Doctor d2 = new Doctor(2, "Dr. Elena Rostova", "Neurologist", "Neurology", "e.rostova@hospitalcare.org", "+1 555-0202", "MD, PhD", 12, 180.0, "Tuesday - Saturday", "10:00 AM - 03:00 PM");
        Doctor d3 = new Doctor(3, "Dr. Marcus Vance", "Pediatrician", "Pediatrics", "m.vance@hospitalcare.org", "+1 555-0203", "MD, FAAP", 10, 120.0, "Monday - Thursday", "08:30 AM - 02:00 PM");
        Doctor d4 = new Doctor(4, "Dr. Priya Sharma", "Orthopedic Surgeon", "Orthopedics", "p.sharma@hospitalcare.org", "+1 555-0204", "MS (Ortho)", 14, 160.0, "Monday - Friday", "11:00 AM - 04:00 PM");
        Doctor d5 = new Doctor(5, "Dr. Aisha Patel", "General Physician", "General Medicine", "a.patel@hospitalcare.org", "+1 555-0206", "MBBS, MD", 16, 100.0, "Monday - Saturday", "08:00 AM - 01:00 PM");

        doctors.add(d1);
        doctors.add(d2);
        doctors.add(d3);
        doctors.add(d4);
        doctors.add(d5);

        // Appointments
        Appointment a1 = new Appointment(1, 2, "Johnathan Doe", 1, "Dr. Robert Chen", "Cardiologist", LocalDate.now().plusDays(1).toString(), "10:00 AM", "Chest tightness during cardio workout, mild shortness of breath.");
        a1.status = "APPROVED";
        a1.doctorNotes = "Scheduled for ECG and Stress Echocardiogram upon arrival.";
        appointments.add(a1);

        Appointment a2 = new Appointment(2, 2, "Johnathan Doe", 5, "Dr. Aisha Patel", "General Physician", LocalDate.now().minusDays(5).toString(), "09:00 AM", "Annual routine physical and blood panel.");
        a2.status = "COMPLETED";
        a2.doctorNotes = "Vitals stable. Recommended dietary adjustments and regular hydration.";
        appointments.add(a2);

        Appointment a3 = new Appointment(3, 3, "Sarah Smith", 2, "Dr. Elena Rostova", "Neurologist", LocalDate.now().plusDays(2).toString(), "11:30 AM", "Frequent migraine headaches with visual aura.");
        a3.status = "PENDING";
        appointments.add(a3);

        // Invoices
        Invoice inv1 = new Invoice(1, 1, 2, "Johnathan Doe", 150.0, "Cardiology Consultation & Diagnostic Review");
        inv1.status = "PAID";
        inv1.paymentMethod = "Online Card";
        invoices.add(inv1);

        Invoice inv2 = new Invoice(2, 2, 2, "Johnathan Doe", 100.0, "Annual General Health Examination");
        inv2.status = "PAID";
        inv2.paymentMethod = "Health Insurance";
        invoices.add(inv2);

        Invoice inv3 = new Invoice(3, 3, 3, "Sarah Smith", 180.0, "Neurology Initial Consultation Fee");
        inv3.status = "PENDING";
        invoices.add(inv3);

        // Prescriptions
        Prescription rx1 = new Prescription(1, 2, 2, "Dr. Aisha Patel",
                "Mild Seasonal Allergies & Borderline High Blood Pressure",
                "1. Amlodipine 5mg - 1 tablet once daily in the morning\n2. Cetirizine 10mg - 1 tablet at bedtime as needed\n3. Vitamin D3 1000 IU - 1 capsule daily with food",
                "Maintain low-sodium diet, 30 min daily walking, follow up in 3 months.");
        prescriptions.add(rx1);
    }

    // --- Main HTTP Router Handler ---
    static class MainHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getQuery();
            String method = exchange.getRequestMethod();

            Map<String, String> queryParams = parseQuery(query);
            Map<String, String> formParams = "POST".equalsIgnoreCase(method) ? parseForm(exchange) : new HashMap<>();

            User currentUser = getSessionUser(exchange);

            // Routing
            if (path.equals("/") || path.equals("/index.html")) {
                sendHtml(exchange, renderHomePage(currentUser));
            } else if (path.equals("/login")) {
                if ("POST".equalsIgnoreCase(method)) {
                    String u = formParams.get("username");
                    String p = formParams.get("password");
                    User user = users.get(u);
                    if (user != null && user.password().equals(p)) {
                        String sessionId = UUID.randomUUID().toString();
                        sessions.put(sessionId, user);
                        setCookie(exchange, "SESSIONID", sessionId);
                        redirect(exchange, "ADMIN".equals(user.role()) ? "/admin/dashboard" : "/patient/dashboard");
                        return;
                    } else {
                        sendHtml(exchange, renderLoginPage("Invalid username or password."));
                        return;
                    }
                }
                sendHtml(exchange, renderLoginPage(null));
            } else if (path.equals("/demo-login")) {
                String role = queryParams.getOrDefault("role", "admin");
                User user = "admin".equalsIgnoreCase(role) ? users.get("admin") : users.get("john_doe");
                String sessionId = UUID.randomUUID().toString();
                sessions.put(sessionId, user);
                setCookie(exchange, "SESSIONID", sessionId);
                redirect(exchange, "ADMIN".equals(user.role()) ? "/admin/dashboard" : "/patient/dashboard");
            } else if (path.equals("/logout")) {
                removeCookie(exchange, "SESSIONID");
                redirect(exchange, "/login");
            } else if (path.equals("/register")) {
                if ("POST".equalsIgnoreCase(method)) {
                    String u = formParams.get("username");
                    String p = formParams.get("password");
                    String fn = formParams.get("fullName");
                    String em = formParams.get("email");
                    String ph = formParams.get("phone");
                    if (users.containsKey(u)) {
                        sendHtml(exchange, renderRegisterPage("Username '" + u + "' is already taken."));
                        return;
                    }
                    long uid = idGen.incrementAndGet();
                    User newUser = new User(uid, u, p, fn, em, ph, "PATIENT");
                    users.put(u, newUser);

                    PatientProfile prof = new PatientProfile(uid);
                    prof.bloodGroup = formParams.getOrDefault("bloodGroup", "O+");
                    prof.gender = formParams.getOrDefault("gender", "Male");
                    prof.address = formParams.getOrDefault("address", "Springfield");
                    prof.emergencyContact = formParams.getOrDefault("emergencyContact", ph);
                    patientProfiles.put(uid, prof);

                    String sid = UUID.randomUUID().toString();
                    sessions.put(sid, newUser);
                    setCookie(exchange, "SESSIONID", sid);
                    redirect(exchange, "/patient/dashboard");
                    return;
                }
                sendHtml(exchange, renderRegisterPage(null));
            }
            // Admin Routes
            else if (path.startsWith("/admin")) {
                if (currentUser == null || !"ADMIN".equals(currentUser.role())) {
                    redirect(exchange, "/login");
                    return;
                }
                handleAdminRoutes(exchange, path, method, formParams, currentUser);
            }
            // Patient Routes
            else if (path.startsWith("/patient")) {
                if (currentUser == null || !"PATIENT".equals(currentUser.role())) {
                    redirect(exchange, "/login");
                    return;
                }
                handlePatientRoutes(exchange, path, method, formParams, currentUser);
            } else {
                redirect(exchange, "/");
            }
        }
    }

    static void handleAdminRoutes(HttpExchange exchange, String path, String method, Map<String, String> form, User admin) throws IOException {
        if (path.equals("/admin") || path.equals("/admin/dashboard")) {
            sendHtml(exchange, renderAdminDashboard(admin));
        } else if (path.equals("/admin/doctors")) {
            sendHtml(exchange, renderAdminDoctors(admin));
        } else if (path.equals("/admin/doctors/add") && "POST".equalsIgnoreCase(method)) {
            long did = idGen.incrementAndGet();
            double fee = 100.0;
            try { fee = Double.parseDouble(form.get("consultationFee")); } catch (Exception ignored) {}
            int exp = 5;
            try { exp = Integer.parseInt(form.get("experienceYears")); } catch (Exception ignored) {}

            Doctor doc = new Doctor(did, form.get("name"), form.get("specialization"), form.get("department"),
                    form.get("email"), form.get("phone"), form.get("qualification"), exp, fee,
                    form.get("availableDays"), form.get("availableTime"));
            doctors.add(doc);
            redirect(exchange, "/admin/doctors");
        } else if (path.equals("/admin/doctors/toggle") && "POST".equalsIgnoreCase(method)) {
            long did = Long.parseLong(form.get("doctorId"));
            for (Doctor d : doctors) {
                if (d.id == did) d.active = !d.active;
            }
            redirect(exchange, "/admin/doctors");
        } else if (path.equals("/admin/patients")) {
            sendHtml(exchange, renderAdminPatients(admin));
        } else if (path.equals("/admin/appointments")) {
            sendHtml(exchange, renderAdminAppointments(admin));
        } else if (path.equals("/admin/appointments/update") && "POST".equalsIgnoreCase(method)) {
            long aid = Long.parseLong(form.get("appointmentId"));
            String status = form.get("status");
            for (Appointment a : appointments) {
                if (a.id == aid) a.status = status;
            }
            redirect(exchange, "/admin/appointments");
        } else if (path.equals("/admin/prescriptions/add") && "POST".equalsIgnoreCase(method)) {
            long aid = Long.parseLong(form.get("appointmentId"));
            for (Appointment a : appointments) {
                if (a.id == aid) {
                    a.status = "COMPLETED";
                    a.doctorNotes = form.get("diagnosis");
                    Prescription rx = new Prescription(idGen.incrementAndGet(), aid, a.patientId, a.doctorName,
                            form.get("diagnosis"), form.get("medicines"), form.get("instructions"));
                    prescriptions.add(rx);
                }
            }
            redirect(exchange, "/admin/appointments");
        } else if (path.equals("/admin/billing")) {
            sendHtml(exchange, renderAdminBilling(admin));
        } else if (path.equals("/admin/billing/mark-paid") && "POST".equalsIgnoreCase(method)) {
            long iid = Long.parseLong(form.get("invoiceId"));
            for (Invoice inv : invoices) {
                if (inv.id == iid) {
                    inv.status = "PAID";
                    inv.paymentMethod = "Hospital Reception Counter";
                }
            }
            redirect(exchange, "/admin/billing");
        } else {
            redirect(exchange, "/admin/dashboard");
        }
    }

    static void handlePatientRoutes(HttpExchange exchange, String path, String method, Map<String, String> form, User patient) throws IOException {
        if (path.equals("/patient") || path.equals("/patient/dashboard")) {
            sendHtml(exchange, renderPatientDashboard(patient));
        } else if (path.equals("/patient/book")) {
            if ("POST".equalsIgnoreCase(method)) {
                long docId = Long.parseLong(form.get("doctorId"));
                Doctor doc = doctors.stream().filter(d -> d.id == docId).findFirst().orElse(null);
                if (doc != null) {
                    long aid = idGen.incrementAndGet();
                    Appointment apt = new Appointment(aid, patient.id(), patient.fullName(), doc.id, doc.name,
                            doc.specialization, form.get("appointmentDate"), form.get("appointmentTime"), form.get("symptoms"));
                    appointments.add(apt);

                    Invoice inv = new Invoice(idGen.incrementAndGet(), aid, patient.id(), patient.fullName(), doc.consultationFee,
                            "Consultation with " + doc.name + " (" + doc.specialization + ")");
                    invoices.add(inv);
                }
                redirect(exchange, "/patient/appointments");
                return;
            }
            sendHtml(exchange, renderPatientBookAppointment(patient));
        } else if (path.equals("/patient/appointments")) {
            sendHtml(exchange, renderPatientAppointments(patient));
        } else if (path.equals("/patient/appointments/cancel") && "POST".equalsIgnoreCase(method)) {
            long aid = Long.parseLong(form.get("appointmentId"));
            for (Appointment a : appointments) {
                if (a.id == aid && a.patientId == patient.id() && "PENDING".equals(a.status)) {
                    a.status = "CANCELLED";
                }
            }
            redirect(exchange, "/patient/appointments");
        } else if (path.equals("/patient/prescriptions")) {
            sendHtml(exchange, renderPatientPrescriptions(patient));
        } else if (path.equals("/patient/bills")) {
            sendHtml(exchange, renderPatientBills(patient));
        } else if (path.equals("/patient/bills/pay") && "POST".equalsIgnoreCase(method)) {
            long iid = Long.parseLong(form.get("invoiceId"));
            for (Invoice inv : invoices) {
                if (inv.id == iid && inv.patientId == patient.id()) {
                    inv.status = "PAID";
                    inv.paymentMethod = "Online Portal (Card)";
                }
            }
            redirect(exchange, "/patient/bills");
        } else if (path.equals("/patient/profile")) {
            PatientProfile prof = patientProfiles.computeIfAbsent(patient.id(), PatientProfile::new);
            if ("POST".equalsIgnoreCase(method)) {
                prof.bloodGroup = form.getOrDefault("bloodGroup", prof.bloodGroup);
                prof.gender = form.getOrDefault("gender", prof.gender);
                prof.address = form.getOrDefault("address", prof.address);
                prof.emergencyContact = form.getOrDefault("emergencyContact", prof.emergencyContact);
                prof.allergies = form.getOrDefault("allergies", prof.allergies);
                prof.existingConditions = form.getOrDefault("existingConditions", prof.existingConditions);
                redirect(exchange, "/patient/profile?saved=true");
                return;
            }
            sendHtml(exchange, renderPatientProfile(patient, prof));
        } else {
            redirect(exchange, "/patient/dashboard");
        }
    }

    // --- HTML Template Rendering Engine ---

    static String baseHead(String title) {
        return "<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'>" +
               "<meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
               "<title>" + title + " | CarePulse</title>" +
               "<script src='https://cdn.tailwindcss.com'></script>" +
               "<link href='https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@300;400;500;600;700;800&display=swap' rel='stylesheet'>" +
               "<style>body { font-family: 'Plus Jakarta Sans', sans-serif; }</style>" +
               "</head><body class='bg-slate-50 text-slate-800 antialiased'>";
    }

    static String renderHomePage(User user) {
        StringBuilder sb = new StringBuilder();
        sb.append(baseHead("Hospital Management Portal"));
        sb.append("<div class='bg-gradient-to-r from-teal-700 to-cyan-700 text-white text-xs sm:text-sm py-2 px-4 text-center font-medium'>")
          .append("24/7 Care Emergency: <strong>+1 (800) 555-CARE</strong> &bull; Advanced Smart Clinic Portal")
          .append("</div>");

        sb.append("<nav class='bg-white border-b border-slate-200 px-6 py-4 flex items-center justify-between shadow-sm sticky top-0 z-50'>")
          .append("<div class='flex items-center space-x-3'>")
          .append("<div class='w-10 h-10 rounded-xl bg-teal-600 text-white flex items-center justify-center font-black text-xl shadow-md'>+</div>")
          .append("<div><span class='text-2xl font-black text-slate-900'>Care<span class='text-teal-600'>Pulse</span></span><span class='block text-[10px] uppercase font-bold text-slate-400'>Hospital System</span></div>")
          .append("</div>");

        sb.append("<div class='flex items-center space-x-3'>");
        if (user != null) {
            sb.append("<span class='text-xs font-bold text-slate-600'>Signed in: ").append(user.fullName()).append("</span>")
              .append("<a href='").append("ADMIN".equals(user.role()) ? "/admin/dashboard" : "/patient/dashboard")
              .append("' class='text-xs font-bold text-white bg-teal-600 px-4 py-2 rounded-xl shadow'>Go to Dashboard &rarr;</a>")
              .append("<a href='/logout' class='text-xs font-bold text-rose-600 px-3 py-2'>Logout</a>");
        } else {
            sb.append("<a href='/login' class='text-xs font-bold text-slate-700 hover:text-teal-600 px-3 py-2'>Sign In</a>")
              .append("<a href='/register' class='text-xs font-bold text-white bg-teal-600 hover:bg-teal-700 px-4 py-2.5 rounded-xl shadow'>Register Patient</a>");
        }
        sb.append("</div></nav>");

        // Hero
        sb.append("<section class='max-w-7xl mx-auto px-6 py-16 grid lg:grid-cols-12 gap-12 items-center'>")
          .append("<div class='lg:col-span-7 space-y-6'>")
          .append("<span class='inline-block bg-teal-100 text-teal-800 text-xs font-bold px-3 py-1 rounded-full'>⚡ Dual Dashboard System Online</span>")
          .append("<h1 class='text-4xl sm:text-5xl font-extrabold text-slate-900 tracking-tight leading-tight'>Excellence in Care, Powered by <span class='text-teal-600'>Smart Technology.</span></h1>")
          .append("<p class='text-slate-600 text-base'>Connecting hospital administration, medical specialists, and patients in real-time. Schedule visits, manage digital prescriptions, and transparent medical billing.</p>")
          .append("<div class='flex flex-wrap gap-4 pt-2'>")
          .append("<a href='/demo-login?role=admin' class='px-6 py-3.5 bg-slate-900 hover:bg-slate-800 text-white rounded-xl text-sm font-bold shadow-lg transition flex items-center'>Admin Dashboard (Demo)</a>")
          .append("<a href='/demo-login?role=patient' class='px-6 py-3.5 bg-teal-600 hover:bg-teal-700 text-white rounded-xl text-sm font-bold shadow-lg transition flex items-center'>Patient Portal (Demo)</a>")
          .append("</div>")
          .append("<div class='grid grid-cols-3 gap-6 pt-6 border-t border-slate-200 text-slate-700'>")
          .append("<div><div class='text-3xl font-extrabold text-slate-900'>50+</div><div class='text-xs text-slate-500'>Specialists</div></div>")
          .append("<div><div class='text-3xl font-extrabold text-teal-600'>99.8%</div><div class='text-xs text-slate-500'>Satisfaction</div></div>")
          .append("<div><div class='text-3xl font-extrabold text-slate-900'>24/7</div><div class='text-xs text-slate-500'>Emergency</div></div>")
          .append("</div></div>");

        // Role Cards
        sb.append("<div class='lg:col-span-5 bg-white p-8 rounded-3xl border border-slate-200 shadow-xl space-y-4'>")
          .append("<h3 class='text-base font-bold text-slate-900'>Select Portal Workspace</h3>")
          .append("<a href='/demo-login?role=admin' class='block p-4 rounded-2xl border border-slate-200 hover:border-teal-500 bg-slate-50 hover:bg-white transition group'>")
          .append("<div class='flex justify-between items-center'><span class='font-bold text-slate-900 group-hover:text-teal-600 text-sm'>Administrator Dashboard</span><span>&rarr;</span></div>")
          .append("<p class='text-xs text-slate-500 mt-1'>Manage doctors, review appointments, track revenue and records.</p>")
          .append("</a>")
          .append("<a href='/demo-login?role=patient' class='block p-4 rounded-2xl border border-slate-200 hover:border-cyan-500 bg-slate-50 hover:bg-white transition group'>")
          .append("<div class='flex justify-between items-center'><span class='font-bold text-slate-900 group-hover:text-cyan-600 text-sm'>Patient Dashboard</span><span>&rarr;</span></div>")
          .append("<p class='text-xs text-slate-500 mt-1'>Book doctor visits, view prescriptions, medical history, pay bills.</p>")
          .append("</a>")
          .append("<div class='bg-teal-50 rounded-xl p-3 text-xs text-teal-800 font-mono'>")
          .append("<strong>Demo Accounts:</strong><br>Admin: admin / admin123<br>Patient: john_doe / patient123")
          .append("</div></div></section>");

        // Doctors section
        sb.append("<section class='bg-white py-16 border-t border-slate-200'><div class='max-w-7xl mx-auto px-6'>")
          .append("<h2 class='text-2xl font-extrabold text-slate-900 text-center mb-8'>Our Specialist Physicians</h2>")
          .append("<div class='grid sm:grid-cols-2 lg:grid-cols-3 gap-6'>");
        for (Doctor d : doctors) {
            sb.append("<div class='bg-slate-50 p-6 rounded-2xl border border-slate-200'>")
              .append("<div class='font-bold text-base text-slate-900'>").append(d.name).append("</div>")
              .append("<div class='text-xs font-bold text-teal-600'>").append(d.specialization).append(" (").append(d.department).append(")</div>")
              .append("<div class='text-xs text-slate-500 mt-3 space-y-1'>")
              .append("<div>Experience: <strong>").append(d.experienceYears).append(" Years</strong></div>")
              .append("<div>Fee: <strong>$").append(d.consultationFee).append("</strong></div>")
              .append("<div>Availability: <strong>").append(d.availableDays).append("</strong></div>")
              .append("</div>")
              .append("<a href='/demo-login?role=patient' class='block text-center mt-4 py-2 bg-teal-100 hover:bg-teal-200 text-teal-800 text-xs font-bold rounded-xl'>Book Consultation</a>")
              .append("</div>");
        }
        sb.append("</div></div></section>");

        sb.append("<footer class='bg-slate-900 text-slate-400 py-8 text-center text-xs'>")
          .append("CarePulse Hospital Management System &bull; Java 17 Standalone Edition &bull; 2026")
          .append("</footer></body></html>");
        return sb.toString();
    }

    static String renderLoginPage(String error) {
        return baseHead("Sign In") +
               "<div class='min-h-screen flex items-center justify-center p-4 bg-slate-100'>" +
               "<div class='max-w-md w-full bg-white rounded-3xl p-8 border border-slate-200 shadow-xl space-y-6'>" +
               "<div class='text-center'>" +
               "<a href='/' class='inline-block text-2xl font-black text-slate-900'>Care<span class='text-teal-600'>Pulse</span></a>" +
               "<h2 class='text-lg font-bold text-slate-800 mt-2'>Sign In to Portal</h2>" +
               "</div>" +
               (error != null ? "<div class='bg-rose-50 text-rose-700 text-xs font-bold p-3 rounded-xl border border-rose-200'>" + error + "</div>" : "") +
               "<form action='/login' method='POST' class='space-y-4'>" +
               "<div><label class='block text-xs font-bold text-slate-600 uppercase mb-1'>Username</label>" +
               "<input type='text' name='username' required placeholder='admin or john_doe' class='w-full px-4 py-2.5 rounded-xl border border-slate-300 text-sm bg-slate-50'></div>" +
               "<div><label class='block text-xs font-bold text-slate-600 uppercase mb-1'>Password</label>" +
               "<input type='password' name='password' required placeholder='admin123 or patient123' class='w-full px-4 py-2.5 rounded-xl border border-slate-300 text-sm bg-slate-50'></div>" +
               "<button type='submit' class='w-full py-3 bg-teal-600 hover:bg-teal-700 text-white font-bold rounded-xl text-sm shadow'>Sign In</button>" +
               "</form>" +
               "<div class='border-t border-slate-200 pt-4 text-center'>" +
               "<span class='text-xs text-slate-400 font-bold block mb-3 uppercase'>Or 1-Click Instant Demo</span>" +
               "<div class='grid grid-cols-2 gap-2'>" +
               "<a href='/demo-login?role=admin' class='p-2.5 bg-slate-900 hover:bg-slate-800 text-white rounded-xl text-xs font-bold text-center'>Admin Demo</a>" +
               "<a href='/demo-login?role=patient' class='p-2.5 bg-teal-600 hover:bg-teal-700 text-white rounded-xl text-xs font-bold text-center'>Patient Demo</a>" +
               "</div>" +
               "<a href='/' class='block text-xs text-slate-400 hover:underline mt-4'>&larr; Back to Hospital Home</a>" +
               "</div></div></div></body></html>";
    }

    static String renderRegisterPage(String error) {
        return baseHead("Patient Registration") +
               "<div class='min-h-screen py-10 px-4 bg-slate-100 flex items-center justify-center'>" +
               "<div class='max-w-lg w-full bg-white rounded-3xl p-8 border border-slate-200 shadow-xl space-y-6'>" +
               "<div class='text-center'>" +
               "<a href='/' class='inline-block text-2xl font-black text-slate-900'>Care<span class='text-teal-600'>Pulse</span></a>" +
               "<h2 class='text-xl font-bold text-slate-800 mt-2'>New Patient Registration</h2>" +
               "</div>" +
               (error != null ? "<div class='bg-rose-50 text-rose-700 text-xs font-bold p-3 rounded-xl border border-rose-200'>" + error + "</div>" : "") +
               "<form action='/register' method='POST' class='space-y-4'>" +
               "<div class='grid grid-cols-2 gap-3'>" +
               "<div><label class='block text-xs font-bold text-slate-600 mb-1'>Username *</label><input type='text' name='username' required class='w-full px-3 py-2 rounded-xl border text-sm bg-slate-50'></div>" +
               "<div><label class='block text-xs font-bold text-slate-600 mb-1'>Password *</label><input type='password' name='password' required class='w-full px-3 py-2 rounded-xl border text-sm bg-slate-50'></div>" +
               "</div>" +
               "<div><label class='block text-xs font-bold text-slate-600 mb-1'>Full Name *</label><input type='text' name='fullName' required class='w-full px-3 py-2 rounded-xl border text-sm bg-slate-50'></div>" +
               "<div class='grid grid-cols-2 gap-3'>" +
               "<div><label class='block text-xs font-bold text-slate-600 mb-1'>Email *</label><input type='email' name='email' required class='w-full px-3 py-2 rounded-xl border text-sm bg-slate-50'></div>" +
               "<div><label class='block text-xs font-bold text-slate-600 mb-1'>Phone *</label><input type='tel' name='phone' required class='w-full px-3 py-2 rounded-xl border text-sm bg-slate-50'></div>" +
               "</div>" +
               "<div class='grid grid-cols-2 gap-3'>" +
               "<div><label class='block text-xs font-bold text-slate-600 mb-1'>Blood Group</label><select name='bloodGroup' class='w-full px-3 py-2 rounded-xl border text-sm bg-slate-50'><option>O+</option><option>O-</option><option>A+</option><option>A-</option><option>B+</option><option>B-</option><option>AB+</option></select></div>" +
               "<div><label class='block text-xs font-bold text-slate-600 mb-1'>Emergency Contact</label><input type='tel' name='emergencyContact' class='w-full px-3 py-2 rounded-xl border text-sm bg-slate-50'></div>" +
               "</div>" +
               "<div><label class='block text-xs font-bold text-slate-600 mb-1'>Address</label><input type='text' name='address' class='w-full px-3 py-2 rounded-xl border text-sm bg-slate-50'></div>" +
               "<button type='submit' class='w-full py-3 bg-teal-600 hover:bg-teal-700 text-white font-bold rounded-xl text-sm shadow'>Complete Registration</button>" +
               "</form>" +
               "<div class='text-center text-xs text-slate-500'>Already registered? <a href='/login' class='text-teal-600 font-bold'>Sign in</a></div>" +
               "</div></div></body></html>";
    }

    // --- Admin Dashboard Pages ---
    static String adminLayout(User admin, String activeNav, String content) {
        long pendingCount = appointments.stream().filter(a -> "PENDING".equals(a.status)).count();
        return baseHead("Admin Dashboard") +
               "<div class='min-h-screen flex flex-col md:flex-row bg-slate-100'>" +
               "<aside class='w-full md:w-64 bg-slate-900 text-slate-300 p-6 flex flex-col justify-between'>" +
               "<div class='space-y-6'>" +
               "<div class='flex items-center space-x-3'>" +
               "<div class='w-9 h-9 rounded-xl bg-teal-500 text-white flex items-center justify-center font-bold text-lg'>+</div>" +
               "<div><span class='text-base font-bold text-white'>Care<span class='text-teal-400'>Pulse</span></span><span class='block text-[10px] text-teal-400 font-semibold uppercase'>Admin Console</span></div>" +
               "</div>" +
               "<nav class='space-y-1 text-xs font-bold'>" +
               "<a href='/admin/dashboard' class='flex items-center space-x-2 px-3 py-2.5 rounded-xl " + (activeNav.equals("dashboard") ? "bg-teal-600 text-white" : "hover:bg-slate-800 text-slate-400") + "'><span>Overview</span></a>" +
               "<a href='/admin/appointments' class='flex items-center justify-between px-3 py-2.5 rounded-xl " + (activeNav.equals("appointments") ? "bg-teal-600 text-white" : "hover:bg-slate-800 text-slate-400") + "'><span>Appointments</span>" + (pendingCount > 0 ? "<span class='bg-amber-500 text-slate-900 text-[10px] px-2 py-0.5 rounded-full'>" + pendingCount + "</span>" : "") + "</a>" +
               "<a href='/admin/doctors' class='flex items-center space-x-2 px-3 py-2.5 rounded-xl " + (activeNav.equals("doctors") ? "bg-teal-600 text-white" : "hover:bg-slate-800 text-slate-400") + "'><span>Doctors</span></a>" +
               "<a href='/admin/patients' class='flex items-center space-x-2 px-3 py-2.5 rounded-xl " + (activeNav.equals("patients") ? "bg-teal-600 text-white" : "hover:bg-slate-800 text-slate-400") + "'><span>Patients Directory</span></a>" +
               "<a href='/admin/billing' class='flex items-center space-x-2 px-3 py-2.5 rounded-xl " + (activeNav.equals("billing") ? "bg-teal-600 text-white" : "hover:bg-slate-800 text-slate-400") + "'><span>Billing & Invoices</span></a>" +
               "</nav></div>" +
               "<div class='pt-6 border-t border-slate-800 text-xs'>" +
               "<div class='text-white font-bold truncate'>" + admin.fullName() + "</div>" +
               "<div class='text-[10px] text-teal-400 font-mono'>Chief Administrator</div>" +
               "<div class='mt-3 flex gap-2'>" +
               "<a href='/demo-login?role=patient' class='text-[11px] bg-slate-800 hover:bg-slate-700 text-slate-300 px-2.5 py-1.5 rounded-lg'>Patient View &rarr;</a>" +
               "<a href='/logout' class='text-[11px] bg-rose-950 hover:bg-rose-900 text-rose-300 px-2.5 py-1.5 rounded-lg'>Logout</a>" +
               "</div></div></aside>" +
               "<main class='flex-1 p-6 sm:p-8 overflow-y-auto space-y-6'>" + content + "</main>" +
               "</div></body></html>";
    }

    static String renderAdminDashboard(User admin) {
        long totalPatients = users.values().stream().filter(u -> "PATIENT".equals(u.role())).count();
        long activeDoctors = doctors.stream().filter(d -> d.active).count();
        long pendingApts = appointments.stream().filter(a -> "PENDING".equals(a.status)).count();
        double paidRev = invoices.stream().filter(i -> "PAID".equals(i.status)).mapToDouble(i -> i.amount).sum();
        double pendingRev = invoices.stream().filter(i -> "PENDING".equals(i.status)).mapToDouble(i -> i.amount).sum();

        StringBuilder sb = new StringBuilder();
        sb.append("<div class='flex justify-between items-center'>")
          .append("<div><h1 class='text-2xl font-extrabold text-slate-900'>Hospital Executive Overview</h1><p class='text-xs text-slate-500'>Live Hospital Operations Monitor</p></div>")
          .append("<a href='/admin/doctors' class='px-4 py-2 bg-teal-600 text-white rounded-xl text-xs font-bold shadow'>+ Add Doctor</a>")
          .append("</div>");

        // Stat cards
        sb.append("<div class='grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4'>")
          .append("<div class='bg-white p-5 rounded-2xl border border-slate-200 shadow-sm'><div class='text-xs text-slate-400 font-bold uppercase'>Registered Patients</div><div class='text-3xl font-extrabold text-slate-900 mt-1'>").append(totalPatients).append("</div><span class='text-[11px] text-teal-600 font-medium'>EHR Active Files</span></div>")
          .append("<div class='bg-white p-5 rounded-2xl border border-slate-200 shadow-sm'><div class='text-xs text-slate-400 font-bold uppercase'>Active Specialists</div><div class='text-3xl font-extrabold text-slate-900 mt-1'>").append(activeDoctors).append("</div><span class='text-[11px] text-cyan-600 font-medium'>Across all clinics</span></div>")
          .append("<div class='bg-white p-5 rounded-2xl border border-slate-200 shadow-sm'><div class='text-xs text-slate-400 font-bold uppercase'>Pending Visits</div><div class='text-3xl font-extrabold text-amber-600 mt-1'>").append(pendingApts).append("</div><span class='text-[11px] text-amber-700 font-medium'>Action required</span></div>")
          .append("<div class='bg-white p-5 rounded-2xl border border-slate-200 shadow-sm'><div class='text-xs text-slate-400 font-bold uppercase'>Collected Revenue</div><div class='text-3xl font-extrabold text-emerald-600 mt-1'>$").append(String.format("%.2f", paidRev)).append("</div><span class='text-[11px] text-slate-400'>Pending: $").append(String.format("%.2f", pendingRev)).append("</span></div>")
          .append("</div>");

        // Recent Appointments Table
        sb.append("<div class='bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden'>")
          .append("<div class='p-5 border-b border-slate-200 flex justify-between items-center'><h3 class='font-bold text-slate-900 text-sm'>Recent Appointments Feed</h3><a href='/admin/appointments' class='text-xs text-teal-600 font-bold'>Manage All &rarr;</a></div>")
          .append("<div class='overflow-x-auto'><table class='w-full text-left text-xs'>")
          .append("<thead class='bg-slate-50 text-slate-500 uppercase font-bold tracking-wider'><tr><th class='p-4'>ID</th><th class='p-4'>Patient</th><th class='p-4'>Doctor</th><th class='p-4'>Date</th><th class='p-4'>Symptoms</th><th class='p-4'>Status</th><th class='p-4 text-right'>Action</th></tr></thead>")
          .append("<tbody class='divide-y divide-slate-100'>");

        for (Appointment a : appointments) {
            sb.append("<tr class='hover:bg-slate-50'>")
              .append("<td class='p-4 font-mono font-bold text-slate-400'>#APT-").append(a.id).append("</td>")
              .append("<td class='p-4 font-bold text-slate-900'>").append(a.patientName).append("</td>")
              .append("<td class='p-4'><div>").append(a.doctorName).append("</div><span class='text-teal-600 text-[11px]'>").append(a.doctorSpecialty).append("</span></td>")
              .append("<td class='p-4'>").append(a.appointmentDate).append("<br><span class='text-slate-400'>").append(a.appointmentTime).append("</span></td>")
              .append("<td class='p-4 max-w-xs truncate text-slate-600'>").append(a.symptoms).append("</td>")
              .append("<td class='p-4'>");
            if ("PENDING".equals(a.status)) sb.append("<span class='bg-amber-100 text-amber-800 px-2 py-0.5 rounded-full font-bold'>Pending</span>");
            else if ("APPROVED".equals(a.status)) sb.append("<span class='bg-teal-100 text-teal-800 px-2 py-0.5 rounded-full font-bold'>Approved</span>");
            else if ("COMPLETED".equals(a.status)) sb.append("<span class='bg-emerald-100 text-emerald-800 px-2 py-0.5 rounded-full font-bold'>Completed</span>");
            else sb.append("<span class='bg-rose-100 text-rose-800 px-2 py-0.5 rounded-full font-bold'>Cancelled</span>");
            sb.append("</td><td class='p-4 text-right'>");
            if ("PENDING".equals(a.status)) {
                sb.append("<form action='/admin/appointments/update' method='POST' class='inline'>")
                  .append("<input type='hidden' name='appointmentId' value='").append(a.id).append("'>")
                  .append("<input type='hidden' name='status' value='APPROVED'>")
                  .append("<button class='bg-teal-600 text-white px-2.5 py-1 rounded-lg text-xs font-bold'>Approve</button>")
                  .append("</form>");
            } else {
                sb.append("<span class='text-slate-400 italic text-[11px]'>Logged</span>");
            }
            sb.append("</td></tr>");
        }
        sb.append("</tbody></table></div></div>");

        return adminLayout(admin, "dashboard", sb.toString());
    }

    static String renderAdminDoctors(User admin) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div class='flex justify-between items-center'>")
          .append("<div><h1 class='text-xl font-extrabold text-slate-900'>Physicians & Specialists</h1><p class='text-xs text-slate-500'>Directory and consulting availability</p></div>")
          .append("</div>");

        // Add Doctor Form
        sb.append("<div class='bg-white p-6 rounded-2xl border border-slate-200 shadow-sm'>")
          .append("<h3 class='font-bold text-sm text-slate-900 mb-3'>+ Register New Specialist</h3>")
          .append("<form action='/admin/doctors/add' method='POST' class='grid sm:grid-cols-4 gap-3 text-xs'>")
          .append("<div><label class='font-bold block mb-1'>Doctor Name</label><input type='text' name='name' required placeholder='Dr. Emily Carter' class='w-full px-3 py-2 border rounded-xl'></div>")
          .append("<div><label class='font-bold block mb-1'>Specialization</label><input type='text' name='specialization' required placeholder='Cardiologist' class='w-full px-3 py-2 border rounded-xl'></div>")
          .append("<div><label class='font-bold block mb-1'>Department</label><input type='text' name='department' required placeholder='Cardiology' class='w-full px-3 py-2 border rounded-xl'></div>")
          .append("<div><label class='font-bold block mb-1'>Fee ($)</label><input type='number' step='0.01' name='consultationFee' value='120.00' class='w-full px-3 py-2 border rounded-xl'></div>")
          .append("<div><label class='font-bold block mb-1'>Email</label><input type='email' name='email' required placeholder='doc@hospital.org' class='w-full px-3 py-2 border rounded-xl'></div>")
          .append("<div><label class='font-bold block mb-1'>Phone</label><input type='text' name='phone' required placeholder='+1 555-0100' class='w-full px-3 py-2 border rounded-xl'></div>")
          .append("<div><label class='font-bold block mb-1'>Days</label><input type='text' name='availableDays' value='Mon - Fri' class='w-full px-3 py-2 border rounded-xl'></div>")
          .append("<div><label class='font-bold block mb-1'>Hours</label><input type='text' name='availableTime' value='09:00 AM - 01:00 PM' class='w-full px-3 py-2 border rounded-xl'></div>")
          .append("<input type='hidden' name='qualification' value='MD, Board Certified'>")
          .append("<input type='hidden' name='experienceYears' value='10'>")
          .append("<div class='sm:col-span-4 text-right pt-2'><button type='submit' class='px-4 py-2 bg-teal-600 text-white rounded-xl font-bold'>Save Specialist</button></div>")
          .append("</form></div>");

        // Doctors Table
        sb.append("<div class='bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden'>")
          .append("<div class='p-4 border-b border-slate-200 font-bold text-sm'>Active Doctors Directory (").append(doctors.size()).append(")</div>")
          .append("<div class='overflow-x-auto'><table class='w-full text-left text-xs'>")
          .append("<thead class='bg-slate-50 text-slate-500 uppercase font-bold'><tr><th class='p-3'>Physician</th><th class='p-3'>Specialty</th><th class='p-3'>Contact</th><th class='p-3'>Schedule</th><th class='p-3'>Fee</th><th class='p-3'>Status</th><th class='p-3 text-right'>Toggle</th></tr></thead>")
          .append("<tbody class='divide-y divide-slate-100'>");

        for (Doctor d : doctors) {
            sb.append("<tr class='hover:bg-slate-50'>")
              .append("<td class='p-3 font-bold text-slate-900'>").append(d.name).append("<div class='text-[10px] text-slate-400 font-normal'>").append(d.qualification).append("</div></td>")
              .append("<td class='p-3 text-teal-600 font-medium'>").append(d.specialization).append("<div class='text-[10px] text-slate-400'>").append(d.department).append("</div></td>")
              .append("<td class='p-3'>").append(d.phone).append("<br><span class='text-slate-400'>").append(d.email).append("</span></td>")
              .append("<td class='p-3'>").append(d.availableDays).append("<br><span class='text-slate-400'>").append(d.availableTime).append("</span></td>")
              .append("<td class='p-3 font-bold text-slate-900'>$").append(d.consultationFee).append("</td>")
              .append("<td class='p-3'>").append(d.active ? "<span class='bg-emerald-100 text-emerald-800 px-2 py-0.5 rounded-full font-bold'>Active</span>" : "<span class='bg-slate-100 text-slate-500 px-2 py-0.5 rounded-full'>Inactive</span>").append("</td>")
              .append("<td class='p-3 text-right'><form action='/admin/doctors/toggle' method='POST'><input type='hidden' name='doctorId' value='").append(d.id).append("'><button class='text-slate-600 hover:text-teal-600 border px-2 py-1 rounded-lg'>Toggle</button></form></td>")
              .append("</tr>");
        }
        sb.append("</tbody></table></div></div>");

        return adminLayout(admin, "doctors", sb.toString());
    }

    static String renderAdminPatients(User admin) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div><h1 class='text-xl font-extrabold text-slate-900'>Patient Master Records</h1><p class='text-xs text-slate-500'>Registered Patients Electronic Health Files</p></div>");

        sb.append("<div class='bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden'>")
          .append("<div class='overflow-x-auto'><table class='w-full text-left text-xs'>")
          .append("<thead class='bg-slate-50 text-slate-500 uppercase font-bold'><tr><th class='p-4'>ID</th><th class='p-4'>Patient Name</th><th class='p-4'>Contact</th><th class='p-4'>Blood Group</th><th class='p-4'>Address</th><th class='p-4'>Known Conditions</th></tr></thead>")
          .append("<tbody class='divide-y divide-slate-100'>");

        for (User u : users.values()) {
            if (!"PATIENT".equals(u.role())) continue;
            PatientProfile p = patientProfiles.getOrDefault(u.id(), new PatientProfile(u.id()));
            sb.append("<tr class='hover:bg-slate-50'>")
              .append("<td class='p-4 font-mono font-bold text-slate-400'>#PAT-").append(u.id()).append("</td>")
              .append("<td class='p-4 font-bold text-slate-900'>").append(u.fullName()).append("<div class='text-slate-400 font-normal'>@").append(u.username()).append("</div></td>")
              .append("<td class='p-4'>").append(u.email()).append("<br><span class='text-slate-400'>").append(u.phone()).append("</span></td>")
              .append("<td class='p-4 font-bold text-teal-700'>").append(p.bloodGroup).append("</td>")
              .append("<td class='p-4 text-slate-600'>").append(p.address).append("</td>")
              .append("<td class='p-4'><span class='bg-rose-50 text-rose-700 px-2 py-0.5 rounded font-mono text-[11px]'>").append(p.allergies != null ? p.allergies : "None").append("</span></td>")
              .append("</tr>");
        }
        sb.append("</tbody></table></div></div>");

        return adminLayout(admin, "patients", sb.toString());
    }

    static String renderAdminAppointments(User admin) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div><h1 class='text-xl font-extrabold text-slate-900'>Appointments Queue & Prescriptions</h1><p class='text-xs text-slate-500'>Review consultations and issue digital prescriptions</p></div>");

        sb.append("<div class='bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden'>")
          .append("<div class='overflow-x-auto'><table class='w-full text-left text-xs'>")
          .append("<thead class='bg-slate-50 text-slate-500 uppercase font-bold'><tr><th class='p-4'>ID</th><th class='p-4'>Patient</th><th class='p-4'>Doctor</th><th class='p-4'>Schedule</th><th class='p-4'>Symptoms</th><th class='p-4'>Status</th><th class='p-4 text-right'>Action</th></tr></thead>")
          .append("<tbody class='divide-y divide-slate-100'>");

        for (Appointment a : appointments) {
            sb.append("<tr class='hover:bg-slate-50'>")
              .append("<td class='p-4 font-mono font-bold text-slate-400'>#APT-").append(a.id).append("</td>")
              .append("<td class='p-4 font-bold text-slate-900'>").append(a.patientName).append("</td>")
              .append("<td class='p-4 text-slate-800 font-medium'>").append(a.doctorName).append("<div class='text-teal-600 text-[11px]'>").append(a.doctorSpecialty).append("</div></td>")
              .append("<td class='p-4'>").append(a.appointmentDate).append("<br><span class='text-slate-400'>").append(a.appointmentTime).append("</span></td>")
              .append("<td class='p-4 max-w-xs text-slate-600'>").append(a.symptoms).append("</td>")
              .append("<td class='p-4'>");
            if ("PENDING".equals(a.status)) sb.append("<span class='bg-amber-100 text-amber-800 px-2 py-0.5 rounded-full font-bold'>Pending</span>");
            else if ("APPROVED".equals(a.status)) sb.append("<span class='bg-teal-100 text-teal-800 px-2 py-0.5 rounded-full font-bold'>Approved</span>");
            else if ("COMPLETED".equals(a.status)) sb.append("<span class='bg-emerald-100 text-emerald-800 px-2 py-0.5 rounded-full font-bold'>Completed</span>");
            else sb.append("<span class='bg-rose-100 text-rose-800 px-2 py-0.5 rounded-full font-bold'>Cancelled</span>");
            sb.append("</td><td class='p-4 text-right'>");

            if ("PENDING".equals(a.status)) {
                sb.append("<form action='/admin/appointments/update' method='POST' class='inline mr-1'>")
                  .append("<input type='hidden' name='appointmentId' value='").append(a.id).append("'>")
                  .append("<input type='hidden' name='status' value='APPROVED'>")
                  .append("<button class='bg-teal-600 text-white px-2.5 py-1 rounded-lg font-bold'>Approve</button>")
                  .append("</form>")
                  .append("<form action='/admin/appointments/update' method='POST' class='inline'>")
                  .append("<input type='hidden' name='appointmentId' value='").append(a.id).append("'>")
                  .append("<input type='hidden' name='status' value='CANCELLED'>")
                  .append("<button class='bg-rose-100 text-rose-700 px-2.5 py-1 rounded-lg font-bold'>Decline</button>")
                  .append("</form>");
            } else if ("APPROVED".equals(a.status)) {
                // Prescribe Form inline
                sb.append("<details class='inline-block text-left'><summary class='cursor-pointer bg-indigo-600 text-white px-2.5 py-1 rounded-lg font-bold'>Prescribe & Complete</summary>")
                  .append("<div class='absolute right-10 bg-white border border-slate-200 p-4 rounded-xl shadow-xl w-80 text-xs mt-2 z-50'>")
                  .append("<form action='/admin/prescriptions/add' method='POST' class='space-y-2'>")
                  .append("<input type='hidden' name='appointmentId' value='").append(a.id).append("'>")
                  .append("<div><label class='font-bold block'>Diagnosis</label><input type='text' name='diagnosis' required placeholder='e.g. Acute Bronchitis' class='w-full px-2 py-1 border rounded'></div>")
                  .append("<div><label class='font-bold block'>Medicines & Dosage</label><textarea name='medicines' required rows='2' placeholder='1. Amoxicillin 500mg (3x/day)' class='w-full px-2 py-1 border rounded font-mono text-[11px]'></textarea></div>")
                  .append("<div><label class='font-bold block'>Instructions</label><textarea name='instructions' rows='1' placeholder='Rest, follow up in 7 days' class='w-full px-2 py-1 border rounded'></textarea></div>")
                  .append("<button type='submit' class='w-full py-1.5 bg-indigo-600 text-white rounded font-bold'>Save Prescription & Complete</button>")
                  .append("</form></div></details>");
            } else {
                sb.append("<span class='text-slate-400 font-medium'>Done</span>");
            }
            sb.append("</td></tr>");
        }
        sb.append("</tbody></table></div></div>");

        return adminLayout(admin, "appointments", sb.toString());
    }

    static String renderAdminBilling(User admin) {
        double paid = invoices.stream().filter(i -> "PAID".equals(i.status)).mapToDouble(i -> i.amount).sum();
        double pending = invoices.stream().filter(i -> "PENDING".equals(i.status)).mapToDouble(i -> i.amount).sum();

        StringBuilder sb = new StringBuilder();
        sb.append("<div><h1 class='text-xl font-extrabold text-slate-900'>Billing & Invoices</h1><p class='text-xs text-slate-500'>Financial settlements and receipts</p></div>");

        sb.append("<div class='grid grid-cols-2 gap-4'>")
          .append("<div class='bg-white p-5 rounded-2xl border border-emerald-200 shadow-sm'><div class='text-xs text-slate-400 font-bold uppercase'>Collected</div><div class='text-2xl font-extrabold text-emerald-600'>$").append(String.format("%.2f", paid)).append("</div></div>")
          .append("<div class='bg-white p-5 rounded-2xl border border-amber-200 shadow-sm'><div class='text-xs text-slate-400 font-bold uppercase'>Pending Collection</div><div class='text-2xl font-extrabold text-amber-600'>$").append(String.format("%.2f", pending)).append("</div></div>")
          .append("</div>");

        sb.append("<div class='bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden'>")
          .append("<div class='overflow-x-auto'><table class='w-full text-left text-xs'>")
          .append("<thead class='bg-slate-50 text-slate-500 uppercase font-bold'><tr><th class='p-4'>Invoice #</th><th class='p-4'>Patient</th><th class='p-4'>Description</th><th class='p-4'>Date</th><th class='p-4'>Amount</th><th class='p-4'>Method</th><th class='p-4'>Status</th><th class='p-4 text-right'>Action</th></tr></thead>")
          .append("<tbody class='divide-y divide-slate-100'>");

        for (Invoice inv : invoices) {
            sb.append("<tr class='hover:bg-slate-50'>")
              .append("<td class='p-4 font-mono font-bold text-slate-400'>#INV-").append(inv.id).append("</td>")
              .append("<td class='p-4 font-bold text-slate-900'>").append(inv.patientName).append("</td>")
              .append("<td class='p-4 text-slate-600'>").append(inv.description).append("</td>")
              .append("<td class='p-4 text-slate-500'>").append(inv.date).append("</td>")
              .append("<td class='p-4 font-bold text-slate-900'>$").append(String.format("%.2f", inv.amount)).append("</td>")
              .append("<td class='p-4 text-slate-500'>").append(inv.paymentMethod).append("</td>")
              .append("<td class='p-4'>").append("PAID".equals(inv.status) ? "<span class='bg-emerald-100 text-emerald-800 px-2 py-0.5 rounded font-bold'>PAID</span>" : "<span class='bg-amber-100 text-amber-800 px-2 py-0.5 rounded font-bold'>UNPAID</span>").append("</td>")
              .append("<td class='p-4 text-right'>");
            if ("PENDING".equals(inv.status)) {
                sb.append("<form action='/admin/billing/mark-paid' method='POST'><input type='hidden' name='invoiceId' value='").append(inv.id).append("'><button class='bg-emerald-600 text-white px-2.5 py-1 rounded-lg font-bold'>Mark Paid</button></form>");
            } else {
                sb.append("<span class='text-slate-400'>Settled</span>");
            }
            sb.append("</td></tr>");
        }
        sb.append("</tbody></table></div></div>");

        return adminLayout(admin, "billing", sb.toString());
    }

    // --- Patient Dashboard Pages ---
    static String patientLayout(User patient, String activeNav, String content) {
        long myApts = appointments.stream().filter(a -> a.patientId == patient.id() && ("PENDING".equals(a.status) || "APPROVED".equals(a.status))).count();
        long myBills = invoices.stream().filter(i -> i.patientId == patient.id() && "PENDING".equals(i.status)).count();

        return baseHead("Patient Portal") +
               "<div class='min-h-screen flex flex-col md:flex-row bg-slate-100'>" +
               "<aside class='w-full md:w-64 bg-teal-950 text-teal-100 p-6 flex flex-col justify-between'>" +
               "<div class='space-y-6'>" +
               "<div class='flex items-center space-x-3'>" +
               "<div class='w-9 h-9 rounded-xl bg-teal-500 text-white flex items-center justify-center font-bold text-lg'>+</div>" +
               "<div><span class='text-base font-bold text-white'>Care<span class='text-teal-400'>Pulse</span></span><span class='block text-[10px] text-teal-300 font-semibold uppercase'>Patient Portal</span></div>" +
               "</div>" +
               "<nav class='space-y-1 text-xs font-bold'>" +
               "<a href='/patient/dashboard' class='flex items-center space-x-2 px-3 py-2.5 rounded-xl " + (activeNav.equals("dashboard") ? "bg-teal-600 text-white" : "hover:bg-teal-900/60 text-teal-200") + "'><span>Dashboard</span></a>" +
               "<a href='/patient/book' class='flex items-center space-x-2 px-3 py-2.5 rounded-xl bg-gradient-to-r from-teal-500 to-cyan-500 text-white shadow'><span>Book Visit</span></a>" +
               "<a href='/patient/appointments' class='flex items-center justify-between px-3 py-2.5 rounded-xl " + (activeNav.equals("appointments") ? "bg-teal-600 text-white" : "hover:bg-teal-900/60 text-teal-200") + "'><span>My Appointments</span>" + (myApts > 0 ? "<span class='bg-teal-400 text-teal-950 text-[10px] px-2 py-0.5 rounded-full'>" + myApts + "</span>" : "") + "</a>" +
               "<a href='/patient/prescriptions' class='flex items-center space-x-2 px-3 py-2.5 rounded-xl " + (activeNav.equals("prescriptions") ? "bg-teal-600 text-white" : "hover:bg-teal-900/60 text-teal-200") + "'><span>Prescriptions</span></a>" +
               "<a href='/patient/bills' class='flex items-center justify-between px-3 py-2.5 rounded-xl " + (activeNav.equals("bills") ? "bg-teal-600 text-white" : "hover:bg-teal-900/60 text-teal-200") + "'><span>Invoices & Pay</span>" + (myBills > 0 ? "<span class='bg-amber-400 text-amber-950 text-[10px] px-2 py-0.5 rounded-full'>" + myBills + "</span>" : "") + "</a>" +
               "<a href='/patient/profile' class='flex items-center space-x-2 px-3 py-2.5 rounded-xl " + (activeNav.equals("profile") ? "bg-teal-600 text-white" : "hover:bg-teal-900/60 text-teal-200") + "'><span>Medical EHR</span></a>" +
               "</nav></div>" +
               "<div class='pt-6 border-t border-teal-900 text-xs'>" +
               "<div class='text-white font-bold truncate'>" + patient.fullName() + "</div>" +
               "<div class='text-[10px] text-teal-300 font-mono'>Patient ID: #" + patient.id() + "</div>" +
               "<div class='mt-3 flex gap-2'>" +
               "<a href='/demo-login?role=admin' class='text-[11px] bg-teal-900 hover:bg-teal-800 text-teal-200 px-2.5 py-1.5 rounded-lg'>Admin View &rarr;</a>" +
               "<a href='/logout' class='text-[11px] bg-rose-950 hover:bg-rose-900 text-rose-300 px-2.5 py-1.5 rounded-lg'>Logout</a>" +
               "</div></div></aside>" +
               "<main class='flex-1 p-6 sm:p-8 overflow-y-auto space-y-6'>" + content + "</main>" +
               "</div></body></html>";
    }

    static String renderPatientDashboard(User patient) {
        long myAptsCount = appointments.stream().filter(a -> a.patientId == patient.id() && ("PENDING".equals(a.status) || "APPROVED".equals(a.status))).count();
        long myRxCount = prescriptions.stream().filter(p -> p.patientId == patient.id()).count();
        long myBillsCount = invoices.stream().filter(i -> i.patientId == patient.id() && "PENDING".equals(i.status)).count();

        StringBuilder sb = new StringBuilder();
        sb.append("<div class='bg-gradient-to-r from-teal-600 to-cyan-600 p-6 sm:p-8 rounded-3xl text-white shadow-lg space-y-3'>")
          .append("<span class='text-xs font-bold uppercase tracking-wider bg-white/20 px-3 py-1 rounded-full'>Online Health Services</span>")
          .append("<h1 class='text-2xl sm:text-3xl font-extrabold'>Welcome, ").append(patient.fullName()).append("</h1>")
          .append("<p class='text-xs text-teal-100 max-w-lg'>Book clinic visits with certified doctors, view your prescribed medication schedules, and manage medical receipts securely.</p>")
          .append("<a href='/patient/book' class='inline-block px-5 py-2.5 bg-white text-teal-900 rounded-xl font-bold text-xs shadow hover:bg-teal-50'>+ Book Consultation Now</a>")
          .append("</div>");

        sb.append("<div class='grid grid-cols-1 sm:grid-cols-3 gap-4'>")
          .append("<div class='bg-white p-5 rounded-2xl border border-slate-200 shadow-sm'><div class='text-xs text-slate-400 font-bold uppercase'>Upcoming Consultations</div><div class='text-3xl font-extrabold text-teal-600 mt-1'>").append(myAptsCount).append("</div><a href='/patient/appointments' class='text-[11px] text-teal-700 font-bold mt-1 inline-block'>View visits &rarr;</a></div>")
          .append("<div class='bg-white p-5 rounded-2xl border border-slate-200 shadow-sm'><div class='text-xs text-slate-400 font-bold uppercase'>Active Prescriptions</div><div class='text-3xl font-extrabold text-cyan-600 mt-1'>").append(myRxCount).append("</div><a href='/patient/prescriptions' class='text-[11px] text-cyan-700 font-bold mt-1 inline-block'>View medications &rarr;</a></div>")
          .append("<div class='bg-white p-5 rounded-2xl border border-slate-200 shadow-sm'><div class='text-xs text-slate-400 font-bold uppercase'>Pending Invoices</div><div class='text-3xl font-extrabold text-amber-600 mt-1'>").append(myBillsCount).append("</div><a href='/patient/bills' class='text-[11px] text-amber-700 font-bold mt-1 inline-block'>Settle bill &rarr;</a></div>")
          .append("</div>");

        // My Recent Appointments
        sb.append("<div class='bg-white rounded-2xl border border-slate-200 shadow-sm p-5 space-y-4'>")
          .append("<div class='flex justify-between items-center font-bold text-sm text-slate-900 border-b pb-3'><span>My Consultations</span><a href='/patient/appointments' class='text-xs text-teal-600'>View All &rarr;</a></div>");

        boolean hasApt = false;
        for (Appointment a : appointments) {
            if (a.patientId == patient.id()) {
                hasApt = true;
                sb.append("<div class='flex justify-between items-center p-3 rounded-xl bg-slate-50 border border-slate-100 text-xs'>")
                  .append("<div><div class='font-bold text-slate-900'>").append(a.doctorName).append(" <span class='text-teal-600 font-normal'>(").append(a.doctorSpecialty).append(")</span></div>")
                  .append("<div class='text-slate-400'>Date: ").append(a.appointmentDate).append(" &bull; Time: ").append(a.appointmentTime).append("</div></div>")
                  .append("<div>");
                if ("PENDING".equals(a.status)) sb.append("<span class='bg-amber-100 text-amber-800 px-2 py-0.5 rounded-full font-bold'>Pending Approval</span>");
                else if ("APPROVED".equals(a.status)) sb.append("<span class='bg-teal-100 text-teal-800 px-2 py-0.5 rounded-full font-bold'>Confirmed</span>");
                else if ("COMPLETED".equals(a.status)) sb.append("<span class='bg-emerald-100 text-emerald-800 px-2 py-0.5 rounded-full font-bold'>Completed</span>");
                else sb.append("<span class='bg-rose-100 text-rose-800 px-2 py-0.5 rounded-full font-bold'>Cancelled</span>");
                sb.append("</div></div>");
            }
        }
        if (!hasApt) {
            sb.append("<p class='text-slate-400 text-xs'>No appointments booked yet. <a href='/patient/book' class='text-teal-600 font-bold underline'>Schedule your first visit.</a></p>");
        }
        sb.append("</div>");

        return patientLayout(patient, "dashboard", sb.toString());
    }

    static String renderPatientBookAppointment(User patient) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div><h1 class='text-xl font-extrabold text-slate-900'>Book Medical Consultation</h1><p class='text-xs text-slate-500'>Choose your specialist physician and time</p></div>");

        sb.append("<div class='bg-white p-6 sm:p-8 rounded-3xl border border-slate-200 shadow-sm max-w-2xl'>")
          .append("<form action='/patient/book' method='POST' class='space-y-4 text-xs'>")
          .append("<div><label class='font-bold block mb-1'>1. Select Doctor *</label><select name='doctorId' required class='w-full px-3 py-2.5 border rounded-xl bg-slate-50 font-medium'>");
        for (Doctor d : doctors) {
            if (d.active) {
                sb.append("<option value='").append(d.id).append("'>").append(d.name).append(" — ").append(d.specialization).append(" ($").append(d.consultationFee).append(")</option>");
            }
        }
        sb.append("</select></div>")
          .append("<div class='grid sm:grid-cols-2 gap-3'>")
          .append("<div><label class='font-bold block mb-1'>2. Date *</label><input type='date' name='appointmentDate' required value='").append(LocalDate.now().plusDays(1)).append("' class='w-full px-3 py-2 border rounded-xl bg-slate-50'></div>")
          .append("<div><label class='font-bold block mb-1'>3. Time Slot *</label><select name='appointmentTime' class='w-full px-3 py-2 border rounded-xl bg-slate-50'><option>09:00 AM</option><option>10:30 AM</option><option>01:30 PM</option><option>03:00 PM</option><option>04:30 PM</option></select></div>")
          .append("</div>")
          .append("<div><label class='font-bold block mb-1'>4. Symptoms & Health Concerns *</label><textarea name='symptoms' required rows='3' placeholder='Describe symptoms, duration, current medicines...' class='w-full px-3 py-2 border rounded-xl bg-slate-50'></textarea></div>")
          .append("<div class='bg-teal-50 text-teal-800 p-3 rounded-xl'>Notice: Submitting will generate a consultation request and invoice on your file.</div>")
          .append("<button type='submit' class='w-full py-3 bg-teal-600 text-white font-bold rounded-xl shadow'>Confirm Appointment Booking &rarr;</button>")
          .append("</form></div>");

        return patientLayout(patient, "book", sb.toString());
    }

    static String renderPatientAppointments(User patient) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div class='flex justify-between items-center'><div><h1 class='text-xl font-extrabold text-slate-900'>My Consultations</h1><p class='text-xs text-slate-500'>History and live status</p></div><a href='/patient/book' class='px-3 py-1.5 bg-teal-600 text-white rounded-xl text-xs font-bold'>+ Book Visit</a></div>");

        sb.append("<div class='bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden'>")
          .append("<div class='overflow-x-auto'><table class='w-full text-left text-xs'>")
          .append("<thead class='bg-slate-50 text-slate-500 uppercase font-bold'><tr><th class='p-4'>Doctor</th><th class='p-4'>Date & Time</th><th class='p-4'>Symptoms</th><th class='p-4'>Notes / Feedback</th><th class='p-4'>Status</th><th class='p-4 text-right'>Action</th></tr></thead>")
          .append("<tbody class='divide-y divide-slate-100'>");

        boolean any = false;
        for (Appointment a : appointments) {
            if (a.patientId == patient.id()) {
                any = true;
                sb.append("<tr class='hover:bg-slate-50'>")
                  .append("<td class='p-4 font-bold text-slate-900'>").append(a.doctorName).append("<div class='text-teal-600 text-[11px] font-normal'>").append(a.doctorSpecialty).append("</div></td>")
                  .append("<td class='p-4'>").append(a.appointmentDate).append("<br><span class='text-slate-400'>").append(a.appointmentTime).append("</span></td>")
                  .append("<td class='p-4 text-slate-600 max-w-xs'>").append(a.symptoms).append("</td>")
                  .append("<td class='p-4 text-slate-500 italic max-w-xs'>").append(a.doctorNotes != null && !a.doctorNotes.isBlank() ? a.doctorNotes : "Awaiting review...").append("</td>")
                  .append("<td class='p-4'>");
                if ("PENDING".equals(a.status)) sb.append("<span class='bg-amber-100 text-amber-800 px-2 py-0.5 rounded-full font-bold'>Pending Approval</span>");
                else if ("APPROVED".equals(a.status)) sb.append("<span class='bg-teal-100 text-teal-800 px-2 py-0.5 rounded-full font-bold'>Confirmed</span>");
                else if ("COMPLETED".equals(a.status)) sb.append("<span class='bg-emerald-100 text-emerald-800 px-2 py-0.5 rounded-full font-bold'>Completed</span>");
                else sb.append("<span class='bg-rose-100 text-rose-800 px-2 py-0.5 rounded-full font-bold'>Cancelled</span>");
                sb.append("</td><td class='p-4 text-right'>");
                if ("PENDING".equals(a.status)) {
                    sb.append("<form action='/patient/appointments/cancel' method='POST'><input type='hidden' name='appointmentId' value='").append(a.id).append("'><button class='bg-rose-50 text-rose-700 px-2.5 py-1 rounded-lg font-bold border border-rose-200'>Cancel</button></form>");
                } else {
                    sb.append("<span class='text-slate-400'>Locked</span>");
                }
                sb.append("</td></tr>");
            }
        }
        if (!any) {
            sb.append("<tr><td colspan='6' class='p-8 text-center text-slate-400'>No appointments found. <a href='/patient/book' class='text-teal-600 font-bold'>Book now</a></td></tr>");
        }
        sb.append("</tbody></table></div></div>");

        return patientLayout(patient, "appointments", sb.toString());
    }

    static String renderPatientPrescriptions(User patient) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div><h1 class='text-xl font-extrabold text-slate-900'>My Medical Prescriptions</h1><p class='text-xs text-slate-500'>Physician digital medicine orders and directions</p></div>");

        sb.append("<div class='grid sm:grid-cols-2 gap-4'>");
        boolean any = false;
        for (Prescription rx : prescriptions) {
            if (rx.patientId == patient.id()) {
                any = true;
                sb.append("<div class='bg-white p-6 rounded-2xl border border-slate-200 shadow-sm space-y-3 text-xs'>")
                  .append("<div class='flex justify-between items-start border-b pb-2'>")
                  .append("<div><span class='bg-teal-50 text-teal-700 px-2 py-0.5 rounded-full font-bold text-[10px]'>Rx Official</span><div class='font-bold text-slate-900 text-sm mt-1'>").append(rx.diagnosis).append("</div><div class='text-slate-400 text-[11px]'>Physician: ").append(rx.doctorName).append("</div></div>")
                  .append("<span class='text-slate-400 font-mono'>").append(rx.date).append("</span>")
                  .append("</div>")
                  .append("<div><div class='font-bold text-slate-600 uppercase text-[10px]'>Medications & Schedule:</div><pre class='bg-slate-50 p-3 rounded-xl border text-slate-800 font-mono text-[11px] mt-1 whitespace-pre-line'>").append(rx.medicines).append("</pre></div>")
                  .append("<div><div class='font-bold text-slate-600 uppercase text-[10px]'>Directions:</div><p class='text-slate-500 italic mt-0.5'>").append(rx.instructions).append("</p></div>")
                  .append("<div class='pt-2 border-t text-right'><button onclick='window.print()' class='text-teal-600 font-bold hover:underline'>Print Rx &darr;</button></div>")
                  .append("</div>");
            }
        }
        if (!any) {
            sb.append("<div class='sm:col-span-2 bg-white p-8 rounded-2xl border text-center text-slate-400 text-xs'>No active prescriptions found on record.</div>");
        }
        sb.append("</div>");

        return patientLayout(patient, "prescriptions", sb.toString());
    }

    static String renderPatientBills(User patient) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div><h1 class='text-xl font-extrabold text-slate-900'>Invoices & Payments</h1><p class='text-xs text-slate-500'>Review and settle consultation fees online</p></div>");

        sb.append("<div class='bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden'>")
          .append("<div class='overflow-x-auto'><table class='w-full text-left text-xs'>")
          .append("<thead class='bg-slate-50 text-slate-500 uppercase font-bold'><tr><th class='p-4'>Invoice #</th><th class='p-4'>Service</th><th class='p-4'>Date</th><th class='p-4'>Amount</th><th class='p-4'>Method</th><th class='p-4'>Status</th><th class='p-4 text-right'>Action</th></tr></thead>")
          .append("<tbody class='divide-y divide-slate-100'>");

        boolean any = false;
        for (Invoice inv : invoices) {
            if (inv.patientId == patient.id()) {
                any = true;
                sb.append("<tr class='hover:bg-slate-50'>")
                  .append("<td class='p-4 font-mono font-bold text-slate-400'>#INV-").append(inv.id).append("</td>")
                  .append("<td class='p-4 font-bold text-slate-800'>").append(inv.description).append("</td>")
                  .append("<td class='p-4 text-slate-500'>").append(inv.date).append("</td>")
                  .append("<td class='p-4 font-bold text-slate-900'>$").append(String.format("%.2f", inv.amount)).append("</td>")
                  .append("<td class='p-4 text-slate-500'>").append(inv.paymentMethod).append("</td>")
                  .append("<td class='p-4'>").append("PAID".equals(inv.status) ? "<span class='bg-emerald-100 text-emerald-800 px-2 py-0.5 rounded font-bold'>PAID</span>" : "<span class='bg-amber-100 text-amber-800 px-2 py-0.5 rounded font-bold'>UNPAID</span>").append("</td>")
                  .append("<td class='p-4 text-right'>");
                if ("PENDING".equals(inv.status)) {
                    sb.append("<form action='/patient/bills/pay' method='POST'><input type='hidden' name='invoiceId' value='").append(inv.id).append("'><button class='bg-teal-600 hover:bg-teal-700 text-white px-3 py-1.5 rounded-xl font-bold shadow text-xs'>Pay Now ($").append(inv.amount).append(")</button></form>");
                } else {
                    sb.append("<span class='text-emerald-600 font-bold'>✓ Receipt Settled</span>");
                }
                sb.append("</td></tr>");
            }
        }
        if (!any) {
            sb.append("<tr><td colspan='7' class='p-8 text-center text-slate-400'>No invoices on record.</td></tr>");
        }
        sb.append("</tbody></table></div></div>");

        return patientLayout(patient, "bills", sb.toString());
    }

    static String renderPatientProfile(User patient, PatientProfile prof) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div><h1 class='text-xl font-extrabold text-slate-900'>Electronic Health Record (EHR)</h1><p class='text-xs text-slate-500'>Manage your biological profile, blood group, allergies</p></div>");

        sb.append("<div class='bg-white p-6 sm:p-8 rounded-3xl border border-slate-200 shadow-sm max-w-2xl'>")
          .append("<form action='/patient/profile' method='POST' class='space-y-4 text-xs'>")
          .append("<div class='grid sm:grid-cols-2 gap-3'>")
          .append("<div><label class='font-bold block mb-1'>Full Name</label><input type='text' disabled value='").append(patient.fullName()).append("' class='w-full px-3 py-2 border rounded-xl bg-slate-100 text-slate-500'></div>")
          .append("<div><label class='font-bold block mb-1'>Account Email</label><input type='email' disabled value='").append(patient.email()).append("' class='w-full px-3 py-2 border rounded-xl bg-slate-100 text-slate-500'></div>")
          .append("</div>")
          .append("<div class='grid sm:grid-cols-2 gap-3'>")
          .append("<div><label class='font-bold block mb-1'>Blood Group</label><select name='bloodGroup' class='w-full px-3 py-2 border rounded-xl bg-slate-50'>")
          .append("<option ").append("O+".equals(prof.bloodGroup) ? "selected" : "").append(">O+</option>")
          .append("<option ").append("O-".equals(prof.bloodGroup) ? "selected" : "").append(">O-</option>")
          .append("<option ").append("A+".equals(prof.bloodGroup) ? "selected" : "").append(">A+</option>")
          .append("<option ").append("B+".equals(prof.bloodGroup) ? "selected" : "").append(">B+</option>")
          .append("<option ").append("AB+".equals(prof.bloodGroup) ? "selected" : "").append(">AB+</option>")
          .append("</select></div>")
          .append("<div><label class='font-bold block mb-1'>Gender</label><select name='gender' class='w-full px-3 py-2 border rounded-xl bg-slate-50'><option>Male</option><option>Female</option><option>Other</option></select></div>")
          .append("</div>")
          .append("<div><label class='font-bold block mb-1'>Emergency Phone</label><input type='tel' name='emergencyContact' value='").append(prof.emergencyContact).append("' class='w-full px-3 py-2 border rounded-xl bg-slate-50'></div>")
          .append("<div><label class='font-bold block mb-1'>Home Address</label><input type='text' name='address' value='").append(prof.address).append("' class='w-full px-3 py-2 border rounded-xl bg-slate-50'></div>")
          .append("<div><label class='font-bold block mb-1'>Known Allergies</label><input type='text' name='allergies' value='").append(prof.allergies).append("' class='w-full px-3 py-2 border rounded-xl bg-slate-50'></div>")
          .append("<div><label class='font-bold block mb-1'>Chronic Conditions</label><input type='text' name='existingConditions' value='").append(prof.existingConditions).append("' class='w-full px-3 py-2 border rounded-xl bg-slate-50'></div>")
          .append("<button type='submit' class='px-6 py-2.5 bg-teal-600 text-white font-bold rounded-xl shadow'>Save EHR Profile</button>")
          .append("</form></div>");

        return patientLayout(patient, "profile", sb.toString());
    }

    // --- Helper Utilities ---
    static void sendHtml(HttpExchange exchange, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
    }

    static User getSessionUser(HttpExchange exchange) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader != null) {
            for (String pair : cookieHeader.split(";")) {
                String[] kv = pair.trim().split("=", 2);
                if (kv.length == 2 && "SESSIONID".equals(kv[0])) {
                    return sessions.get(kv[1]);
                }
            }
        }
        return null;
    }

    static void setCookie(HttpExchange exchange, String key, String val) {
        exchange.getResponseHeaders().add("Set-Cookie", key + "=" + val + "; Path=/; HttpOnly");
    }

    static void removeCookie(HttpExchange exchange, String key) {
        exchange.getResponseHeaders().add("Set-Cookie", key + "=; Path=/; Max-Age=0; HttpOnly");
    }

    static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isBlank()) return map;
        for (String param : query.split("&")) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2) {
                map.put(urlDecode(kv[0]), urlDecode(kv[1]));
            }
        }
        return map;
    }

    static Map<String, String> parseForm(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return parseQuery(body);
    }

    static String urlDecode(String s) {
        try { return URLDecoder.decode(s, StandardCharsets.UTF_8.name()); }
        catch (UnsupportedEncodingException e) { return s; }
    }
}
