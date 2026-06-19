package com.express.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import java.util.Objects;

@TableName("express_record")
public class ExpressRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String trackingNumber;
    private String expressCompany;
    private String receiverName;
    private String receiverPhone;
    private String pickupCode;
    private String shelfCode;
    private String status;
    private String abnormalReason;
    private LocalDateTime inboundTime;
    private LocalDateTime pickupTime;
    private Long inboundOperatorId;
    private String inboundOperatorName;
    private Long pickupOperatorId;
    private String pickupOperatorName;
    // 新增：关联取件人ID
    private Long recipientId;
    // 新增：代取员工信息
    private Long proxyEmployeeId;
    private String proxyEmployeeName;
    private LocalDateTime proxyTime;
    @TableLogic
    private Integer deleted;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    public ExpressRecord() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public String getExpressCompany() {
        return expressCompany;
    }

    public void setExpressCompany(String expressCompany) {
        this.expressCompany = expressCompany;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public String getReceiverPhone() {
        return receiverPhone;
    }

    public void setReceiverPhone(String receiverPhone) {
        this.receiverPhone = receiverPhone;
    }

    public String getPickupCode() {
        return pickupCode;
    }

    public void setPickupCode(String pickupCode) {
        this.pickupCode = pickupCode;
    }

    public String getShelfCode() {
        return shelfCode;
    }

    public void setShelfCode(String shelfCode) {
        this.shelfCode = shelfCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAbnormalReason() {
        return abnormalReason;
    }

    public void setAbnormalReason(String abnormalReason) {
        this.abnormalReason = abnormalReason;
    }

    public LocalDateTime getInboundTime() {
        return inboundTime;
    }

    public void setInboundTime(LocalDateTime inboundTime) {
        this.inboundTime = inboundTime;
    }

    public LocalDateTime getPickupTime() {
        return pickupTime;
    }

    public void setPickupTime(LocalDateTime pickupTime) {
        this.pickupTime = pickupTime;
    }

    public Long getInboundOperatorId() {
        return inboundOperatorId;
    }

    public void setInboundOperatorId(Long inboundOperatorId) {
        this.inboundOperatorId = inboundOperatorId;
    }

    public String getInboundOperatorName() {
        return inboundOperatorName;
    }

    public void setInboundOperatorName(String inboundOperatorName) {
        this.inboundOperatorName = inboundOperatorName;
    }

    public Long getPickupOperatorId() {
        return pickupOperatorId;
    }

    public void setPickupOperatorId(Long pickupOperatorId) {
        this.pickupOperatorId = pickupOperatorId;
    }

    public String getPickupOperatorName() {
        return pickupOperatorName;
    }

    public void setPickupOperatorName(String pickupOperatorName) {
        this.pickupOperatorName = pickupOperatorName;
    }

    public Long getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(Long recipientId) {
        this.recipientId = recipientId;
    }

    public Long getProxyEmployeeId() {
        return proxyEmployeeId;
    }

    public void setProxyEmployeeId(Long proxyEmployeeId) {
        this.proxyEmployeeId = proxyEmployeeId;
    }

    public String getProxyEmployeeName() {
        return proxyEmployeeName;
    }

    public void setProxyEmployeeName(String proxyEmployeeName) {
        this.proxyEmployeeName = proxyEmployeeName;
    }

    public LocalDateTime getProxyTime() {
        return proxyTime;
    }

    public void setProxyTime(LocalDateTime proxyTime) {
        this.proxyTime = proxyTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    @Override
    public String toString() {
        return "ExpressRecord{" +
                "id=" + id +
                ", trackingNumber='" + trackingNumber + '\'' +
                ", expressCompany='" + expressCompany + '\'' +
                ", receiverName='" + receiverName + '\'' +
                ", receiverPhone='" + receiverPhone + '\'' +
                ", pickupCode='" + pickupCode + '\'' +
                ", shelfCode='" + shelfCode + '\'' +
                ", status='" + status + '\'' +
                ", abnormalReason='" + abnormalReason + '\'' +
                ", inboundTime=" + inboundTime +
                ", pickupTime=" + pickupTime +
                ", inboundOperatorId=" + inboundOperatorId +
                ", inboundOperatorName='" + inboundOperatorName + '\'' +
                ", pickupOperatorId=" + pickupOperatorId +
                ", pickupOperatorName='" + pickupOperatorName + '\'' +
                ", recipientId=" + recipientId +
                ", proxyEmployeeId=" + proxyEmployeeId +
                ", proxyEmployeeName='" + proxyEmployeeName + '\'' +
                ", proxyTime=" + proxyTime +
                ", deleted=" + deleted +
                ", createTime=" + createTime +
                ", updateTime=" + updateTime +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ExpressRecord that = (ExpressRecord) o;
        return Objects.equals(id, that.id) &&
                Objects.equals(trackingNumber, that.trackingNumber) &&
                Objects.equals(expressCompany, that.expressCompany) &&
                Objects.equals(receiverName, that.receiverName) &&
                Objects.equals(receiverPhone, that.receiverPhone) &&
                Objects.equals(pickupCode, that.pickupCode) &&
                Objects.equals(shelfCode, that.shelfCode) &&
                Objects.equals(status, that.status) &&
                Objects.equals(abnormalReason, that.abnormalReason) &&
                Objects.equals(inboundTime, that.inboundTime) &&
                Objects.equals(pickupTime, that.pickupTime) &&
                Objects.equals(inboundOperatorId, that.inboundOperatorId) &&
                Objects.equals(inboundOperatorName, that.inboundOperatorName) &&
                Objects.equals(pickupOperatorId, that.pickupOperatorId) &&
                Objects.equals(pickupOperatorName, that.pickupOperatorName) &&
                Objects.equals(recipientId, that.recipientId) &&
                Objects.equals(proxyEmployeeId, that.proxyEmployeeId) &&
                Objects.equals(proxyEmployeeName, that.proxyEmployeeName) &&
                Objects.equals(proxyTime, that.proxyTime) &&
                Objects.equals(deleted, that.deleted) &&
                Objects.equals(createTime, that.createTime) &&
                Objects.equals(updateTime, that.updateTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, trackingNumber, expressCompany, receiverName, receiverPhone,
                pickupCode, shelfCode, status, abnormalReason, inboundTime, pickupTime,
                inboundOperatorId, inboundOperatorName, pickupOperatorId, pickupOperatorName,
                recipientId, proxyEmployeeId, proxyEmployeeName, proxyTime,
                deleted, createTime, updateTime);
    }
}