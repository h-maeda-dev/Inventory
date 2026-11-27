// src/test/java/com/example/inventory/application/service/ItemServiceTest.java
package com.example.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.example.inventory.application.dto.ItemSaveDto;
import com.example.inventory.domain.model.EquipmentStatus;
import com.example.inventory.domain.model.EquipmentUnit;
import com.example.inventory.domain.model.Item;
import com.example.inventory.domain.model.ItemType;
import com.example.inventory.domain.model.PeriodUnit;
import com.example.inventory.domain.repository.EquipmentUnitRepository;
import com.example.inventory.domain.repository.ItemRepository;

/**
 * 品目および個体管理サービス（ItemService）の単体テストクラス。
 * Mockitoを使用してリポジトリ層をモック化し、ビジネスロジックの動作を検証します。
 */
@ExtendWith(MockitoExtension.class)
public class ItemServiceTest {

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private EquipmentUnitRepository equipmentUnitRepository;

    @InjectMocks
    private ItemService itemService;

    @Test
    void キーワードがnullまたは空の場合に全件取得できること() {
        // Arrange（準備）
        Item item1 = new Item();
        item1.setName("モニター");
        Item item2 = new Item();
        item2.setName("ペン");

        Pageable pageable = PageRequest.of(0, 10);
        Page<Item> mockPage = new PageImpl<>(Arrays.asList(item1, item2));
        when(itemRepository.findAll(pageable)).thenReturn(mockPage);

        // Act（実行）
        Page<Item> resultNull = itemService.searchItems(null, pageable);
        Page<Item> resultEmpty = itemService.searchItems("   ", pageable);

        // Assert（検証）
        assertEquals(2, resultNull.getContent().size());
        assertEquals(2, resultEmpty.getContent().size());
    }

    @Test
    void 指定したキーワードで品名とカテゴリを正しく絞り込めること() {
        // Arrange（準備）
        Item item1 = new Item();
        item1.setName("27インチモニター");
        item1.setCategory("PC周辺機器");
        Item item3 = new Item();
        item3.setName("プロジェクター");
        item3.setCategory("PC周辺機器");

        Pageable pageable = PageRequest.of(0, 10);
        Page<Item> mockNamePage = new PageImpl<>(Arrays.asList(item1));
        Page<Item> mockCategoryPage = new PageImpl<>(Arrays.asList(item1, item3));

        when(itemRepository.findByKeyword("モニター", pageable)).thenReturn(mockNamePage);
        when(itemRepository.findByKeyword("PC", pageable)).thenReturn(mockCategoryPage);

        // Act（実行）
        Page<Item> resultNameMatch = itemService.searchItems("モニター", pageable);
        Page<Item> resultCategoryMatch = itemService.searchItems("PC", pageable);

        // Assert（検証）
        assertEquals(1, resultNameMatch.getContent().size());
        assertEquals("27インチモニター", resultNameMatch.getContent().get(0).getName());
        assertEquals(2, resultCategoryMatch.getContent().size());
    }

    @Test
    void 存在しないIDを指定して取得しようとすると例外が発生すること() {
        // Arrange（準備）
        when(itemRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            itemService.getItem(999L);
        });
        assertEquals("対象の品目が見つかりません", exception.getMessage());
    }

    @Test
    void 指定した品目の利用可能な個体のみを取得できること() {
        // Arrange（準備）
        Item item = new Item();
        item.setId(1L);

        EquipmentUnit unitAvailable = new EquipmentUnit();
        unitAvailable.setStatus(EquipmentStatus.AVAILABLE);

        EquipmentUnit unitInUse = new EquipmentUnit();
        unitInUse.setStatus(EquipmentStatus.IN_USE);

        item.setEquipmentUnits(Arrays.asList(unitAvailable, unitInUse));
        when(itemRepository.findById(1L)).thenReturn(Optional.of(item));

        // Act（実行）
        List<EquipmentUnit> result = itemService.getAvailableUnits(1L);

        // Assert（検証）
        assertEquals(1, result.size());
        assertEquals(EquipmentStatus.AVAILABLE, result.get(0).getStatus());
    }

    @Test
    void 在庫数の調整が正しく行われリポジトリに渡されること() {
        // Arrange（準備）
        Item item = new Item();
        item.setId(10L);
        item.setStockQuantity(5);
        item.setVersion(1L);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        // Act（実行）
        itemService.adjustStock(10L, 20, 1L);

        // Assert（検証）
        assertEquals(20, item.getStockQuantity());
        verify(itemRepository, times(1)).save(item);
    }

    @Test
    void 在庫調整時に他者が更新してバージョンが進んでいた場合は例外が発生すること() {
        // Arrange（準備）
        Item item = new Item();
        item.setId(10L);
        item.setStockQuantity(5);
        item.setVersion(2L);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        // Act & Assert（実行・検証）
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> {
            itemService.adjustStock(10L, 20, 1L);
        });
        verify(itemRepository, never()).save(any(Item.class));
    }

    @Test
    void 備品に新しい管理番号の個体を追加できること() {
        // Arrange（準備）
        Item item = new Item();
        item.setId(5L);
        item.setItemType(ItemType.EQUIPMENT);
        when(itemRepository.findById(5L)).thenReturn(Optional.of(item));

        // Act（実行）
        itemService.addEquipmentUnit(5L, "TEST-UNIT-01");

        // Assert（検証）
        verify(equipmentUnitRepository, times(1)).save(argThat(unit ->
            unit.getManagementCode().equals("TEST-UNIT-01") &&
            unit.getStatus() == EquipmentStatus.AVAILABLE &&
            unit.getItem().getId().equals(5L)
        ));
    }

    @Test
    void 在庫数を指定して品目を新規登録できること() {
        // Arrange（準備）
        ItemSaveDto dto = new ItemSaveDto(
                "ボールペン黒",
                "事務用品",
                ItemType.CONSUMABLE,
                5,
                10,
                null,
                null);

        // Act（実行）
        itemService.saveItem(dto);

        // Assert（検証）
        verify(itemRepository, times(1)).save(argThat(item ->
            "ボールペン黒".equals(item.getName()) &&
            "事務用品".equals(item.getCategory()) &&
            item.getItemType() == ItemType.CONSUMABLE &&
            Integer.valueOf(5).equals(item.getSafeStockCount()) &&
            Integer.valueOf(10).equals(item.getStockQuantity())
        ));
    }

    @Test
    void 在庫数がnullの品目を登録した場合は在庫数0で保存されること() {
        // Arrange（準備）
        ItemSaveDto dto = new ItemSaveDto(
                "ノートPC",
                "PC機器",
                ItemType.EQUIPMENT,
                1,
                null,
                1,
                PeriodUnit.MONTH);

        // Act（実行）
        itemService.saveItem(dto);

        // Assert（検証）
        verify(itemRepository, times(1)).save(argThat(item ->
            "ノートPC".equals(item.getName()) &&
            item.getItemType() == ItemType.EQUIPMENT &&
            Integer.valueOf(0).equals(item.getStockQuantity()) &&
            Integer.valueOf(1).equals(item.getRentalPeriodValue()) &&
            item.getRentalPeriodUnit() == PeriodUnit.MONTH
        ));
    }

    @Test
    void 指定したIDの品目が削除されること() {
        // Arrange（準備）
        Long itemId = 1L;

        // Act（実行）
        itemService.deleteItem(itemId);

        // Assert（検証）
        verify(itemRepository, times(1)).deleteById(1L);
    }
}