package com.coinkeeper.service;

import com.coinkeeper.exception.AppException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ThresholdsTest {
    @Test void normalizesAndSorts() {
        assertEquals("70,90,100", AuthService.normalizeThresholds("100, 70;90"));
    }

    @Test void rejectsGarbage() {
        assertThrows(AppException.class, () -> AuthService.normalizeThresholds("abc"));
        assertThrows(AppException.class, () -> AuthService.normalizeThresholds(""));
        assertThrows(AppException.class, () -> AuthService.normalizeThresholds("0"));
    }
}
