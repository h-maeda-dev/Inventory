// src/main/java/com/example/inventory/domain/model/Employee.java
package com.example.inventory.domain.model;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "employees")
@Getter
@Setter
@NoArgsConstructor
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String name;

    @Email
    @Column(nullable = false, unique = true)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @ManyToOne
    @JoinColumn(name = "department_id")
    private Department department;

    @OneToMany(mappedBy = "employee", cascade = CascadeType.ALL)
    @ToString.Exclude
    private List<Request> requests;

    // --- ここからアカウントロック用のフィールドを追加 ---
    // 既存レコードのために columnDefinition でデフォルト値を指定
    @Column(nullable = false, columnDefinition = "integer default 0")
    private int failedAttempt = 0;

    // 既存レコードのために columnDefinition でデフォルト値を指定
    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean accountNonLocked = true;

    private LocalDateTime lockTime;
    // --- ここまで ---

    /**
     * 画面・通知用の統一表示名（社員名（社員ID8桁ゼロ埋め）: 所属部署名）を返します。
     *
     * @return 統一形式の表示名
     */
    public String getDisplayName() {
        String idStr = id != null ? String.format("%08d", id) : "未採番";
        String deptName = department != null ? department.getName() : "未所属";
        return name + "（" + idStr + "）: " + deptName;
    }
}