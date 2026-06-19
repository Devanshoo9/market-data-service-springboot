package com.devansh.marketdata.market;

import java.math.BigDecimal;

public class OkxTicker {

    private String instId;
    private String last;
    private String open24h;
    private String volCcy24h;
    private String vol24h;

    public String getInstId() {
        return instId;
    }

    public void setInstId(String instId) {
        this.instId = instId;
    }

    public String getLast() {
        return last;
    }

    public void setLast(String last) {
        this.last = last;
    }

    public String getOpen24h() {
        return open24h;
    }

    public void setOpen24h(String open24h) {
        this.open24h = open24h;
    }

    public String getVolCcy24h() {
        return volCcy24h;
    }

    public void setVolCcy24h(String volCcy24h) {
        this.volCcy24h = volCcy24h;
    }

    public String getVol24h() {
        return vol24h;
    }

    public void setVol24h(String vol24h) {
        this.vol24h = vol24h;
    }

    public BigDecimal sortableVolume() {
        return decimalOrZero(volCcy24h);
    }

    public BigDecimal lastPrice() {
        return decimalOrZero(last);
    }

    public BigDecimal open24hPrice() {
        return decimalOrZero(open24h);
    }

    public BigDecimal volume24h() {
        return decimalOrZero(volCcy24h != null ? volCcy24h : vol24h);
    }

    private BigDecimal decimalOrZero(String value) {
        if (value == null || value.isBlank()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value);
    }
}
