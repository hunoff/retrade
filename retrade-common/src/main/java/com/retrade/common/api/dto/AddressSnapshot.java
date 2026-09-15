package com.retrade.common.api.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 收货地址快照（跨模块传输对象，置于 retrade-common）。
 *
 * <p>交易域拿到后序列化为 {@code orders.address_snapshot} 的 JSON 落库，避免下单后地址变更导致订单信息失真。</p>
 */
@Schema(description = "收货地址快照（跨模块传输对象，置于 retrade-common）")
public class AddressSnapshot implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "receiver")
    private String receiver;
    @Schema(description = "phone")
    private String phone;
    @Schema(description = "province")
    private String province;
    @Schema(description = "city")
    private String city;
    @Schema(description = "district")
    private String district;
    @Schema(description = "detail")
    private String detail;

    public AddressSnapshot() {
    }

    public AddressSnapshot(String receiver, String phone, String province,
                            String city, String district, String detail) {
        this.receiver = receiver;
        this.phone = phone;
        this.province = province;
        this.city = city;
        this.district = district;
        this.detail = detail;
    }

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
}
