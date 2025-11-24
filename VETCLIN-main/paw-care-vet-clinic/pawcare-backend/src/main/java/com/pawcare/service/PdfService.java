package com.pawcare.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.pawcare.entity.Prescription;
import com.pawcare.util.MoneyUtils;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class PdfService {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("MMMM d, yyyy hh:mm a");

    public byte[] buildPrescriptionPdf(Prescription prescription) {
        try {
            Document document = new Document(PageSize.A4, 36, 36, 54, 54);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPageEvent(new FooterEvent());

            document.open();
            document.addTitle("Prescription");

            Font header = new Font(Font.HELVETICA, 16, Font.BOLD, Color.BLACK);
            Font sub = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.GRAY);
            Font label = new Font(Font.HELVETICA, 11, Font.BOLD);
            Font value = new Font(Font.HELVETICA, 11, Font.NORMAL);

            Paragraph clinic = new Paragraph("Paw Care Veterinary Clinic", header);
            clinic.setAlignment(Element.ALIGN_CENTER);
            document.add(clinic);

            Paragraph address = new Paragraph("696 J. Delovino Street, Parañaque City  •  (02) 522 8080", sub);
            address.setAlignment(Element.ALIGN_CENTER);
            document.add(address);

            document.add(Chunk.NEWLINE);
            document.add(new Paragraph("Prescription", header));
            document.add(new Paragraph("Generated: " + TS.format(LocalDateTime.now()), sub));
            document.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1, 2});
            addRow(table, "Pet", prescription.getPet(), label, value);
            addRow(table, "Owner", prescription.getOwner(), label, value);
            addRow(table, "Drug", prescription.getDrug(), label, value);
            addRow(table, "Dosage", prescription.getDosage(), label, value);
            addRow(table, "Directions", prescription.getDirections(), label, value);
            addRow(table, "Prescriber", prescription.getPrescriber(), label, value);
            addRow(table, "Date", prescription.getDate() != null ? prescription.getDate().toString() : "", label, value);
            addRow(table, "Price", "₱ " + MoneyUtils.format(prescription.getPrice()), label, value);
            document.add(table);

            document.add(Chunk.NEWLINE);
            document.add(new Paragraph("Notes:", label));
            document.add(new Paragraph("Please follow the dosage instructions carefully and contact the clinic if symptoms persist.", value));

            document.add(Chunk.NEWLINE);
            document.add(new Paragraph("______________________________", value));
            document.add(new Paragraph("Attending Veterinary Doctor", value));

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to generate PDF", e);
        }
    }

    private void addRow(PdfPTable table, String key, String val, Font label, Font value) {
        PdfPCell labelCell = new PdfPCell(new Phrase(key, label));
        labelCell.setBorder(Rectangle.NO_BORDER);
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(val == null ? "" : val, value));
        valueCell.setBorder(Rectangle.NO_BORDER);
        table.addCell(valueCell);
    }

    private static class FooterEvent extends PdfPageEventHelper {
        private PdfTemplate total;

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            total = writer.getDirectContent().createTemplate(30, 16);
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            int pageNumber = writer.getCurrentPageNumber();
            Phrase footer = new Phrase(String.format("Page %d of ", pageNumber));
            float x = (document.left() + document.right()) / 2;
            float y = document.bottom() - 10;
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_CENTER, footer, x, y, 0);
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT, new Phrase(new Chunk(total)),
                    x + 30, y, 0);
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            total.beginText();
            total.setFontAndSize(BaseFont.createFont(), 10);
            total.showText(String.valueOf(writer.getCurrentPageNumber()));
            total.endText();
        }
    }
}

