// src/main/java/com/example/inventory/application/dto/UnitDto.java
package com.example.inventory.application.dto;

/**
 * 物品詳細画面で選択可能な備品個体を表すDTO。
 */
public record UnitDto(
        Long id,
        String managementCode) {
}