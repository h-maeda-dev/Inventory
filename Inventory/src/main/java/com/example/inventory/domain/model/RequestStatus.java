// src/main/java/com/example/inventory/domain/model/RequestStatus.java
package com.example.inventory.domain.model;

/** 申請の進行状態（承認待ち・承認済み・却下・返却済み・キャンセル）を表す列挙型。 */
public enum RequestStatus {
    PENDING, APPROVED, REJECTED, RETURNED, CANCELED
}