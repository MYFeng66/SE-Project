package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.form.AddressForm;
import com.se.project.resaleplatform.dto.vo.UserAddressVo;
import com.se.project.resaleplatform.entity.UserAddress;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.UserAddressMapper;
import com.se.project.resaleplatform.service.IAddressService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 收货地址实现。
 */
@Service
public class AddressService extends ServiceImpl<UserAddressMapper, UserAddress> implements IAddressService {

    @Override
    public List<UserAddressVo> getAddresses() {
        Long userId = UserHolder.requireUserId();
        return list(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId)
                .orderByDesc(UserAddress::getIsDefault)
                .orderByDesc(UserAddress::getCreateTime))
                .stream()
                .map(a -> new UserAddressVo(
                        a.getId(), a.getName(), a.getPhone(), a.getAddress(),
                        Boolean.TRUE.equals(a.getIsDefault())))
                .toList();
    }

    @Override
    public void addAddress(AddressForm addressForm) {
        validateForm(addressForm);
        save(buildAddress(addressForm, UserHolder.requireUserId()));
    }

    @Override
    public void updateAddress(Long id, AddressForm addressForm) {
        validateForm(addressForm);
        Long userId = UserHolder.requireUserId();
        requireOwnedAddress(id, userId);
        LambdaUpdateWrapper<UserAddress> uw = new LambdaUpdateWrapper<UserAddress>()
                .set(UserAddress::getAddress, addressForm.getReceiverAddress())
                .set(UserAddress::getName, addressForm.getReceiverName())
                .set(UserAddress::getPhone, addressForm.getReceiverPhone())
                .set(UserAddress::getUpdateTime, LocalDateTime.now())
                .eq(UserAddress::getId, id)
                .eq(UserAddress::getUserId, userId);
        update(uw);
    }

    @Override
    public void deleteAddress(Long id) {
        Long userId = UserHolder.requireUserId();
        requireOwnedAddress(id, userId);
        removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultAddress(Long id) {
        Long userId = UserHolder.requireUserId();
        requireOwnedAddress(id, userId);
        // 1. 只取消当前用户已有的默认地址
        LambdaUpdateWrapper<UserAddress> reset = new LambdaUpdateWrapper<UserAddress>()
                .set(UserAddress::getIsDefault, false)
                .eq(UserAddress::getUserId, userId)
                .eq(UserAddress::getIsDefault, true);
        update(reset);
        // 2. 再设新的默认地址
        LambdaUpdateWrapper<UserAddress> uw = new LambdaUpdateWrapper<UserAddress>()
                .set(UserAddress::getIsDefault, true)
                .set(UserAddress::getUpdateTime, LocalDateTime.now())
                .eq(UserAddress::getId, id)
                .eq(UserAddress::getUserId, userId);
        update(uw);
    }

    // ==================== 私有方法 ====================

    private void validateForm(AddressForm form) {
        if (form == null
                || !StringUtils.hasText(form.getReceiverName())
                || !StringUtils.hasText(form.getReceiverPhone())
                || !StringUtils.hasText(form.getReceiverAddress())) {
            throw new BusinessException("收货地址不完整");
        }
        if (form.getReceiverName().length() > 32
                || form.getReceiverPhone().length() > 20
                || form.getReceiverAddress().length() > 200) {
            throw new BusinessException("收货地址内容过长");
        }
    }

    private UserAddress requireOwnedAddress(Long id, Long userId) {
        UserAddress address = getById(id);
        if (address == null) {
            throw new BusinessException("收货地址不存在");
        }
        if (!userId.equals(address.getUserId())) {
            throw new BusinessException("只能操作自己的收货地址");
        }
        return address;
    }

    private UserAddress buildAddress(AddressForm form, Long userId) {
        UserAddress address = new UserAddress();
        address.setAddress(form.getReceiverAddress());
        address.setName(form.getReceiverName());
        address.setPhone(form.getReceiverPhone());
        address.setCreateTime(LocalDateTime.now());
        address.setUserId(userId);
        return address;
    }
}
