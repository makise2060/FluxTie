package com.dawn.aurora.api.caster;

public abstract class ICaster<A, B> {
    public abstract B cast(A a);
}