package com.docuai.controller;

import com.docuai.config.TestSecurityConfig;
import com.docuai.dto.DocumentDto;
import com.docuai.model.Document;
import com.docuai.security.JwtAuthenticationFilter;
import com.docuai.security.JwtTokenProvider;
import com.docuai.service.DocumentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = DocumentController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityConfig.class)
class DocumentControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockBean private DocumentService documentService;

    // ✅ FIX: prevent security bean errors
    @MockBean private JwtTokenProvider jwtTokenProvider;
    @MockBean private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void uploadDocument_WithPdfFile_Returns200() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "pdf content".getBytes()
        );

        DocumentDto.Response response = DocumentDto.Response.builder()
                .id(1L)
                .originalFileName("test.pdf")
                .fileType(Document.FileType.PDF)
                .status(Document.ProcessingStatus.UPLOADING)
                .fileSize(1024L)
                .createdAt(LocalDateTime.now())
                .build();

        when(documentService.uploadDocument(any(), any())).thenReturn(response);

        mockMvc.perform(multipart("/documents/upload")
                        .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originalFileName").value("test.pdf"));
    }

    @Test
    void getDocuments_Returns200WithPage() throws Exception {

        DocumentDto.Response doc = DocumentDto.Response.builder()
                .id(1L)
                .originalFileName("doc.pdf")
                .fileType(Document.FileType.PDF)
                .status(Document.ProcessingStatus.READY)
                .fileSize(2048L)
                .createdAt(LocalDateTime.now())
                .build();

        when(documentService.getUserDocuments(any(), any()))
                .thenReturn(new PageImpl<>(List.of(doc)));

        mockMvc.perform(get("/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].originalFileName").value("doc.pdf"));
    }

    @Test
    void deleteDocument_Returns200() throws Exception {

        doNothing().when(documentService).deleteDocument(anyLong(), any());

        mockMvc.perform(delete("/documents/1"))
                .andExpect(status().isOk());
    }
}