
package com.paytrack.recurring;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.paytrack.invoice.Invoice;
import com.paytrack.invoice.InvoiceCalculationService;
import com.paytrack.invoice.InvoiceLine;
import com.paytrack.invoice.InvoiceRepository;

@Service
public class RecurringInvoiceGenerationService {

    private final RecurringInvoiceTemplateRepository templateRepository;
    private final RecurringInvoiceRunRepository runRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceCalculationService calculationService;

    public RecurringInvoiceGenerationService(
            RecurringInvoiceTemplateRepository templateRepository,
            RecurringInvoiceRunRepository runRepository,
            InvoiceRepository invoiceRepository,
            InvoiceCalculationService calculationService) {

        this.templateRepository = templateRepository;
        this.runRepository = runRepository;
        this.invoiceRepository = invoiceRepository;
        this.calculationService = calculationService;
    }

    @Transactional
    public int processDueTemplates(LocalDate today) {

        List<RecurringInvoiceTemplate> templates =
                templateRepository.findAll();

        int generatedCount = 0;

        String billingPeriod = YearMonth.from(today).toString();

        for (RecurringInvoiceTemplate template : templates) {

            if (!template.isActive()) {
                continue;
            }

            int issueDay = Math.min(
                    template.getIssueDay(),
                    today.lengthOfMonth()
            );

            if (today.getDayOfMonth() != issueDay) {
                continue;
            }

            if (runRepository.existsByTemplateIdAndBillingPeriod(
                    template.getId(), billingPeriod)) {
                continue;
            }

            Invoice invoice = new Invoice();

            invoice.setCustomerName(template.getCustomerName());
            invoice.setCurrency(template.getCurrency());
            invoice.setCreatedAt(LocalDateTime.now());

            for (RecurringInvoiceTemplateLine templateLine
                    : template.getLines()) {

                InvoiceLine invoiceLine = new InvoiceLine();

                invoiceLine.setDescription(
                        templateLine.getDescription());

                invoiceLine.setQuantity(
                        templateLine.getQuantity());

                invoiceLine.setUnitPrice(
                        templateLine.getUnitPrice());

                invoiceLine.setDiscountPercent(
                        templateLine.getDiscountPercent());

                invoiceLine.setCurrency(template.getCurrency());

                invoiceLine.setLineTotal(
                        calculationService.calculateLineTotal(
                                templateLine.getQuantity(),
                                templateLine.getUnitPrice(),
                                templateLine.getDiscountPercent()
                        )
                );

                invoice.addLine(invoiceLine);
            }

            java.math.BigDecimal total = template.getLines()
                    .stream()
                    .map(line -> calculationService.calculateLineTotal(
                            line.getQuantity(),
                            line.getUnitPrice(),
                            line.getDiscountPercent()
                    ))
                    .reduce(
                            java.math.BigDecimal.ZERO,
                            java.math.BigDecimal::add
                    );

            invoice.setTotal(total);

            Invoice savedInvoice = invoiceRepository.save(invoice);

            RecurringInvoiceRun run = new RecurringInvoiceRun();

            run.setTemplate(template);
            run.setBillingPeriod(billingPeriod);
            run.setGeneratedInvoiceId(savedInvoice.getId());
            run.setGeneratedAt(LocalDateTime.now());

            runRepository.save(run);

            generatedCount++;
        }

        return generatedCount;
    }
}
