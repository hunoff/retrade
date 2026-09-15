package com.retrade.user.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 收货地址创建/更新请求（POST/PUT /api/v1/users/addresses）。
 */
@Schema(description = "收货地址创建/更新请求（POST/PUT /api/v1/users/addresses）")
public class AddressRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "receiver")
    private String receiver;

    @NotBlank
    @Size(max = 20)
    @Schema(description = "phone")
    private String phone;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "province")
    private String province;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "city")
    private String city;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "district")
    private String district;

    @NotBlank
    @Size(max = 255)
    @Schema(description = "detail")
    private String detail;

    /** 0 否 1 默认 */
    @Schema(description = "0 否 1 默认")
    private Integer isDefault = 0;

    public String getReceiver() {
        return receiver;
    }

    public void setReceiver(String receiver) {
        this.receiver = receiver;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getProvince() {
        return province;
    }

    public void setProvince(String province) {
        this.province = province;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Integer getIsDefault() {
        return isDefault;
    }

    public void setIsDefault(Integer isDefault) {
        this.isDefault = isDefault;
    }
}
