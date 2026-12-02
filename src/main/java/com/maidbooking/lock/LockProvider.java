package com.maidbooking.lock;

public interface LockProvider {

    LockType getLockType();

    void lock(String key);

    void unlock(String key);
}
