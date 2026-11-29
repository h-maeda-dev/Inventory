// src/test/java/com/example/inventory/application/service/DepartmentServiceTest.java
package com.example.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.inventory.domain.model.Department;
import com.example.inventory.domain.repository.DepartmentRepository;

@ExtendWith(MockitoExtension.class)
public class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private DepartmentService departmentService;

    @Test
    void 全ての部署が取得できること() {
        // Arrange（準備）
        Department d1 = new Department();
        d1.setId(1L);
        d1.setName("営業部");
        Department d2 = new Department();
        d2.setId(2L);
        d2.setName("システム管理部");

        when(departmentRepository.findAll()).thenReturn(Arrays.asList(d1, d2));

        // Act（実行）
        List<Department> result = departmentService.getAllDepartments();

        // Assert（検証）
        assertEquals(2, result.size());
        assertEquals("営業部", result.get(0).getName());
        assertEquals("システム管理部", result.get(1).getName());
        verify(departmentRepository, times(1)).findAll();
    }

    @Test
    void 部署の新規保存が正しくリポジトリに渡されること() {
        // Act（実行）
        departmentService.saveDepartment("新規部署");

        // Assert（検証）
        verify(departmentRepository, times(1)).save(any(Department.class));
    }

    @Test
    void 部署の削除処理が正しくリポジトリに渡されること() {
        // Act（実行）
        departmentService.deleteDepartment(1L);

        // Assert（検証）
        verify(departmentRepository, times(1)).deleteById(1L);
    }
}