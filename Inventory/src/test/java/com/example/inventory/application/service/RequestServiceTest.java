// src/test/java/com/example/inventory/application/service/RequestServiceTest.java
package com.example.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.model.EquipmentStatus;
import com.example.inventory.domain.model.EquipmentUnit;
import com.example.inventory.domain.model.Item;
import com.example.inventory.domain.model.ItemType;
import com.example.inventory.domain.model.PeriodUnit;
import com.example.inventory.domain.model.RejectReason;
import com.example.inventory.domain.model.Request;
import com.example.inventory.domain.model.RequestReason;
import com.example.inventory.domain.model.RequestStatus;
import com.example.inventory.domain.model.RequestType;
import com.example.inventory.domain.repository.EquipmentUnitRepository;
import com.example.inventory.domain.repository.ItemRepository;
import com.example.inventory.domain.repository.RejectReasonRepository;
import com.example.inventory.domain.repository.RequestReasonRepository;
import com.example.inventory.domain.repository.RequestRepository;
import com.example.inventory.presentation.form.RequestForm;

@ExtendWith(MockitoExtension.class)
public class RequestServiceTest {

    @Mock
    private RequestRepository requestRepository;
    @Mock
    private ItemRepository itemRepository;
    @Mock
    private EquipmentUnitRepository equipmentUnitRepository;
    @Mock
    private RequestReasonRepository requestReasonRepository;
    @Mock
    private RejectReasonRepository rejectReasonRepository;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private RequestService requestService;

    private Employee testEmployee;
    private RequestReason testReason;

    @BeforeEach
    void setUp() {
        testEmployee = new Employee();
        testEmployee.setId(1L);
        testEmployee.setName("テスト社員");
        testEmployee.setEmail("test@example.com");

        testReason = new RequestReason();
        testReason.setId(1L);
        testReason.setReasonText("業務使用");
    }

    @Test
    void 備品の貸出申請が正常に作成され個体が仮押さえされること() {
        // Arrange（準備）
        Item equipmentItem = new Item();
        equipmentItem.setId(10L);
        equipmentItem.setItemType(ItemType.EQUIPMENT);

        EquipmentUnit unit = new EquipmentUnit();
        unit.setId(100L);
        unit.setStatus(EquipmentStatus.AVAILABLE);
        unit.setItem(equipmentItem);

        RequestForm form = new RequestForm();
        form.setItemId(10L);
        form.setEquipmentUnitId(100L);
        form.setRequestReasonId(1L);

        when(itemRepository.findById(10L)).thenReturn(Optional.of(equipmentItem));
        when(requestReasonRepository.findById(1L)).thenReturn(Optional.of(testReason));
        when(equipmentUnitRepository.findById(100L)).thenReturn(Optional.of(unit));

        // Act（実行）
        requestService.createRequest(form, testEmployee);

        // Assert（検証）
        assertEquals(EquipmentStatus.RESERVED, unit.getStatus());
        verify(equipmentUnitRepository, times(1)).save(unit);
        verify(requestRepository, times(1)).save(any(Request.class));
        verify(notificationService, times(1)).sendRequestNotification(testEmployee.getDisplayName());
    }

    @Test
    void 消耗品の支給申請が正常に作成され在庫が減算されること() {
        // Arrange（準備）
        Item consumableItem = new Item();
        consumableItem.setId(20L);
        consumableItem.setItemType(ItemType.CONSUMABLE);
        consumableItem.setStockQuantity(10);
        consumableItem.setVersion(1L);

        RequestForm form = new RequestForm();
        form.setItemId(20L);
        form.setQuantity(3);
        form.setVersion(1L);
        form.setRequestReasonId(1L);

        when(itemRepository.findById(20L)).thenReturn(Optional.of(consumableItem));
        when(requestReasonRepository.findById(1L)).thenReturn(Optional.of(testReason));

        // Act（実行）
        requestService.createRequest(form, testEmployee);

        // Assert（検証）
        assertEquals(7, consumableItem.getStockQuantity());
        verify(itemRepository, times(1)).save(consumableItem);
        verify(requestRepository, times(1)).save(any(Request.class));
    }

    @Test
    void 消耗品申請時に在庫が不足している場合は例外が発生すること() {
        // Arrange（準備）
        Item consumableItem = new Item();
        consumableItem.setId(20L);
        consumableItem.setItemType(ItemType.CONSUMABLE);
        consumableItem.setStockQuantity(2);
        consumableItem.setVersion(1L);

        RequestForm form = new RequestForm();
        form.setItemId(20L);
        form.setQuantity(5);
        form.setVersion(1L);
        form.setRequestReasonId(1L);

        when(itemRepository.findById(20L)).thenReturn(Optional.of(consumableItem));
        when(requestReasonRepository.findById(1L)).thenReturn(Optional.of(testReason));

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            requestService.createRequest(form, testEmployee);
        });
        assertEquals("在庫が不足しています", exception.getMessage());
    }

    @Test
    void 消耗品申請時に他者が先に更新していた場合は排他制御エラーになること() {
        // Arrange（準備）
        Item consumableItem = new Item();
        consumableItem.setId(20L);
        consumableItem.setItemType(ItemType.CONSUMABLE);
        consumableItem.setStockQuantity(10);
        consumableItem.setVersion(2L);

        RequestForm form = new RequestForm();
        form.setItemId(20L);
        form.setQuantity(1);
        form.setVersion(1L);
        form.setRequestReasonId(1L);

        when(itemRepository.findById(20L)).thenReturn(Optional.of(consumableItem));
        when(requestReasonRepository.findById(1L)).thenReturn(Optional.of(testReason));

        // Act & Assert（実行・検証）
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> {
            requestService.createRequest(form, testEmployee);
        });
    }

    @Test
    void 承認待ちでない申請をキャンセルしようとすると例外が発生すること() {
        // Arrange（準備）
        Request request = new Request();
        request.setId(300L);
        request.setEmployee(testEmployee);
        request.setStatus(RequestStatus.APPROVED);

        when(requestRepository.findById(300L)).thenReturn(Optional.of(request));

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            requestService.cancelRequest(300L, testEmployee);
        });
        assertEquals("キャンセルできない申請です", exception.getMessage());
    }

    @Test
    void 他人の申請をキャンセルしようとすると例外が発生すること() {
        // Arrange（準備）
        Request request = new Request();
        request.setId(300L);
        Employee otherEmployee = new Employee();
        otherEmployee.setId(99L);
        request.setEmployee(otherEmployee);
        request.setStatus(RequestStatus.PENDING);

        when(requestRepository.findById(300L)).thenReturn(Optional.of(request));

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            requestService.cancelRequest(300L, testEmployee);
        });
        assertEquals("キャンセルできない申請です", exception.getMessage());
    }

    @Test
    void 貸出備品を返却するとステータスが更新され個体が利用可能に戻ること() {
        // Arrange（準備）
        EquipmentUnit unit = new EquipmentUnit();
        unit.setId(100L);
        unit.setStatus(EquipmentStatus.IN_USE);

        Request request = new Request();
        request.setId(300L);
        request.setEmployee(testEmployee);
        request.setRequestType(RequestType.BORROW);
        request.setStatus(RequestStatus.APPROVED);
        request.setEquipmentUnit(unit);

        when(requestRepository.findById(300L)).thenReturn(Optional.of(request));

        // Act（実行）
        requestService.returnEquipment(300L, testEmployee);

        // Assert（検証）
        assertEquals(RequestStatus.RETURNED, request.getStatus());
        assertNotNull(request.getReturnedAt());
        assertEquals(EquipmentStatus.AVAILABLE, unit.getStatus());
        verify(equipmentUnitRepository, times(1)).save(unit);
        verify(requestRepository, times(1)).save(request);
    }

    @Test
    void 備品貸出申請の承認時に利用可能個体が安全基準未満なら在庫低下アラートが送信されること() {
        // Arrange（準備）
        Item item = new Item();
        item.setId(10L);
        item.setName("MacBook Pro");
        item.setSafeStockCount(2);

        EquipmentUnit targetUnit = new EquipmentUnit();
        targetUnit.setId(100L);
        targetUnit.setStatus(EquipmentStatus.RESERVED);
        targetUnit.setItem(item);

        EquipmentUnit remainingUnit = new EquipmentUnit();
        remainingUnit.setId(101L);
        remainingUnit.setStatus(EquipmentStatus.AVAILABLE);
        remainingUnit.setItem(item);

        item.setEquipmentUnits(List.of(targetUnit, remainingUnit));

        Request request = new Request();
        request.setId(400L);
        request.setEmployee(testEmployee);
        request.setRequestType(RequestType.BORROW);
        request.setStatus(RequestStatus.PENDING);
        request.setEquipmentUnit(targetUnit);

        when(requestRepository.findById(400L)).thenReturn(Optional.of(request));

        // Act（実行）
        requestService.approveRequest(400L);

        // Assert（検証）
        assertEquals(RequestStatus.APPROVED, request.getStatus());
        assertEquals(EquipmentStatus.IN_USE, targetUnit.getStatus());
        verify(equipmentUnitRepository, times(1)).save(targetUnit);
        verify(requestRepository, times(1)).save(request);
        verify(notificationService, times(1)).sendLowStockAlert("MacBook Pro", 1);
        verify(notificationService, times(1))
                .sendApprovalResultNotification("test@example.com", 400L, RequestStatus.APPROVED);
    }

    @Test
    void 備品貸出申請の承認時に利用可能個体が安全基準以上なら在庫低下アラートは送信されないこと() {
        // Arrange（準備）
        Item item = new Item();
        item.setId(10L);
        item.setName("MacBook Pro");
        item.setSafeStockCount(1);

        EquipmentUnit targetUnit = new EquipmentUnit();
        targetUnit.setId(100L);
        targetUnit.setStatus(EquipmentStatus.RESERVED);
        targetUnit.setItem(item);

        EquipmentUnit remainingUnit = new EquipmentUnit();
        remainingUnit.setId(101L);
        remainingUnit.setStatus(EquipmentStatus.AVAILABLE);
        remainingUnit.setItem(item);

        item.setEquipmentUnits(List.of(targetUnit, remainingUnit));

        Request request = new Request();
        request.setId(401L);
        request.setEmployee(testEmployee);
        request.setRequestType(RequestType.BORROW);
        request.setStatus(RequestStatus.PENDING);
        request.setEquipmentUnit(targetUnit);

        when(requestRepository.findById(401L)).thenReturn(Optional.of(request));

        // Act（実行）
        requestService.approveRequest(401L);

        // Assert（検証）
        assertEquals(RequestStatus.APPROVED, request.getStatus());
        assertEquals(EquipmentStatus.IN_USE, targetUnit.getStatus());
        verify(equipmentUnitRepository, times(1)).save(targetUnit);
        verify(requestRepository, times(1)).save(request);
        verify(notificationService, never()).sendLowStockAlert(anyString(), anyInt());
        verify(notificationService, times(1))
                .sendApprovalResultNotification("test@example.com", 401L, RequestStatus.APPROVED);
    }

    @Test
    void 消耗品支給申請の承認時に在庫が安全基準未満なら在庫低下アラートと承認通知が送信されること() {
        // Arrange（準備）
        Item item = new Item();
        item.setId(20L);
        item.setName("コピー用紙 A4");
        item.setStockQuantity(3);
        item.setSafeStockCount(5);

        Request request = new Request();
        request.setId(402L);
        request.setEmployee(testEmployee);
        request.setRequestType(RequestType.CONSUME);
        request.setStatus(RequestStatus.PENDING);
        request.setItem(item);

        when(requestRepository.findById(402L)).thenReturn(Optional.of(request));

        // Act（実行）
        requestService.approveRequest(402L);

        // Assert（検証）
        assertEquals(RequestStatus.APPROVED, request.getStatus());
        verify(requestRepository, times(1)).save(request);
        verify(notificationService, times(1)).sendLowStockAlert("コピー用紙 A4", 3);
        verify(notificationService, times(1))
                .sendApprovalResultNotification("test@example.com", 402L, RequestStatus.APPROVED);
    }

    @Test
    void 既に承認済みの申請を再度承認しようとすると例外が発生すること() {
        // Arrange（準備）
        Request request = new Request();
        request.setId(403L);
        request.setEmployee(testEmployee);
        request.setStatus(RequestStatus.APPROVED);

        when(requestRepository.findById(403L)).thenReturn(Optional.of(request));

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            requestService.approveRequest(403L);
        });
        assertEquals("未承認の申請ではありません", exception.getMessage());
        verify(requestRepository, never()).save(any(Request.class));
    }

    @Test
    void 備品貸出申請を却下すると個体が利用可能に戻り却下通知が送信されること() {
        // Arrange（準備）
        EquipmentUnit unit = new EquipmentUnit();
        unit.setId(100L);
        unit.setStatus(EquipmentStatus.RESERVED);

        Request request = new Request();
        request.setId(500L);
        request.setEmployee(testEmployee);
        request.setRequestType(RequestType.BORROW);
        request.setStatus(RequestStatus.PENDING);
        request.setEquipmentUnit(unit);

        RejectReason rejectReason = new RejectReason();
        rejectReason.setId(1L);
        rejectReason.setReasonText("在庫不足のため");

        when(requestRepository.findById(500L)).thenReturn(Optional.of(request));
        when(rejectReasonRepository.findById(1L)).thenReturn(Optional.of(rejectReason));

        // Act（実行）
        requestService.rejectRequest(500L, 1L, "別案件で優先利用");

        // Assert（検証）
        assertEquals(EquipmentStatus.AVAILABLE, unit.getStatus());
        assertEquals(RequestStatus.REJECTED, request.getStatus());
        assertEquals(rejectReason, request.getRejectReason());
        assertEquals("別案件で優先利用", request.getRejectNote());
        verify(equipmentUnitRepository, times(1)).save(unit);
        verify(requestRepository, times(1)).save(request);
        verify(notificationService, times(1))
                .sendApprovalResultNotification("test@example.com", 500L, RequestStatus.REJECTED);
    }

    @Test
    void 消耗品支給申請を却下すると在庫が復元され却下通知が送信されること() {
        // Arrange（準備）
        Item item = new Item();
        item.setId(20L);
        item.setStockQuantity(5);

        Request request = new Request();
        request.setId(501L);
        request.setEmployee(testEmployee);
        request.setRequestType(RequestType.CONSUME);
        request.setStatus(RequestStatus.PENDING);
        request.setItem(item);
        request.setQuantity(3);

        RejectReason rejectReason = new RejectReason();
        rejectReason.setId(2L);
        rejectReason.setReasonText("申請内容に不備があるため");

        when(requestRepository.findById(501L)).thenReturn(Optional.of(request));
        when(rejectReasonRepository.findById(2L)).thenReturn(Optional.of(rejectReason));

        // Act（実行）
        requestService.rejectRequest(501L, 2L, "数量を再確認してください");

        // Assert（検証）
        assertEquals(8, item.getStockQuantity());
        assertEquals(RequestStatus.REJECTED, request.getStatus());
        verify(itemRepository, times(1)).save(item);
        verify(requestRepository, times(1)).save(request);
        verify(notificationService, times(1))
                .sendApprovalResultNotification("test@example.com", 501L, RequestStatus.REJECTED);
    }

    @Test
    void 未承認でない申請を却下しようとすると例外が発生すること() {
        // Arrange（準備）
        Request request = new Request();
        request.setId(502L);
        request.setStatus(RequestStatus.APPROVED);

        when(requestRepository.findById(502L)).thenReturn(Optional.of(request));

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            requestService.rejectRequest(502L, 1L, "メモ");
        });
        assertEquals("未承認の申請ではありません", exception.getMessage());
        verify(requestRepository, never()).save(any(Request.class));
    }

    @Test
    void 本人の承認待ち備品申請をキャンセルすると個体が利用可能に戻ること() {
        // Arrange（準備）
        EquipmentUnit unit = new EquipmentUnit();
        unit.setId(100L);
        unit.setStatus(EquipmentStatus.RESERVED);

        Request request = new Request();
        request.setId(600L);
        request.setEmployee(testEmployee);
        request.setRequestType(RequestType.BORROW);
        request.setStatus(RequestStatus.PENDING);
        request.setEquipmentUnit(unit);

        when(requestRepository.findById(600L)).thenReturn(Optional.of(request));

        // Act（実行）
        requestService.cancelRequest(600L, testEmployee);

        // Assert（検証）
        assertEquals(EquipmentStatus.AVAILABLE, unit.getStatus());
        assertEquals(RequestStatus.CANCELED, request.getStatus());
        verify(equipmentUnitRepository, times(1)).save(unit);
        verify(requestRepository, times(1)).save(request);
    }

    @Test
    void 本人の承認待ち消耗品申請をキャンセルすると在庫数が復元されること() {
        // Arrange（準備）
        Item item = new Item();
        item.setId(20L);
        item.setStockQuantity(5);

        Request request = new Request();
        request.setId(601L);
        request.setEmployee(testEmployee);
        request.setRequestType(RequestType.CONSUME);
        request.setStatus(RequestStatus.PENDING);
        request.setItem(item);
        request.setQuantity(2);

        when(requestRepository.findById(601L)).thenReturn(Optional.of(request));

        // Act（実行）
        requestService.cancelRequest(601L, testEmployee);

        // Assert（検証）
        assertEquals(7, item.getStockQuantity());
        assertEquals(RequestStatus.CANCELED, request.getStatus());
        verify(itemRepository, times(1)).save(item);
        verify(requestRepository, times(1)).save(request);
    }

    @Test
    void 貸出中の個体を備品申請しようとすると例外が発生し保存されないこと() {
        // Arrange（準備）
        Item equipmentItem = new Item();
        equipmentItem.setId(10L);
        equipmentItem.setItemType(ItemType.EQUIPMENT);

        EquipmentUnit unit = new EquipmentUnit();
        unit.setId(100L);
        unit.setStatus(EquipmentStatus.IN_USE);
        unit.setItem(equipmentItem);

        RequestForm form = new RequestForm();
        form.setItemId(10L);
        form.setEquipmentUnitId(100L);
        form.setRequestReasonId(1L);

        when(itemRepository.findById(10L)).thenReturn(Optional.of(equipmentItem));
        when(requestReasonRepository.findById(1L)).thenReturn(Optional.of(testReason));
        when(equipmentUnitRepository.findById(100L)).thenReturn(Optional.of(unit));

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            requestService.createRequest(form, testEmployee);
        });
        assertEquals("選択された個体は現在貸出不可です", exception.getMessage());
        verify(requestRepository, never()).save(any(Request.class));
    }

    @Test
    void レンタル期限単位がWEEKの場合に週数に応じた返却予定日が設定されること() {
        // Arrange（準備）
        Item equipmentItem = createEquipmentItemWithPeriod(2, PeriodUnit.WEEK);
        EquipmentUnit unit = createAvailableUnit(100L, equipmentItem);
        RequestForm form = createBorrowForm(10L, 100L);

        when(itemRepository.findById(10L)).thenReturn(Optional.of(equipmentItem));
        when(requestReasonRepository.findById(1L)).thenReturn(Optional.of(testReason));
        when(equipmentUnitRepository.findById(100L)).thenReturn(Optional.of(unit));

        // Act（実行）
        LocalDateTime before = LocalDateTime.now();
        requestService.createRequest(form, testEmployee);
        LocalDateTime after = LocalDateTime.now();

        // Assert（検証）
        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestRepository, times(1)).save(captor.capture());
        LocalDateTime dueDate = captor.getValue().getDueDate();
        assertNotNull(dueDate);
        assertFalse(dueDate.isBefore(before.plusWeeks(2)));
        assertFalse(dueDate.isAfter(after.plusWeeks(2)));
        verify(notificationService, times(1)).sendRequestNotification(testEmployee.getDisplayName());
    }

    @Test
    void レンタル期限単位がMONTHの場合に月数に応じた返却予定日が設定されること() {
        // Arrange（準備）
        Item equipmentItem = createEquipmentItemWithPeriod(3, PeriodUnit.MONTH);
        EquipmentUnit unit = createAvailableUnit(101L, equipmentItem);
        RequestForm form = createBorrowForm(10L, 101L);

        when(itemRepository.findById(10L)).thenReturn(Optional.of(equipmentItem));
        when(requestReasonRepository.findById(1L)).thenReturn(Optional.of(testReason));
        when(equipmentUnitRepository.findById(101L)).thenReturn(Optional.of(unit));

        // Act（実行）
        LocalDateTime before = LocalDateTime.now();
        requestService.createRequest(form, testEmployee);
        LocalDateTime after = LocalDateTime.now();

        // Assert（検証）
        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestRepository, times(1)).save(captor.capture());
        LocalDateTime dueDate = captor.getValue().getDueDate();
        assertNotNull(dueDate);
        assertFalse(dueDate.isBefore(before.plusMonths(3)));
        assertFalse(dueDate.isAfter(after.plusMonths(3)));
        verify(notificationService, times(1)).sendRequestNotification(testEmployee.getDisplayName());
    }

    @Test
    void レンタル期限単位がYEARの場合に年数に応じた返却予定日が設定されること() {
        // Arrange（準備）
        Item equipmentItem = createEquipmentItemWithPeriod(1, PeriodUnit.YEAR);
        EquipmentUnit unit = createAvailableUnit(102L, equipmentItem);
        RequestForm form = createBorrowForm(10L, 102L);

        when(itemRepository.findById(10L)).thenReturn(Optional.of(equipmentItem));
        when(requestReasonRepository.findById(1L)).thenReturn(Optional.of(testReason));
        when(equipmentUnitRepository.findById(102L)).thenReturn(Optional.of(unit));

        // Act（実行）
        LocalDateTime before = LocalDateTime.now();
        requestService.createRequest(form, testEmployee);
        LocalDateTime after = LocalDateTime.now();

        // Assert（検証）
        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestRepository, times(1)).save(captor.capture());
        LocalDateTime dueDate = captor.getValue().getDueDate();
        assertNotNull(dueDate);
        assertFalse(dueDate.isBefore(before.plusYears(1)));
        assertFalse(dueDate.isAfter(after.plusYears(1)));
        verify(notificationService, times(1)).sendRequestNotification(testEmployee.getDisplayName());
    }

    @Test
    void レンタル期限が未設定の場合は1週間後が返却予定日として設定されること() {
        // Arrange（準備）
        Item equipmentItem = createEquipmentItemWithPeriod(null, null);
        EquipmentUnit unit = createAvailableUnit(103L, equipmentItem);
        RequestForm form = createBorrowForm(10L, 103L);

        when(itemRepository.findById(10L)).thenReturn(Optional.of(equipmentItem));
        when(requestReasonRepository.findById(1L)).thenReturn(Optional.of(testReason));
        when(equipmentUnitRepository.findById(103L)).thenReturn(Optional.of(unit));

        // Act（実行）
        LocalDateTime before = LocalDateTime.now();
        requestService.createRequest(form, testEmployee);
        LocalDateTime after = LocalDateTime.now();

        // Assert（検証）
        ArgumentCaptor<Request> captor = ArgumentCaptor.forClass(Request.class);
        verify(requestRepository, times(1)).save(captor.capture());
        LocalDateTime dueDate = captor.getValue().getDueDate();
        assertNotNull(dueDate);
        assertFalse(dueDate.isBefore(before.plusWeeks(1)));
        assertFalse(dueDate.isAfter(after.plusWeeks(1)));
        verify(notificationService, times(1)).sendRequestNotification(testEmployee.getDisplayName());
    }

    private Item createEquipmentItemWithPeriod(Integer value, PeriodUnit unit) {
        Item item = new Item();
        item.setId(10L);
        item.setItemType(ItemType.EQUIPMENT);
        item.setRentalPeriodValue(value);
        item.setRentalPeriodUnit(unit);
        return item;
    }

    private EquipmentUnit createAvailableUnit(Long unitId, Item item) {
        EquipmentUnit unit = new EquipmentUnit();
        unit.setId(unitId);
        unit.setStatus(EquipmentStatus.AVAILABLE);
        unit.setItem(item);
        return unit;
    }

    private RequestForm createBorrowForm(Long itemId, Long unitId) {
        RequestForm form = new RequestForm();
        form.setItemId(itemId);
        form.setEquipmentUnitId(unitId);
        form.setRequestReasonId(1L);
        return form;
    }
}