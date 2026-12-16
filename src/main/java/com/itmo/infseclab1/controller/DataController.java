package com.itmo.infseclab1.controller;

import com.itmo.infseclab1.dto.DataItemRequest;
import com.itmo.infseclab1.dto.DataItemResponse;
import com.itmo.infseclab1.service.DataItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
    public DataItemResponse create(@Valid @RequestBody DataItemRequest request) {
        return dataItemService.create(request, "alice");
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        dataItemService.delete(id);
    }
}