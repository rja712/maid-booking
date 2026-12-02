package com.maidbooking.lock;

public interface LockProvider {

    LockType type();

    void lock(String key);

    void unlock(String key);
}
