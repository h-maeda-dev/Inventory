// src/main/java/com/example/inventory/application/dto/ItemSummaryDto.java
package com.example.inventory.application.dto;

/**
 * 一般社員向け物品検索一覧画面へ渡すDTO。
 */
public record ItemSummaryDto(
        Long id,
        String name,
        String category,
        String itemType) {
}