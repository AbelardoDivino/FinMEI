package com.app.financeiro.attachments.service;

import com.app.financeiro.attachments.model.Attachment;
import com.app.financeiro.attachments.repository.AttachmentRepository;
import com.app.financeiro.attachments.storage.FileStorage;
import com.app.financeiro.shared.audit.AuditService;
import com.app.financeiro.shared.exceptions.DomainException;
import com.app.financeiro.transactions.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Anexos de entradas e saídas: PDF, Word, Excel e imagens. */
@Service
public class AttachmentService {

    private static final Set<String> ALLOWED = Set.of(
        "pdf", "doc", "docx", "xls", "xlsx", "png", "jpg", "jpeg");

    private final AttachmentRepository repository;
    private final TransactionRepository transactionRepository;
    private final FileStorage storage;
    private final AuditService auditService;
    private final long maxBytes;

    public AttachmentService(
        AttachmentRepository repository,
        TransactionRepository transactionRepository,
        FileStorage storage,
        AuditService auditService,
        @Value("${app.storage.max-file-mb:10}") long maxFileMb
    ) {
        this.repository = repository;
        this.transactionRepository = transactionRepository;
        this.storage = storage;
        this.auditService = auditService;
        this.maxBytes = maxFileMb * 1024 * 1024;
    }

    public Attachment upload(String workspaceId, String uploaderId, String transactionId, MultipartFile file) {
        if (!transactionRepository.findByIdAndUserId(transactionId, workspaceId).isPresent()) {
            throw new DomainException("TRANSACTION_NOT_FOUND", "Movimentação não encontrada");
        }
        if (file == null || file.isEmpty()) {
            throw new DomainException("EMPTY_FILE", "Arquivo vazio");
        }
        if (file.getSize() > maxBytes) {
            throw new DomainException("FILE_TOO_LARGE", "Arquivo excede o tamanho permitido");
        }
        String extension = extensionOf(file.getOriginalFilename());
        if (!ALLOWED.contains(extension)) {
            throw new DomainException("INVALID_FILE_TYPE",
                "Tipos permitidos: PDF, DOC, DOCX, XLS, XLSX, PNG, JPG");
        }

        String key = UUID.randomUUID() + "." + extension;
        try {
            storage.store(key, file.getBytes());
        } catch (IOException e) {
            throw new DomainException("STORAGE_ERROR", "Não foi possível armazenar o arquivo");
        }

        Attachment attachment = new Attachment();
        attachment.setTransactionId(transactionId);
        attachment.setWorkspaceId(workspaceId);
        attachment.setUploaderId(uploaderId);
        attachment.setOriginalName(sanitize(file.getOriginalFilename()));
        attachment.setContentType(file.getContentType());
        attachment.setSize(file.getSize());
        attachment.setStorageKey(key);
        Attachment saved = repository.save(attachment);
        auditService.log(workspaceId, "ATTACHMENT_UPLOADED");
        return saved;
    }

    public List<Attachment> list(String workspaceId, String transactionId) {
        if (!transactionRepository.findByIdAndUserId(transactionId, workspaceId).isPresent()) {
            throw new DomainException("TRANSACTION_NOT_FOUND", "Movimentação não encontrada");
        }
        return repository.findByTransactionIdAndWorkspaceId(transactionId, workspaceId);
    }

    public byte[] download(String workspaceId, String attachmentId) {
        Attachment attachment = owned(workspaceId, attachmentId);
        try {
            return storage.load(attachment.getStorageKey());
        } catch (IOException e) {
            throw new DomainException("STORAGE_ERROR", "Não foi possível ler o arquivo");
        }
    }

    public Attachment metadata(String workspaceId, String attachmentId) {
        return owned(workspaceId, attachmentId);
    }

    public void delete(String workspaceId, String attachmentId) {
        Attachment attachment = owned(workspaceId, attachmentId);
        try {
            storage.delete(attachment.getStorageKey());
        } catch (IOException e) {
            throw new DomainException("STORAGE_ERROR", "Não foi possível excluir o arquivo");
        }
        repository.delete(attachment);
        auditService.log(workspaceId, "ATTACHMENT_DELETED");
    }

    private Attachment owned(String workspaceId, String attachmentId) {
        return repository.findByIdAndWorkspaceId(attachmentId, workspaceId)
            .orElseThrow(() -> new DomainException("ATTACHMENT_NOT_FOUND", "Anexo não encontrado"));
    }

    private String extensionOf(String name) {
        if (name == null || !name.contains(".")) return "";
        return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private String sanitize(String name) {
        if (name == null) return "arquivo";
        return name.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").substring(0, Math.min(180, name.length()));
    }
}
