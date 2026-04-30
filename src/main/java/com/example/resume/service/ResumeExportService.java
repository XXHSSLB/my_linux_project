package com.example.resume.service;

import com.example.resume.model.ResumePreview;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Service;

@Service
public class ResumeExportService {

    public byte[] exportPdf(ResumePreview preview) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            writePdf(outputStream, preview);
            return outputStream.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("PDF 导出失败", ex);
        }
    }

    public byte[] exportWord(ResumePreview preview) {
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            writeWord(document, preview);
            document.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Word 导出失败", ex);
        }
    }

    private void writePdf(ByteArrayOutputStream outputStream, ResumePreview preview) throws DocumentException, IOException {
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(document, outputStream);
        document.open();

        BaseFont baseFont = BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", BaseFont.NOT_EMBEDDED);
        Font titleFont = new Font(baseFont, 20, Font.BOLD, new BaseColor(22, 32, 51));
        Font headingFont = new Font(baseFont, 13, Font.BOLD, new BaseColor(138, 75, 18));
        Font bodyFont = new Font(baseFont, 10.5f, Font.NORMAL, new BaseColor(22, 32, 51));
        Font mutedFont = new Font(baseFont, 9.5f, Font.NORMAL, new BaseColor(91, 102, 120));

        Paragraph title = new Paragraph(safe(preview.form().getFullName()), titleFont);
        title.setSpacingAfter(6f);
        document.add(title);

        Paragraph meta = new Paragraph(
                safe(preview.form().getTargetRole()) + " | " + safe(preview.form().getPhone()) + " | "
                        + safe(preview.form().getEmail()) + " | " + safe(preview.form().getLocation()),
                mutedFont);
        meta.setSpacingAfter(12f);
        document.add(meta);

        addSection(document, "职业概述", headingFont, bodyFont, List.of(preview.professionalSummary()));

        PdfPTable table = new PdfPTable(new float[]{2.2f, 4.8f});
        table.setWidthPercentage(100);
        table.setSpacingBefore(6f);
        table.setSpacingAfter(6f);
        table.addCell(buildCell(buildSidebar(preview, headingFont, bodyFont, mutedFont), false));
        table.addCell(buildCell(buildMain(preview, headingFont, bodyFont), false));
        document.add(table);

        document.close();
    }

    private Paragraph buildSidebar(ResumePreview preview, Font headingFont, Font bodyFont, Font mutedFont) {
        Paragraph wrapper = new Paragraph();
        appendSectionTitle(wrapper, "职业亮点", headingFont);
        appendBulletLines(wrapper, preview.highlightItems(), bodyFont);
        appendSectionTitle(wrapper, "核心技能", headingFont);
        if (!preview.skillItems().isEmpty()) {
            wrapper.add(new Phrase(preview.skillSummary() + "\n", mutedFont));
            appendBulletLines(wrapper, preview.skillItems(), bodyFont);
        }
        appendSectionTitle(wrapper, "教育经历", headingFont);
        appendBulletLines(wrapper, preview.educationItems(), bodyFont);
        return wrapper;
    }

    private Paragraph buildMain(ResumePreview preview, Font headingFont, Font bodyFont) {
        Paragraph wrapper = new Paragraph();
        appendSectionTitle(wrapper, "工作经历", headingFont);
        appendBlockLines(wrapper, preview.experienceItems(), bodyFont);
        appendSectionTitle(wrapper, "项目经历", headingFont);
        appendBlockLines(wrapper, preview.projectItems(), bodyFont);
        return wrapper;
    }

    private void addSection(Document document, String title, Font headingFont, Font bodyFont, List<String> lines) throws DocumentException {
        Paragraph heading = new Paragraph(title, headingFont);
        heading.setSpacingBefore(6f);
        heading.setSpacingAfter(6f);
        document.add(heading);
        for (String line : lines) {
            Paragraph paragraph = new Paragraph(safe(line), bodyFont);
            paragraph.setLeading(18f);
            paragraph.setSpacingAfter(4f);
            document.add(paragraph);
        }
    }

    private void appendSectionTitle(Paragraph wrapper, String title, Font headingFont) {
        if (!title.isBlank()) {
            Phrase phrase = new Phrase(title + "\n", headingFont);
            wrapper.add(phrase);
        }
    }

    private void appendBulletLines(Paragraph wrapper, List<String> items, Font bodyFont) {
        for (String item : items) {
            wrapper.add(new Phrase("• " + safe(item) + "\n", bodyFont));
        }
        if (!items.isEmpty()) {
            wrapper.add(new Phrase("\n", bodyFont));
        }
    }

    private void appendBlockLines(Paragraph wrapper, List<List<String>> blocks, Font bodyFont) {
        for (List<String> block : blocks) {
            if (block.isEmpty()) {
                continue;
            }
            wrapper.add(new Phrase(safe(block.get(0)) + "\n", new Font(bodyFont.getBaseFont(), 11.5f, Font.BOLD, bodyFont.getColor())));
            for (int i = 1; i < block.size(); i++) {
                wrapper.add(new Phrase("• " + safe(block.get(i)) + "\n", bodyFont));
            }
            wrapper.add(new Phrase("\n", bodyFont));
        }
    }

    private PdfPCell buildCell(Paragraph content, boolean border) {
        PdfPCell cell = new PdfPCell();
        cell.addElement(content);
        cell.setPadding(10f);
        cell.setBorder(border ? PdfPCell.BOX : PdfPCell.NO_BORDER);
        return cell;
    }

    private void writeWord(XWPFDocument document, ResumePreview preview) {
        title(document, preview.form().getFullName());
        text(document, preview.form().getTargetRole() + " | " + preview.form().getPhone() + " | "
                + preview.form().getEmail() + " | " + safe(preview.form().getLocation()));

        heading(document, "职业概述");
        text(document, preview.professionalSummary());

        if (!preview.highlightItems().isEmpty()) {
            heading(document, "职业亮点");
            bulletList(document, preview.highlightItems());
        }
        if (!preview.skillItems().isEmpty()) {
            heading(document, "核心技能");
            text(document, preview.skillSummary());
            bulletList(document, preview.skillItems());
        }
        if (!preview.educationItems().isEmpty()) {
            heading(document, "教育经历");
            bulletList(document, preview.educationItems());
        }
        if (!preview.experienceItems().isEmpty()) {
            heading(document, "工作经历");
            blockList(document, preview.experienceItems());
        }
        if (!preview.projectItems().isEmpty()) {
            heading(document, "项目经历");
            blockList(document, preview.projectItems());
        }
    }

    private void title(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun run = paragraph.createRun();
        run.setFontFamily("Noto Sans CJK SC");
        run.setBold(true);
        run.setFontSize(20);
        run.setText(safe(text));
    }

    private void heading(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setSpacingBefore(220);
        XWPFRun run = paragraph.createRun();
        run.setFontFamily("Noto Sans CJK SC");
        run.setBold(true);
        run.setFontSize(14);
        run.setText(text);
    }

    private void text(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setSpacingAfter(120);
        XWPFRun run = paragraph.createRun();
        run.setFontFamily("Noto Sans CJK SC");
        run.setFontSize(11);
        run.setText(safe(text));
    }

    private void bulletList(XWPFDocument document, List<String> items) {
        for (String item : items) {
            XWPFParagraph paragraph = document.createParagraph();
            XWPFRun run = paragraph.createRun();
            run.setFontFamily("Noto Sans CJK SC");
            run.setFontSize(11);
            run.setText("• " + safe(item));
        }
    }

    private void blockList(XWPFDocument document, List<List<String>> blocks) {
        for (List<String> block : blocks) {
            if (block.isEmpty()) {
                continue;
            }
            XWPFParagraph titleParagraph = document.createParagraph();
            titleParagraph.setSpacingBefore(100);
            XWPFRun titleRun = titleParagraph.createRun();
            titleRun.setFontFamily("Noto Sans CJK SC");
            titleRun.setBold(true);
            titleRun.setFontSize(12);
            titleRun.setText(safe(block.get(0)));

            for (int i = 1; i < block.size(); i++) {
                XWPFParagraph paragraph = document.createParagraph();
                XWPFRun run = paragraph.createRun();
                run.setFontFamily("Noto Sans CJK SC");
                run.setFontSize(11);
                run.setText("• " + safe(block.get(i)));
            }
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
