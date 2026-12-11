package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.form.AddressForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.dto.vo.UserAddressVo;
import com.se.project.resaleplatform.service.IAddressService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 收货地址 */
@RestController
@RequestMapping("/addresses")
public class AddressController {

    private final IAddressService addressService;

    public AddressController(IAddressService addressService) {
        this.addressService = addressService;
    }

    /** 我的收货地址 */
    @GetMapping
    public Result list() {
        List<UserAddressVo> addresses = addressService.getAddresses();
        return Result.success(addresses, addresses.size());
    }

    /** 新增收货地址 */
    @PostMapping
    public Result create(@RequestBody AddressForm addressForm) {
        addressService.addAddress(addressForm);
        return Result.success();
    }

    /** 修改收货地址 */
    @PutMapping("/{id}")
    public Result update(@PathVariable Long id, @RequestBody AddressForm addressForm) {
        addressService.updateAddress(id, addressForm);
        return Result.success();
    }

    /** 删除收货地址 */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        addressService.deleteAddress(id);
        return Result.success();
    }

    /** 设为默认地址 */
    @PostMapping("/{id}/default")
    public Result setDefault(@PathVariable Long id) {
        addressService.setDefaultAddress(id);
        return Result.success();
    }
}
