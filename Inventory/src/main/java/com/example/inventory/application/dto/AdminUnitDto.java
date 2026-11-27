// src/main/java/com/example/inventory/application/dto/AdminUnitDto.java
package com.example.inventory.application.dto;

/**
 * 管理者向け個体管理画面の各個体行を表示するためのDTO。
 */
public record AdminUnitDto(
        Long id,
        String managementCode,
        String status) {
}