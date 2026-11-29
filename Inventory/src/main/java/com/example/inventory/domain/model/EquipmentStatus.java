// src/main/java/com/example/inventory/domain/model/EquipmentStatus.java
package com.example.inventory.domain.model;

/** 備品個体の状態（貸出可能・仮押さえ中・貸出中・廃棄済み）を表す列挙型。 */
public enum EquipmentStatus {
    AVAILABLE, RESERVED, IN_USE, DISPOSED
}