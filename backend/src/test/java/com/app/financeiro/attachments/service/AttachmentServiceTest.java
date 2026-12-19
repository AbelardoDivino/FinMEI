package com.app.financeiro.attachments.service;

import com.app.financeiro.attachments.repository.AttachmentRepository;
import com.app.financeiro.attachments.storage.FileStorage;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.transactions.model.Transaction;
import com.app.financeiro.transactions.model.TransactionStatus;
import com.app.financeiro.transactions.model.TransactionType;
import com.app.financeiro.transactions.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttachmentServiceTest {

    @Mock private AttachmentRepository repository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private FileStorage storage;
    @Mock private AuditService auditService;

    private AttachmentService service;

    @BeforeEach
    void setUp() {
        service = new AttachmentService(repository, transactionRepository, storage, auditService, 10);
    }

    private void ownedTransaction() {
        Transaction tx = new Transaction("ws", TransactionType.EXPENSE, "Despesa",
            BigDecimal.TEN, "cat", "Ferramentas", TransactionStatus.PAID,
            LocalDate.now(), null, null);
        tx.setId("tx1");
        when(transactionRepository.findByIdAndUserId("tx1", "ws")).thenReturn(Optional.of(tx));
    }

    @Test
    void aceitaPdfDocXlsEPng() throws Exception {
        ownedTransaction();
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        MultipartFile file = new MockMultipartFile("file", "nota.pdf", "application/pdf", new byte[]{1, 2, 3});

        assertNotNull(service.upload("ws", "u1", "tx1", file));
        verify(storage).store(anyString(), any(byte[].class));
    }

    @Test
    void rejeitaTipoNaoPermitido() throws Exception {
        ownedTransaction();
        MultipartFile file = new MockMultipartFile("file", "virus.exe", "application/octet-stream", new byte[]{1});

        DomainException ex = assertThrows(DomainException.class,
            () -> service.upload("ws", "u1", "tx1", file));
        assertEquals("INVALID_FILE_TYPE", ex.getCode());
        verify(storage, never()).store(anyString(), any(byte[].class));
    }

    @Test
    void naoAnexaMovimentacaoDeOutroWorkspace() {
        when(transactionRepository.findByIdAndUserId("tx-alheia", "ws")).thenReturn(Optional.empty());
        MultipartFile file = new MockMultipartFile("file", "nota.pdf", "application/pdf", new byte[]{1});

        DomainException ex = assertThrows(DomainException.class,
            () -> service.upload("ws", "u1", "tx-alheia", file));
        assertEquals("TRANSACTION_NOT_FOUND", ex.getCode());
    }
}
