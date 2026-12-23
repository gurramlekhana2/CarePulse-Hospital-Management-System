# CarePulse — Hospital Management System (Java)

A complete Hospital Management System with **Dual Dashboards (Admin & Patient)** written in **Java 17**.

---

## ⚡ Instant 1-Click Run (Zero Maven Required!)

You **do NOT need Maven** to run this system! We provided a self-contained Pure Java server that runs directly with the Java 17 you already have installed.

### Method 1: Double-Click (Easiest)
1. Open File Explorer to:
   `C:\Users\user\.gemini\antigravity\scratch\hospital-management-system`
2. **Double-click `run.bat`**.
3. It will compile and open [http://localhost:8080](http://localhost:8080) automatically in your browser!

### Method 2: From PowerShell / CMD
In your PowerShell window:
```powershell
cd C:\Users\user\.gemini\antigravity\scratch\hospital-management-system
java HospitalApp.java
```
Or:
```powershell
.\run.ps1
```

Then open your browser to **[http://localhost:8080](http://localhost:8080)**.

---

## 🔐 Pre-Seeded Demo Logins

| Dashboard / Role | Username | Password | Features |
| :--- | :--- | :--- | :--- |
| **Admin Dashboard** | `admin` | `admin123` | Doctor management, patient EHR records, approve/decline appointments, issue prescriptions, billing & payments |
| **Patient Dashboard** | `john_doe` | `patient123` | Book doctor appointments, view consultations, read doctor prescriptions, pay medical bills online, edit EHR profile |

*(The login screen also has **1-Click Instant Demo Login** buttons so you can test both dashboards in seconds!)*

---

## 🌟 What is Included in the Dashboards

### 🛡️ Admin Dashboard (`/admin/dashboard`)
* **Overview Stats**: Real-time counter of total patients, active doctors, pending appointments, collected revenue, and outstanding invoices.
* **Doctors Management (`/admin/doctors`)**: Add new specialist doctors with consultation fees, departments, and consultation hours. Toggle active/inactive status.
* **Patient EHR Directory (`/admin/patients`)**: View all registered patient files, contact details, blood groups, and known allergies.
* **Appointments Queue (`/admin/appointments`)**: Approve pending consultation bookings, decline, or click **Prescribe & Complete** to issue official digital prescriptions.
* **Billing & Receipts (`/admin/billing`)**: Track invoices and mark patient cash/reception payments as settled.

### 🧑‍⚕️ Patient Dashboard (`/patient/dashboard`)
* **Personalized Health Hub**: View upcoming consultations counter, active prescriptions, and unpaid bills.
* **Book Consultation (`/patient/book`)**: Select specialist physician, choose date & time slot, submit symptoms.
* **My Appointments (`/patient/appointments`)**: Live status (`Pending Approval`, `Confirmed`, `Completed`, `Cancelled`) with one-click cancellation.
* **Digital Prescriptions (`/patient/prescriptions`)**: View prescribed medicines, dosages, and clinical advice with printable prescription format.
* **Invoices & Online Pay (`/patient/bills`)**: 1-Click **Pay Now** to settle consultation bills online.
* **Electronic Health Profile (`/patient/profile`)**: Manage your blood group, emergency contact, known drug allergies, and chronic conditions.
