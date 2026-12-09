package com.se.project.resaleplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.dto.form.AddressForm;
import com.se.project.resaleplatform.entity.UserAddress;
import com.se.project.resaleplatform.mapper.UserAddressMapper;
import com.se.project.resaleplatform.service.IAddressService;
import com.se.project.resaleplatform.utils.UserHolder;
import com.se.project.resaleplatform.vo.UserAddressVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AddressService extends ServiceImpl<UserAddressMapper, UserAddress> implements IAddressService{
    @Override
    public Result getAddresses() {
        Long userId = UserHolder.requireUserId();
        List<UserAddressVO> list = list(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId)
                .orderByDesc(UserAddress::getIsDefault)
                .orderByDesc(UserAddress::getCreateTime))
                .stream()
                .map(a -> new UserAddressVO(
                        a.getId(), a.getName(), a.getPhone(), a.getAddress(),
                        Boolean.TRUE.equals(a.getIsDefault())))
                .toList();
        return Result.success(list, list.size());
    }

    @Override
    public Result addAddress(AddressForm addressForm) {
        Long userId = UserHolder.requireUserId();
        UserAddress address = new UserAddress();
        address.setAddress(addressForm.getReceiverAddress());
        address.setName(addressForm.getReceiverName());
        address.setPhone(addressForm.getReceiverPhone());
        address.setCreateTime(LocalDateTime.now());
        address.setUserId(userId);

        save(address);
        return Result.success();
    }

    @Override
    public Result updateAddress(Long id, AddressForm addressForm) {
        Long userId = UserHolder.requireUserId();
        LambdaUpdateWrapper<UserAddress> uw = new LambdaUpdateWrapper<UserAddress>()
                .set(UserAddress::getAddress, addressForm)
                .set(UserAddress::getName, addressForm.getReceiverName())
                .set(UserAddress::getPhone, addressForm.getReceiverPhone())
                .set(UserAddress::getUpdateTime, LocalDateTime.now())
                .eq(UserAddress::getId, id);
        update(uw);
        return Result.success();
    }

    @Override
    public Result deleteAddress(Long id) {
        removeById(id);
        return Result.success();
    }

    @Override
    public Result setDefaultAddress(Long id) {
        Long userId = UserHolder.requireUserId();
        LambdaUpdateWrapper<UserAddress> uw = new LambdaUpdateWrapper<UserAddress>()
                .set(UserAddress::getIsDefault, true)
                .set(UserAddress::getUpdateTime, LocalDateTime.now())
                .eq(UserAddress::getId, id);
        update(uw);
        return Result.success();
    }
}
