package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.form.AddressForm;
import com.se.project.resaleplatform.dto.vo.UserAddressVo;
import com.se.project.resaleplatform.entity.UserAddress;
import com.se.project.resaleplatform.mapper.UserAddressMapper;
import com.se.project.resaleplatform.service.IAddressService;
import com.se.project.resaleplatform.utils.UserHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        save(buildAddress(addressForm, UserHolder.requireUserId()));
    }

    @Override
    public void updateAddress(Long id, AddressForm addressForm) {
        LambdaUpdateWrapper<UserAddress> uw = new LambdaUpdateWrapper<UserAddress>()
                .set(UserAddress::getAddress, addressForm)
                .set(UserAddress::getName, addressForm.getReceiverName())
                .set(UserAddress::getPhone, addressForm.getReceiverPhone())
                .set(UserAddress::getUpdateTime, LocalDateTime.now())
                .eq(UserAddress::getId, id);
        update(uw);
    }

    @Override
    public void deleteAddress(Long id) {
        removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultAddress(Long id) {
        // 1. 先把已有的默认地址全部取消默认
        List<UserAddress> defaults = list(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getIsDefault, true));
        for (UserAddress address : defaults) {
            address.setIsDefault(false);
            updateById(address);
        }
        // 2. 再设新的默认地址
        LambdaUpdateWrapper<UserAddress> uw = new LambdaUpdateWrapper<UserAddress>()
                .set(UserAddress::getIsDefault, true)
                .set(UserAddress::getUpdateTime, LocalDateTime.now())
                .eq(UserAddress::getId, id);
        update(uw);
    }

    // ==================== 私有方法 ====================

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
