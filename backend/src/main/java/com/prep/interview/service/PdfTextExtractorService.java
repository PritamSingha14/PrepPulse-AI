package com.prep.interview.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@Service
public class PdfTextExtractorService {

    private static final Logger log = LoggerFactory.getLogger(PdfTextExtractorService.class);

    public String extractText(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Cannot extract text from an empty or null file");
        }

        String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
        log.info("Extracting text from uploaded file: {}, size: {} bytes", originalFilename, file.getSize());

        try {
            if (originalFilename.endsWith(".pdf")) {
                return extractTextFromPdf(file.getBytes());
            } else if (originalFilename.endsWith(".docx")) {
                return extractTextFromDocx(file.getInputStream());
            } else if (originalFilename.endsWith(".txt")) {
                return new String(file.getBytes(), StandardCharsets.UTF_8);
            } else {
                // Try PDF extraction by default
                try {
                    return extractTextFromPdf(file.getBytes());
                } catch (Exception e) {
                    return new String(file.getBytes(), StandardCharsets.UTF_8);
                }
            }
        } catch (Exception e) {
            log.error("Failed to extract text from file: {}", originalFilename, e);
            throw new RuntimeException("Failed to extract text from file: " + e.getMessage(), e);
        }
    }

    public String extractTextFromPdf(byte[] pdfBytes) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(document);
            if (text == null || text.trim().isEmpty()) {
                throw new IllegalStateException("PDF contains no extractable text. Scanned documents or image-only PDFs are not supported.");
            }
            return cleanExtractedText(text);
        }
    }

    public String extractTextFromDocx(InputStream inputStream) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(inputStream);
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            String text = extractor.getText();
            return cleanExtractedText(text);
        }
    }

    private String cleanExtractedText(String text) {
        // Normalize whitespace and line breaks while preserving paragraphs
        return text.replace("\r\n", "\n")
                   .replace("\r", "\n")
                   .replaceAll("[ \t]+", " ")
                   .replaceAll("\n{3,}", "\n\n")
                   .trim();
    }
}
