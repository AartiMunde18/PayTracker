
package com.paytrack.recurring;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RecurringInvoiceTemplateRepository
        extends JpaRepository<RecurringInvoiceTemplate, Long> {

}
