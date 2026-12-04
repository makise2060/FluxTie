package com.dawn.aurora.interfaces;

public interface CommonCallback<T> {
    void onSuccess(T data);

    void onFailure(int code, String error);
}