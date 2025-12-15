package com.taskmanager.utils;

import org.apache.kafka.common.header.Headers;

import java.nio.charset.StandardCharsets;

/** Safe header reading utility (avoid NPEs everywhere). */
public final class KafkaHeadersUtil {
    private KafkaHeadersUtil() {}

    public static String headerAsString(Headers headers, String key) {
        var h = headers.lastHeader(key);
        return h == null ? null : new String(h.value(), StandardCharsets.UTF_8);
    }
}
