package com.itmo.infseclab1.repository;

import com.itmo.infseclab1.entity.DataItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DataItemRepository extends JpaRepository<DataItem, Long> {
    @EntityGraph(attributePaths = "author")
    List<DataItem> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "author")
    List<DataItem> findByTitleContainingIgnoreCaseOrderByCreatedAtDesc(String title);

    @EntityGraph(attributePaths = "author")
    Optional<DataItem> findWithAuthorById(Long id);
}
