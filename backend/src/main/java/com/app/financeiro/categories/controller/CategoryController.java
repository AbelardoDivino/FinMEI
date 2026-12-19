package com.app.financeiro.categories.controller;

import com.app.financeiro.categories.dto.CategoryRequest;
import com.app.financeiro.categories.dto.CategoryResponse;
import com.app.financeiro.categories.service.CategoryService;
import com.app.financeiro.shared.api.ApiResponse;
import com.app.financeiro.users.service.WorkspaceResolver;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final WorkspaceResolver workspaceResolver;

    public CategoryController(CategoryService categoryService, WorkspaceResolver workspaceResolver) {
        this.categoryService = categoryService;
        this.workspaceResolver = workspaceResolver;
    }

    @GetMapping
    public ApiResponse<List<CategoryResponse>> list(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(categoryService.list(workspaceResolver.resolve(userId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CategoryResponse>> create(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody CategoryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(categoryService.create(workspaceResolver.resolve(userId), request),
                "Categoria criada"));
    }
}
