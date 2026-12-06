package com.maidbooking.lock.factory;

public interface LockProvider {

    LockType getLockType();

    void lock(String key);

    void unlock(String key);
}
