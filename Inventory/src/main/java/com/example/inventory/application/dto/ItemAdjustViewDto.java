// src/main/java/com/example/inventory/application/dto/ItemAdjustViewDto.java
package com.example.inventory.application.dto;

/**
 * 消耗品在庫数調整画面へ対象品目の表示情報を渡すDTO。
 */
public record ItemAdjustViewDto(
        Long id,
        String name,
        Integer safeStockCount) {
}