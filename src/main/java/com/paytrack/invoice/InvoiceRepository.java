package com.paytrack.invoice;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository("invoiceDraftRepository")
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
}