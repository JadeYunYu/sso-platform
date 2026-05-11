package com.galaxy.common.oss.core;

import java.io.IOException;

/**
 * 写出订阅器
 *
 * @author galaxy
 */
@FunctionalInterface
public interface WriteOutSubscriber<T> {

    void writeTo(T out) throws IOException;

}
