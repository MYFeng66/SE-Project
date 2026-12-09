package com.se.project.resaleplatform.dto.form;

import lombok.Data;

@Data
public class AddressForm {
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private Boolean isDefault;
}
