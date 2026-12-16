package com.itmo.infseclab1.controller;

import com.itmo.infseclab1.dto.DataItemRequest;
import com.itmo.infseclab1.dto.DataItemResponse;
import com.itmo.infseclab1.entity.Role;
import com.itmo.infseclab1.service.DataItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/data")
@RequiredArgsConstructor
public class DataController {

    private final DataItemService dataItemService;

    @GetMapping
    public List<DataItemResponse> getAll(@RequestParam(required = false) String query) {
        return dataItemService.getAll(query);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DataItemResponse create(@Valid @RequestBody DataItemRequest request, Authentication authentication) {
        return dataItemService.create(request, authentication.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> Role.ROLE_ADMIN.name().equals(a.getAuthority()));
        dataItemService.delete(id, authentication.getName(), isAdmin);
    }
}