package com.devansh.marketdata.market;

import java.util.List;

public class OkxTickerResponse {

    private String code;
    private String msg;
    private List<OkxTicker> data;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public List<OkxTicker> getData() {
        return data;
    }

    public void setData(List<OkxTicker> data) {
        this.data = data;
    }
}
