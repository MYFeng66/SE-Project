package com.se.project.resaleplatform.dto.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 收货地址响应视图。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserAddressVo {
    private Long addressId;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private Boolean isDefault;
}
