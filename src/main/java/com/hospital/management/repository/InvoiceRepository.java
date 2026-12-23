package com.hospital.management.repository;

import com.hospital.management.model.Invoice;
import com.hospital.management.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findByPatientOrderByInvoiceDateDesc(User patient);
    List<Invoice> findAllByOrderByInvoiceDateDesc();
    
    @Query("SELECT COALESCE(SUM(i.amount), 0.0) FROM Invoice i WHERE i.paymentStatus = 'PAID'")
    double sumPaidRevenue();

    @Query("SELECT COALESCE(SUM(i.amount), 0.0) FROM Invoice i WHERE i.paymentStatus = 'PENDING'")
    double sumPendingRevenue();
}
