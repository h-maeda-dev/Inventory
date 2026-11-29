// src/main/java/com/example/inventory/application/dto/PendingRequestDto.java
package com.example.inventory.application.dto;

import java.time.LocalDateTime;

/**
 * 承認ワークフロー画面へ渡す未承認申請情報DTO。
 */
public record PendingRequestDto(
        Long id,
        LocalDateTime requestedAt,
        String username,
        String requestType,
        String itemName,
        String managementCode,
        LocalDateTime dueDate,
        Integer quantity) {
}