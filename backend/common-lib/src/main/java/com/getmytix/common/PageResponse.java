package com.getmytix.common;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Stable pagination envelope. WHY not return Spring's Page directly: its JSON
 * shape is an internal detail that has changed between Spring versions and leaks
 * framework internals to clients. This record is our contract and never changes
 * unless we decide it does.
 */
public record PageResponse<T>(List<T> content, int page, int size,
                              long totalElements, int totalPages) {
    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
