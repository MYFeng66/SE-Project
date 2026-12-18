package com.se.project.resaleplatform.service;

import com.se.project.resaleplatform.dto.form.AddressForm;
import com.se.project.resaleplatform.dto.vo.UserAddressVo;
import com.se.project.resaleplatform.entity.UserAddress;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.UserAddressMapper;
import com.se.project.resaleplatform.service.impl.AddressService;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.UserHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AddressService 归属校验与地址维护单元测试。
 */
@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private UserAddressMapper userAddressMapper;

    private AddressService addressService;

    private static final Long OWNER_ID = 2L;
    private static final Long OTHER_ID = 3L;
    private static final Long ADDRESS_ID = 10L;

    @BeforeEach
    void setUp() {
        addressService = new AddressService();
        ReflectionTestUtils.setField(addressService, "baseMapper", userAddressMapper);
    }

    @AfterEach
    void tearDown() {
        UserHolder.remove();
    }

    private UserAddress address(Long id, Long userId) {
        UserAddress a = new UserAddress();
        a.setId(id);
        a.setUserId(userId);
        a.setName("张三");
        a.setPhone("13800001111");
        a.setAddress("一号宿舍楼 101");
        a.setIsDefault(false);
        a.setCreateTime(LocalDateTime.now());
        return a;
    }

    private AddressForm form() {
        AddressForm form = new AddressForm();
        form.setReceiverName("李四");
        form.setReceiverPhone("13900002222");
        form.setReceiverAddress("二号宿舍楼 202");
        return form;
    }

    @Test
    @DisplayName("updateAddress：不能修改他人的收货地址")
    void updateAddress_otherUsersAddress_shouldThrow() {
        UserHolder.set(OTHER_ID, Role.USER, "t");
        when(userAddressMapper.selectById(ADDRESS_ID)).thenReturn(address(ADDRESS_ID, OWNER_ID));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> addressService.updateAddress(ADDRESS_ID, form()));
        assertEquals("只能操作自己的收货地址", ex.getMessage());
        verify(userAddressMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("updateAddress：地址不存在抛出业务异常")
    void updateAddress_notFound_shouldThrow() {
        UserHolder.set(OWNER_ID, Role.USER, "t");
        when(userAddressMapper.selectById(ADDRESS_ID)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> addressService.updateAddress(ADDRESS_ID, form()));
        assertEquals("收货地址不存在", ex.getMessage());
    }

    @Test
    @DisplayName("deleteAddress：不能删除他人的收货地址")
    void deleteAddress_otherUsersAddress_shouldThrow() {
        UserHolder.set(OTHER_ID, Role.USER, "t");
        when(userAddressMapper.selectById(ADDRESS_ID)).thenReturn(address(ADDRESS_ID, OWNER_ID));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> addressService.deleteAddress(ADDRESS_ID));
        assertEquals("只能操作自己的收货地址", ex.getMessage());
        verify(userAddressMapper, never()).deleteById(any(Long.class));
    }

    @Test
    @DisplayName("deleteAddress：删除自己的收货地址")
    void deleteAddress_ownAddress_shouldDelete() {
        UserHolder.set(OWNER_ID, Role.USER, "t");
        when(userAddressMapper.selectById(ADDRESS_ID)).thenReturn(address(ADDRESS_ID, OWNER_ID));

        addressService.deleteAddress(ADDRESS_ID);

        verify(userAddressMapper).deleteById(ADDRESS_ID);
    }

    @Test
    @DisplayName("setDefaultAddress：不能把他人地址设为默认")
    void setDefaultAddress_otherUsersAddress_shouldThrow() {
        UserHolder.set(OTHER_ID, Role.USER, "t");
        when(userAddressMapper.selectById(ADDRESS_ID)).thenReturn(address(ADDRESS_ID, OWNER_ID));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> addressService.setDefaultAddress(ADDRESS_ID));
        assertEquals("只能操作自己的收货地址", ex.getMessage());
        verify(userAddressMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("getAddresses：返回当前用户的地址视图")
    void getAddresses_shouldReturnOwnAddressViews() {
        UserHolder.set(OWNER_ID, Role.USER, "t");
        UserAddress a = address(ADDRESS_ID, OWNER_ID);
        a.setIsDefault(true);
        when(userAddressMapper.selectList(any())).thenReturn(List.of(a));

        List<UserAddressVo> list = addressService.getAddresses();

        assertEquals(1, list.size());
        assertEquals(ADDRESS_ID, list.get(0).getAddressId());
        assertEquals("张三", list.get(0).getReceiverName());
        assertEquals("13800001111", list.get(0).getReceiverPhone());
        assertEquals("一号宿舍楼 101", list.get(0).getReceiverAddress());
        assertEquals(Boolean.TRUE, list.get(0).getIsDefault());
    }

    @Test
    @DisplayName("addAddress：写入当前用户与表单字段")
    void addAddress_shouldSaveWithCurrentUser() {
        UserHolder.set(OWNER_ID, Role.USER, "t");

        addressService.addAddress(form());

        ArgumentCaptor<UserAddress> captor = ArgumentCaptor.forClass(UserAddress.class);
        verify(userAddressMapper).insert(captor.capture());
        UserAddress saved = captor.getValue();
        assertEquals(OWNER_ID, saved.getUserId());
        assertEquals("李四", saved.getName());
        assertEquals("13900002222", saved.getPhone());
        assertEquals("二号宿舍楼 202", saved.getAddress());
        assertNotNull(saved.getCreateTime());
    }

    @Test
    @DisplayName("addAddress：表单为空或不完整抛出业务异常")
    void addAddress_incompleteForm_shouldThrow() {
        UserHolder.set(OWNER_ID, Role.USER, "t");
        assertThrows(BusinessException.class, () -> addressService.addAddress(null));

        AddressForm blank = form();
        blank.setReceiverName(" ");
        BusinessException ex = assertThrows(BusinessException.class, () -> addressService.addAddress(blank));
        assertEquals("收货地址不完整", ex.getMessage());

        AddressForm blankPhone = form();
        blankPhone.setReceiverPhone(null);
        ex = assertThrows(BusinessException.class, () -> addressService.addAddress(blankPhone));
        assertEquals("收货地址不完整", ex.getMessage());
        verify(userAddressMapper, never()).insert(any(UserAddress.class));
    }

    @Test
    @DisplayName("addAddress：超长字段抛出业务异常")
    void addAddress_overlongField_shouldThrow() {
        UserHolder.set(OWNER_ID, Role.USER, "t");
        AddressForm longName = form();
        longName.setReceiverName("a".repeat(33));
        BusinessException ex = assertThrows(BusinessException.class, () -> addressService.addAddress(longName));
        assertEquals("收货地址内容过长", ex.getMessage());

        AddressForm longPhone = form();
        longPhone.setReceiverPhone("1".repeat(21));
        assertThrows(BusinessException.class, () -> addressService.addAddress(longPhone));

        AddressForm longAddress = form();
        longAddress.setReceiverAddress("a".repeat(201));
        assertThrows(BusinessException.class, () -> addressService.addAddress(longAddress));
        verify(userAddressMapper, never()).insert(any(UserAddress.class));
    }

    @Test
    @DisplayName("updateAddress：表单为空或超长抛出业务异常")
    void updateAddress_invalidForm_shouldThrow() {
        UserHolder.set(OWNER_ID, Role.USER, "t");
        assertThrows(BusinessException.class, () -> addressService.updateAddress(ADDRESS_ID, null));

        AddressForm overlong = form();
        overlong.setReceiverAddress("a".repeat(201));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> addressService.updateAddress(ADDRESS_ID, overlong));
        assertEquals("收货地址内容过长", ex.getMessage());
        verify(userAddressMapper, never()).update(any(), any());
    }
}
