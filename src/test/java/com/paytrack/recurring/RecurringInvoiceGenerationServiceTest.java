
package com.paytrack.recurring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.paytrack.invoice.Invoice;
import com.paytrack.invoice.InvoiceCalculationService;
import com.paytrack.invoice.InvoiceRepository;

class RecurringInvoiceGenerationServiceTest {

    @Test
    void shouldGenerateInvoiceOnScheduledDay() {

        RecurringInvoiceTemplate template =
                new RecurringInvoiceTemplate();

        template.setCustomerName("ABC Supplies");
        template.setCurrency("INR");
        template.setIssueDay(4);

        RecurringInvoiceTemplateLine line =
                new RecurringInvoiceTemplateLine();

        line.setDescription("Laptop");
        line.setQuantity(new BigDecimal("2"));
        line.setUnitPrice(new BigDecimal("50000"));
        line.setDiscountPercent(new BigDecimal("10"));

        template.addLine(line);

        RecurringInvoiceTemplateRepository templateRepository =
                mock(RecurringInvoiceTemplateRepository.class);

        RecurringInvoiceRunRepository runRepository =
                mock(RecurringInvoiceRunRepository.class);

        InvoiceRepository invoiceRepository =
                mock(InvoiceRepository.class);

        when(templateRepository.findAll())
                .thenReturn(List.of(template));

        when(runRepository.existsByTemplateIdAndBillingPeriod(
                any(), eq("2026-12")))
                .thenReturn(false);

        when(invoiceRepository.save(any(Invoice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecurringInvoiceGenerationService service =
                new RecurringInvoiceGenerationService(
                        templateRepository,
                        runRepository,
                        invoiceRepository,
                        new InvoiceCalculationService()
                );

        int generated = service.processDueTemplates(
                LocalDate.of(2026, 12, 4)
        );

        assertEquals(1, generated);

        ArgumentCaptor<Invoice> invoiceCaptor =
                ArgumentCaptor.forClass(Invoice.class);

        verify(invoiceRepository, times(1))
                .save(invoiceCaptor.capture());

        Invoice generatedInvoice = invoiceCaptor.getValue();

        assertEquals("ABC Supplies", generatedInvoice.getCustomerName());
        assertEquals("INR", generatedInvoice.getCurrency());

        assertEquals(
                0,
                new BigDecimal("90000").compareTo(
                        generatedInvoice.getTotal()
                )
        );

        assertEquals(1, generatedInvoice.getLines().size());

        verify(runRepository, times(1))
                .save(any(RecurringInvoiceRun.class));
    }

    @Test
    void shouldNotGenerateDuplicateInvoiceForSameMonth() {

        RecurringInvoiceTemplate template =
                new RecurringInvoiceTemplate();

        template.setCustomerName("ABC Supplies");
        template.setCurrency("INR");
        template.setIssueDay(4);

        RecurringInvoiceTemplateLine line =
                new RecurringInvoiceTemplateLine();

        line.setDescription("Laptop");
        line.setQuantity(new BigDecimal("2"));
        line.setUnitPrice(new BigDecimal("50000"));
        line.setDiscountPercent(new BigDecimal("10"));

        template.addLine(line);

        RecurringInvoiceTemplateRepository templateRepository =
                mock(RecurringInvoiceTemplateRepository.class);

        RecurringInvoiceRunRepository runRepository =
                mock(RecurringInvoiceRunRepository.class);

        InvoiceRepository invoiceRepository =
                mock(InvoiceRepository.class);

        when(templateRepository.findAll())
                .thenReturn(List.of(template));

        when(runRepository.existsByTemplateIdAndBillingPeriod(
                any(), eq("2026-12")))
                .thenReturn(true);

        RecurringInvoiceGenerationService service =
                new RecurringInvoiceGenerationService(
                        templateRepository,
                        runRepository,
                        invoiceRepository,
                        new InvoiceCalculationService()
                );

        int generated = service.processDueTemplates(
                LocalDate.of(2026, 12, 4)
        );

        assertEquals(0, generated);

        verify(invoiceRepository, never())
                .save(any(Invoice.class));

        verify(runRepository, never())
                .save(any(RecurringInvoiceRun.class));
    }

    @Test
    void shouldGenerateInvoiceOnLastDayOfFebruaryWhenIssueDayIs31() {

        RecurringInvoiceTemplate template =
                new RecurringInvoiceTemplate();

        template.setCustomerName("ABC Supplies");
        template.setCurrency("INR");
        template.setIssueDay(31);

        RecurringInvoiceTemplateLine line =
                new RecurringInvoiceTemplateLine();

        line.setDescription("Laptop");
        line.setQuantity(new BigDecimal("1"));
        line.setUnitPrice(new BigDecimal("50000"));
        line.setDiscountPercent(new BigDecimal("0"));

        template.addLine(line);

        RecurringInvoiceTemplateRepository templateRepository =
                mock(RecurringInvoiceTemplateRepository.class);

        RecurringInvoiceRunRepository runRepository =
                mock(RecurringInvoiceRunRepository.class);

        InvoiceRepository invoiceRepository =
                mock(InvoiceRepository.class);

        when(templateRepository.findAll())
                .thenReturn(List.of(template));

        when(runRepository.existsByTemplateIdAndBillingPeriod(
                any(), eq("2026-02")))
                .thenReturn(false);

        when(invoiceRepository.save(any(Invoice.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecurringInvoiceGenerationService service =
                new RecurringInvoiceGenerationService(
                        templateRepository,
                        runRepository,
                        invoiceRepository,
                        new InvoiceCalculationService()
                );

        int generated = service.processDueTemplates(
                LocalDate.of(2026, 2, 28)
        );

        assertEquals(1, generated);

        verify(invoiceRepository, times(1))
                .save(any(Invoice.class));
    }
}
