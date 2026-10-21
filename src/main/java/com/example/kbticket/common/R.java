package com.example.kbticket.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class R<T> {
    private Integer code;
    private String message;
    private T data;

    public static <T> R<T> ok(T data){
        R<T> r = new R<>();
        r.setCode(200);
        r.setMessage("success");
        r.setData(data);

        return r;
    };

    public static <T> R<T> error(String message){
        R<T> r = new R<>();
        r.setCode(500);
        r.setMessage(message);

        return r;
    };

    public static <T> R<T> error(Integer code, String message){
        R<T> r = new R<>();
        r.setCode(code);
        r.setMessage(message);

        return r;
    };

}
