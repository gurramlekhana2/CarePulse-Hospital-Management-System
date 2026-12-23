package com.hospital.management.service;

import com.hospital.management.model.Invoice;
import com.hospital.management.model.User;
import com.hospital.management.repository.InvoiceRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class BillingService {

    private final InvoiceRepository invoiceRepository;

    public BillingService(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    public List<Invoice> getAllInvoices() {
        return invoiceRepository.findAllByOrderByInvoiceDateDesc();
    }

    public List<Invoice> getInvoicesByPatient(User patient) {
        return invoiceRepository.findByPatientOrderByInvoiceDateDesc(patient);
    }

    public Optional<Invoice> getInvoiceById(Long id) {
        return invoiceRepository.findById(id);
    }

    public void markAsPaid(Long invoiceId, String paymentMethod) {
        invoiceRepository.findById(invoiceId).ifPresent(invoice -> {
            invoice.setPaymentStatus("PAID");
            invoice.setPaymentMethod(paymentMethod != null && !paymentMethod.isBlank() ? paymentMethod : "Online / Cash");
            invoiceRepository.save(invoice);
        });
    }

    public double getTotalPaidRevenue() {
        return invoiceRepository.sumPaidRevenue();
    }

    public double getTotalPendingRevenue() {
        return invoiceRepository.sumPendingRevenue();
    }
}
