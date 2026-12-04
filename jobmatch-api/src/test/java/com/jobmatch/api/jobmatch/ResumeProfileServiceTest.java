package com.jobmatch.api.jobmatch;

import com.jobmatch.api.resume.Resume;
import com.jobmatch.api.resume.ResumeFileVersion;
import com.jobmatch.api.resume.ResumeFileVersionRepository;
import com.jobmatch.api.resume.ResumeRepository;
import com.jobmatch.api.user.User;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResumeProfileServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void extractsAndStoresFullTextForCurrentResumeVersion() throws Exception {
        ResumeProfileRepository profileRepository = mock(ResumeProfileRepository.class);
        ResumeRepository resumeRepository = mock(ResumeRepository.class);
        ResumeFileVersionRepository fileVersionRepository = mock(ResumeFileVersionRepository.class);
        when(resumeRepository.saveAndFlush(any(Resume.class))).thenAnswer(invocation -> {
            Resume resume = invocation.getArgument(0);
            if (resume.getId() == null) {
                resume.setId(UUID.randomUUID());
            }
            return resume;
        });
        when(fileVersionRepository.saveAndFlush(any(ResumeFileVersion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(profileRepository.findByResumeIdOrderByVersionNumberDesc(any()))
                .thenReturn(List.of());
        when(profileRepository.saveAndFlush(any(ResumeProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResumeProfileService service = new ResumeProfileService(
                profileRepository, resumeRepository, fileVersionRepository, tempDir.toString()
        );
        User user = new User();
        user.setId(UUID.randomUUID());
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.pdf",
                "application/pdf",
                createPdf("Professional evidence in financial audit")
        );

        ResumeProfileResponse response = service.createInitialResume(user, file, "resume.pdf");

        assertEquals(1, response.versionNumber());
        assertEquals("resume.pdf", response.fileName());
        assertTrue(response.fileHash() != null && !response.fileHash().isBlank());
        org.mockito.ArgumentCaptor<Resume> resumeCaptor = forClass(Resume.class);
        verify(resumeRepository, times(2)).saveAndFlush(resumeCaptor.capture());
        assertTrue(resumeCaptor.getAllValues().get(0).getExtractedText()
                .contains("Professional evidence in financial audit"));
        verify(fileVersionRepository).saveAndFlush(any(ResumeFileVersion.class));
        org.mockito.ArgumentCaptor<ResumeProfile> profileCaptor = forClass(ResumeProfile.class);
        verify(profileRepository).saveAndFlush(profileCaptor.capture());
        assertEquals(1, profileCaptor.getValue().getVersionNumber());
        assertTrue(profileCaptor.getValue().getProfileContentHash() != null
                && !profileCaptor.getValue().getProfileContentHash().isBlank());
        assertTrue(profileCaptor.getValue().getResumeFileVersion() != null);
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
