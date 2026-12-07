package com.apimonitor.monitor;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UrlGuardTest {

    private final UrlGuard guard = new UrlGuard();

    @ParameterizedTest
    @ValueSource(strings = {
            "http://localhost:8080", "http://127.0.0.1", "http://10.0.0.5",
            "http://169.254.169.254/latest", "http://[::1]/", "ftp://8.8.8.8", "not-a-url"})
    void rejectsUnsafeUrls(String url) {
        assertThatThrownBy(() -> guard.validate(url)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://8.8.8.8/health", "http://[2606:4700:4700::1111]/"})
    void allowsPublicUrls(String url) {
        assertThatCode(() -> guard.validate(url)).doesNotThrowAnyException();
    }
}