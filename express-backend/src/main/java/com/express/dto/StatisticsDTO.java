package com.express.dto;

import java.util.Objects;

public class StatisticsDTO {
    private Long todayInbound;
    private Long todayPickup;
    private Long monthInbound;
    private Long monthPickup;
    private Long timeoutCount;
    private Double timeoutRate;
    private Long totalPending;

    public StatisticsDTO() {
    }

    public Long getTodayInbound() {
        return todayInbound;
    }

    public void setTodayInbound(Long todayInbound) {
        this.todayInbound = todayInbound;
    }

    public Long getTodayPickup() {
        return todayPickup;
    }

    public void setTodayPickup(Long todayPickup) {
        this.todayPickup = todayPickup;
    }

    public Long getMonthInbound() {
        return monthInbound;
    }

    public void setMonthInbound(Long monthInbound) {
        this.monthInbound = monthInbound;
    }

    public Long getMonthPickup() {
        return monthPickup;
    }

    public void setMonthPickup(Long monthPickup) {
        this.monthPickup = monthPickup;
    }

    public Long getTimeoutCount() {
        return timeoutCount;
    }

    public void setTimeoutCount(Long timeoutCount) {
        this.timeoutCount = timeoutCount;
    }

    public Double getTimeoutRate() {
        return timeoutRate;
    }

    public void setTimeoutRate(Double timeoutRate) {
        this.timeoutRate = timeoutRate;
    }

    public Long getTotalPending() {
        return totalPending;
    }

    public void setTotalPending(Long totalPending) {
        this.totalPending = totalPending;
    }

    @Override
    public String toString() {
        return "StatisticsDTO{" +
                "todayInbound=" + todayInbound +
                ", todayPickup=" + todayPickup +
                ", monthInbound=" + monthInbound +
                ", monthPickup=" + monthPickup +
                ", timeoutCount=" + timeoutCount +
                ", timeoutRate=" + timeoutRate +
                ", totalPending=" + totalPending +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StatisticsDTO that = (StatisticsDTO) o;
        return Objects.equals(todayInbound, that.todayInbound) &&
                Objects.equals(todayPickup, that.todayPickup) &&
                Objects.equals(monthInbound, that.monthInbound) &&
                Objects.equals(monthPickup, that.monthPickup) &&
                Objects.equals(timeoutCount, that.timeoutCount) &&
                Objects.equals(timeoutRate, that.timeoutRate) &&
                Objects.equals(totalPending, that.totalPending);
    }

    @Override
    public int hashCode() {
        return Objects.hash(todayInbound, todayPickup, monthInbound, monthPickup, timeoutCount, timeoutRate, totalPending);
    }
}