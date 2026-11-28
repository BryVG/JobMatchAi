package com.jobmatch.api.jobmatch;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResumeProfileServiceTest {

    @Test
    void extractsPdfInMemoryAndPersistsOnlyStructuredProfessionalFields() throws Exception {
        ResumeProfileRepository repository = mock(ResumeProfileRepository.class);
        when(repository.findFirstByOrderByUpdatedAtDesc()).thenReturn(Optional.empty());
        when(repository.save(any(ResumeProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ResumeProfileService service = new ResumeProfileService(repository);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.pdf",
                "application/pdf",
                createPdf("Analista de Dados Pleno Python SQL ana@example.com")
        );

        ResumeProfileResponse response = service.extractAndSave(file, null);

        assertEquals("Analista de Dados", response.targetRole());
        assertEquals("Pleno", response.seniority());
        assertTrue(response.skills().contains("Python"));
        assertTrue(response.skills().contains("SQL"));
        verify(repository).save(any(ResumeProfile.class));
    }

    private byte[] createPdf(String content) throws Exception {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(40, 750);
                stream.showText(content);
                stream.endText();
            }
            document.save(output);
            return output.toByteArray();
        }
    }
}
