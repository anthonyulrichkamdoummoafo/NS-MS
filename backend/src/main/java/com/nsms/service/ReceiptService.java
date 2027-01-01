package com.nsms.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.nsms.domain.Payment;
import com.nsms.error.ApiException;
import com.nsms.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReceiptService {

    private static final DateTimeFormatter DT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final PaymentRepository paymentRepository;

    public ReceiptService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public byte[] receiptForPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (payment.getCancelledAt() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "This payment was cancelled, so it has no receipt");
        }
        return buildPdf(List.of(payment), "Payment receipt #" + payment.getId());
    }

    @Transactional(readOnly = true)
    public byte[] receiptsForStudent(Long studentId, Long academicYearId) {
        List<Payment> payments = academicYearId == null
                ? paymentRepository.findByStudentIdOrderByPaidAtDesc(studentId)
                : paymentRepository.findByStudentIdAndAcademicYearIdOrderByPaidAtDesc(studentId, academicYearId);
        payments = payments.stream().filter(p -> p.getCancelledAt() == null).toList();
        if (payments.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No payments found for this pupil");
        }
        String title = academicYearId == null
                ? "All payment receipts"
                : "Payment receipts: " + payments.get(0).getAcademicYear().getCode();
        return buildPdf(payments, title);
    }

    private byte[] buildPdf(List<Payment> payments, String title) {
        try {
            Document document = new Document(PageSize.A4, 48, 48, 48, 48);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.DARK_GRAY);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font small = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.GRAY);

            document.add(new Paragraph("NS-MS School", titleFont));
            document.add(new Paragraph(title, bodyFont));
            document.add(Chunk.NEWLINE);

            Payment first = payments.get(0);
            document.add(new Paragraph("Pupil: " + first.getStudent().getLastName() + " "
                    + first.getStudent().getFirstName(), labelFont));
            document.add(new Paragraph("Student ID: " + first.getStudent().getStudentNumber(), bodyFont));
            document.add(Chunk.NEWLINE);

            for (Payment payment : payments) {
                PdfPTable table = new PdfPTable(2);
                table.setWidthPercentage(100);
                table.setWidths(new float[]{1.2f, 2.2f});
                addRow(table, "Receipt No.", String.valueOf(payment.getId()), labelFont, bodyFont);
                addRow(table, "Date", DT.format(payment.getPaidAt()), labelFont, bodyFont);
                addRow(table, "Academic year", payment.getAcademicYear().getCode(), labelFont, bodyFont);
                addRow(table, "Category", payment.getFeeCategory().getName(), labelFont, bodyFont);
                addRow(table, "Amount paid", payment.getAmount() + " " + payment.getCurrency(), labelFont, bodyFont);
                addRow(table, "Method", payment.getMethod() != null ? payment.getMethod() : "-", labelFont, bodyFont);
                addRow(table, "Note", payment.getNote() != null ? payment.getNote() : "-", labelFont, bodyFont);
                addRow(table, "Recorded by", payment.getRecordedBy() != null ? payment.getRecordedBy() : "-", labelFont, bodyFont);
                document.add(table);
                document.add(new Paragraph("Thank you for your payment.", small));
                document.add(Chunk.NEWLINE);
                document.add(Chunk.NEWLINE);
            }

            document.close();
            return out.toByteArray();
        } catch (DocumentException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate receipt PDF");
        }
    }

    private void addRow(PdfPTable table, String label, String value, Font labelFont, Font bodyFont) {
        PdfPCell left = new PdfPCell(new Phrase(label, labelFont));
        left.setBorder(Rectangle.BOTTOM);
        left.setPadding(6);
        PdfPCell right = new PdfPCell(new Phrase(value, bodyFont));
        right.setBorder(Rectangle.BOTTOM);
        right.setPadding(6);
        table.addCell(left);
        table.addCell(right);
    }
}
