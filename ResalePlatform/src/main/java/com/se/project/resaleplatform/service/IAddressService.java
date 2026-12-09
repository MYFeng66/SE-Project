package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.dto.form.AddressForm;
import com.se.project.resaleplatform.entity.UserAddress;
import org.springframework.stereotype.Service;

public interface IAddressService extends IService<UserAddress> {
    Result getAddresses();

    Result addAddress(AddressForm addressForm);

    Result updateAddress(Long id, AddressForm addressForm);

    Result deleteAddress(Long id);

    Result setDefaultAddress(Long id);
}
