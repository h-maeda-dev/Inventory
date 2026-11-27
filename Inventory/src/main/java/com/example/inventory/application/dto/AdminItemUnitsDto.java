// src/main/java/com/example/inventory/application/dto/AdminItemUnitsDto.java
package com.example.inventory.application.dto;

import java.util.List;

/**
 * 管理者向け個体管理画面へ親品目情報と紐づく個体一覧を渡すDTO。
 */
public record AdminItemUnitsDto(
        Long id,
        String name,
        String category,
        List<AdminUnitDto> equipmentUnits) {

    public AdminItemUnitsDto {
        equipmentUnits = equipmentUnits == null ? List.of() : List.copyOf(equipmentUnits);
    }
}