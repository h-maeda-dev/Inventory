// src/test/java/com/example/inventory/application/service/ReasonServiceTest.java
package com.example.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.inventory.application.dto.ReasonDto;
import com.example.inventory.domain.model.RejectReason;
import com.example.inventory.domain.model.RequestReason;
import com.example.inventory.domain.repository.RejectReasonRepository;
import com.example.inventory.domain.repository.RequestReasonRepository;

@ExtendWith(MockitoExtension.class)
public class ReasonServiceTest {

    @Mock
    private RequestReasonRepository requestReasonRepo;

    @Mock
    private RejectReasonRepository rejectReasonRepo;

    @InjectMocks
    private ReasonService reasonService;

    @Test
    void 全申請事由がReasonDtoリストに変換されて取得できること() {
        // Arrange（準備）
        RequestReason r1 = new RequestReason();
        r1.setId(1L);
        r1.setReasonText("通常業務での使用");
        RequestReason r2 = new RequestReason();
        r2.setId(2L);
        r2.setReasonText("テレワーク対応");
        when(requestReasonRepo.findAll()).thenReturn(List.of(r1, r2));

        // Act（実行）
        List<ReasonDto> result = reasonService.getAllRequestReasons();

        // Assert（検証）
        assertEquals(2, result.size());
        assertEquals(new ReasonDto(1L, "通常業務での使用"), result.get(0));
        assertEquals(new ReasonDto(2L, "テレワーク対応"), result.get(1));
    }

    @Test
    void 全却下事由がReasonDtoリストに変換されて取得できること() {
        // Arrange（準備）
        RejectReason r1 = new RejectReason();
        r1.setId(10L);
        r1.setReasonText("在庫不足のため");
        when(rejectReasonRepo.findAll()).thenReturn(List.of(r1));

        // Act（実行）
        List<ReasonDto> result = reasonService.getAllRejectReasons();

        // Assert（検証）
        assertEquals(1, result.size());
        assertEquals(new ReasonDto(10L, "在庫不足のため"), result.get(0));
    }

    @Test
    void 新しい申請事由がリポジトリに保存されること() {
        // Arrange（準備）
        String reasonText = "プロジェクト新規立ち上げ";

        // Act（実行）
        reasonService.saveRequestReason(reasonText);

        // Assert（検証）
        verify(requestReasonRepo, times(1)).save(argThat(r -> reasonText.equals(r.getReasonText())));
    }

    @Test
    void 新しい却下事由がリポジトリに保存されること() {
        // Arrange（準備）
        String reasonText = "承認基準を満たさないため";

        // Act（実行）
        reasonService.saveRejectReason(reasonText);

        // Assert（検証）
        verify(rejectReasonRepo, times(1)).save(argThat(r -> reasonText.equals(r.getReasonText())));
    }

    @Test
    void 指定したIDの申請事由が削除されること() {
        // Arrange（準備）
        Long id = 1L;

        // Act（実行）
        reasonService.deleteRequestReason(id);

        // Assert（検証）
        verify(requestReasonRepo, times(1)).deleteById(1L);
    }

    @Test
    void 指定したIDの却下事由が削除されること() {
        // Arrange（準備）
        Long id = 2L;

        // Act（実行）
        reasonService.deleteRejectReason(id);

        // Assert（検証）
        verify(rejectReasonRepo, times(1)).deleteById(2L);
    }
}