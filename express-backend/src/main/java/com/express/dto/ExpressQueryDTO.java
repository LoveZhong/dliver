package com.express.dto;

import java.util.Objects;

public class ExpressQueryDTO {
    private String status;
    private String trackingNumber;
    private String receiverPhone;
    private String expressCompany;
    private String shelfCode;
    private String startDate;
    private String endDate;
    private Integer page = 1;
    private Integer pageSize = 10;

    public ExpressQueryDTO() {
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public String getReceiverPhone() {
        return receiverPhone;
    }

    public void setReceiverPhone(String receiverPhone) {
        this.receiverPhone = receiverPhone;
    }

    public String getExpressCompany() {
        return expressCompany;
    }

    public void setExpressCompany(String expressCompany) {
        this.expressCompany = expressCompany;
    }

    public String getShelfCode() {
        return shelfCode;
    }

    public void setShelfCode(String shelfCode) {
        this.shelfCode = shelfCode;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    @Override
    public String toString() {
        return "ExpressQueryDTO{" +
                "status='" + status + '\'' +
                ", trackingNumber='" + trackingNumber + '\'' +
                ", receiverPhone='" + receiverPhone + '\'' +
                ", expressCompany='" + expressCompany + '\'' +
                ", shelfCode='" + shelfCode + '\'' +
                ", startDate='" + startDate + '\'' +
                ", endDate='" + endDate + '\'' +
                ", page=" + page +
                ", pageSize=" + pageSize +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ExpressQueryDTO that = (ExpressQueryDTO) o;
        return Objects.equals(status, that.status) &&
                Objects.equals(trackingNumber, that.trackingNumber) &&
                Objects.equals(receiverPhone, that.receiverPhone) &&
                Objects.equals(expressCompany, that.expressCompany) &&
                Objects.equals(shelfCode, that.shelfCode) &&
                Objects.equals(startDate, that.startDate) &&
                Objects.equals(endDate, that.endDate) &&
                Objects.equals(page, that.page) &&
                Objects.equals(pageSize, that.pageSize);
    }

    @Override
    public int hashCode() {
        return Objects.hash(status, trackingNumber, receiverPhone, expressCompany, shelfCode,
                startDate, endDate, page, pageSize);
    }
}