// src/main/java/com/example/inventory/application/dto/AdminItemListDto.java
package com.example.inventory.application.dto;

/**
 * 管理者向け品目マスタ一覧画面へ渡すDTO。
 * 備品の貸出可能個体数（availableUnitCount）を事前に集計して保持します。
 */
public record AdminItemListDto(
        Long id,
        String name,
        String category,
        String itemType,
        Integer stockQuantity,
        Integer safeStockCount,
        long availableUnitCount) {
}