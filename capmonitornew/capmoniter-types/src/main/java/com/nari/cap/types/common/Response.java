package com.nari.cap.types.common;

public class Response<T> {

    public static final int SUCCESS = 200;
    public static final int FAIL = -1;
    public static final String SUCCESS_MSG = "操作成功";
    public static final String FAIL_MSG = "操作失败";

    private T data;
    private int code;
    private String msg;
    private boolean success;

    public Response() {
        this.code = SUCCESS;
        this.msg = SUCCESS_MSG;
        this.success = true;
    }

    public static <T> Response<T> success() {
        return new Response<T>();
    }

    public static <T> Response<T> success(T data) {
        Response<T> response = new Response<T>();
        response.setData(data);
        return response;
    }

    public static <T> Response<T> fail(String msg) {
        Response<T> response = new Response<T>();
        response.setCode(FAIL);
        response.setMsg(msg == null ? FAIL_MSG : msg);
        response.setSuccess(false);
        return response;
    }

    public T getData() {
        return data;
    }

    public int getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setData(T data) {
        this.data = data;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }
}
