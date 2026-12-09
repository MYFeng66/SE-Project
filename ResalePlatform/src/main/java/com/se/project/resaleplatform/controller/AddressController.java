package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.dto.form.AddressForm;
import com.se.project.resaleplatform.service.IAddressService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("addresses")
public class AddressController {

    private final IAddressService addressService;

    public AddressController(IAddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public Result queryAddresses(){
        return addressService.getAddresses();
    }

    @PostMapping
    public Result addAddress(@RequestBody AddressForm addressForm){
        return addressService.addAddress(addressForm);
    }

    @PutMapping("{id}")
    public Result modifyAddress(@RequestBody AddressForm addressForm,
                                @PathVariable("id") Long id){
        return addressService.updateAddress(id, addressForm);
    }

    @DeleteMapping("{id}")
    public Result deleteAddress(@PathVariable("id") Long id){
        return addressService.deleteAddress(id);
    }


    @PostMapping("{id}/default")
    public Result setDefaultAddress(@PathVariable("id") Long id){
        return addressService.setDefaultAddress(id);
    }
}
