package com.app.financeiro.attachments.controller;

import com.app.financeiro.attachments.model.Attachment;
import com.app.financeiro.attachments.service.AttachmentService;
import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.users.service.WorkspaceResolver;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class AttachmentController {

    private final AttachmentService attachmentService;
    private final WorkspaceResolver workspaceResolver;

    public AttachmentController(AttachmentService attachmentService, WorkspaceResolver workspaceResolver) {
        this.attachmentService = attachmentService;
        this.workspaceResolver = workspaceResolver;
    }

    @PostMapping("/transactions/{transactionId}/attachments")
    public ApiResponse<AttachmentResponse> upload(
        @AuthenticationPrincipal String userId,
        @PathVariable String transactionId,
        @RequestParam("file") MultipartFile file
    ) {
        String workspaceId = workspaceResolver.resolve(userId);
        return ApiResponse.ok(AttachmentResponse.from(
            attachmentService.upload(workspaceId, userId, transactionId, file)), "Anexo importado");
    }

    @GetMapping("/transactions/{transactionId}/attachments")
    public ApiResponse<List<AttachmentResponse>> list(
        @AuthenticationPrincipal String userId,
        @PathVariable String transactionId
    ) {
        return ApiResponse.ok(attachmentService.list(workspaceResolver.resolve(userId), transactionId)
            .stream().map(AttachmentResponse::from).toList());
    }

    @GetMapping("/attachments/{id}/download")
    public ResponseEntity<ByteArrayResource> download(
        @AuthenticationPrincipal String userId,
        @PathVariable String id
    ) {
        String workspaceId = workspaceResolver.resolve(userId);
        Attachment meta = attachmentService.metadata(workspaceId, id);
        byte[] content = attachmentService.download(workspaceId, id);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + meta.getOriginalName() + "\"")
            .contentType(meta.getContentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(meta.getContentType()))
            .contentLength(content.length)
            .body(new ByteArrayResource(content));
    }

    @DeleteMapping("/attachments/{id}")
    public ApiResponse<Void> delete(
        @AuthenticationPrincipal String userId,
        @PathVariable String id
    ) {
        attachmentService.delete(workspaceResolver.resolve(userId), id);
        return ApiResponse.ok(null, "Anexo excluído");
    }

    public record AttachmentResponse(
        String id,
        String originalName,
        String contentType,
        long size,
        String downloadUrl,
        String createdAt
    ) {
        public static AttachmentResponse from(Attachment a) {
            return new AttachmentResponse(
                a.getId(), a.getOriginalName(), a.getContentType(), a.getSize(),
                "/attachments/" + a.getId() + "/download",
                a.getCreatedAt() == null ? null : a.getCreatedAt().toString());
        }
    }
}
