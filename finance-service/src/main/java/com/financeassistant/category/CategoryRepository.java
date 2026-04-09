package com.financeassistant.category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    // Returns system categories + user's own categories
    @Query("SELECT c FROM Category c WHERE c.user IS NULL OR c.user.id = :userId ORDER BY c.system DESC, c.name ASC")
    List<Category> findAllVisibleToUser(@Param("userId") UUID userId);

    Optional<Category> findByNameAndUserIsNull(String name);

    boolean existsByNameAndUserId(String name, UUID userId);

    boolean existsByIdAndUserIsNull(UUID id);
}
