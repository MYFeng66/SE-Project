package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.form.AddressForm;
import com.se.project.resaleplatform.dto.vo.UserAddressVo;
import com.se.project.resaleplatform.entity.UserAddress;

import java.util.List;

/** 收货地址（M4） */
public interface IAddressService extends IService<UserAddress> {

    /** 我的收货地址，默认地址置顶 */
    List<UserAddressVo> getAddresses();

    /** 新增收货地址 */
    void addAddress(AddressForm addressForm);

    /** 修改收货地址 */
    void updateAddress(Long id, AddressForm addressForm);

    /** 删除收货地址 */
    void deleteAddress(Long id);

    /** 设为默认地址 */
    void setDefaultAddress(Long id);
}
