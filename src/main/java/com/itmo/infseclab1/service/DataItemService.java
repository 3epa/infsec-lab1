package com.itmo.infseclab1.service;

import com.itmo.infseclab1.dto.DataItemRequest;
import com.itmo.infseclab1.dto.DataItemResponse;
import com.itmo.infseclab1.entity.DataItem;
import com.itmo.infseclab1.entity.User;
import com.itmo.infseclab1.repository.DataItemRepository;
import com.itmo.infseclab1.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.HtmlUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DataItemService {
    private final DataItemRepository dataItemRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<DataItemResponse> getAll(String query) {
        List<DataItem> items = (query != null && !query.isBlank())
                ? dataItemRepository.findByTitleContainingIgnoreCaseOrderByCreatedAtDesc(query.trim())
                : dataItemRepository.findAllByOrderByCreatedAtDesc();

        return items.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DataItemResponse create(DataItemRequest request, String authorUsername) {
        User author = userRepository.findByUsername(authorUsername)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Author not found"));

        DataItem item = DataItem.builder()
                .title(request.title().trim())
                .content(request.content().trim())
                .author(author)
                .build();

        return toResponse(dataItemRepository.save(item));
    }

    @Transactional
    public void delete(Long id, String currentUsername, boolean isAdmin) {
        DataItem item = dataItemRepository.findWithAuthorById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Data item not found"));

        boolean isOwner = item.getAuthor().getUsername().equals(currentUsername);
        if (!isOwner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can delete only your own items");
        }

        dataItemRepository.delete(item);
    }


    private DataItemResponse toResponse(DataItem item) {
        return new DataItemResponse(
                item.getId(),
                HtmlUtils.htmlEscape(item.getTitle()),
                HtmlUtils.htmlEscape(item.getContent()),
                HtmlUtils.htmlEscape(item.getAuthor().getUsername()),
                item.getCreatedAt()
        );
    }
}
