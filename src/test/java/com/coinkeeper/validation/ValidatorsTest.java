package com.coinkeeper.validation;

import com.coinkeeper.exception.AppException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ValidatorsTest {
    @Test void emailIsNormalized() {
        assertEquals("a@b.com", Validators.email("  A@B.com "));
        assertThrows(AppException.class, () -> Validators.email("not-an-email"));
    }

    @Test void passwordRules() {
        assertThrows(AppException.class, () -> Validators.password("short1"));
        assertThrows(AppException.class, () -> Validators.password("onlyletters"));
        assertThrows(AppException.class, () -> Validators.password("12345678"));
        assertEquals("Passw0rdOk", Validators.password("Passw0rdOk"));
    }

    @Test void amountsMustBePositiveWithAtMostFourDecimals() {
        assertThrows(AppException.class, () -> Validators.positive(BigDecimal.ZERO, "Сумма"));
        assertThrows(AppException.class, () -> Validators.positive(new BigDecimal("-1"), "Сумма"));
        assertThrows(AppException.class, () -> Validators.positive(new BigDecimal("1.12345"), "Сумма"));
        assertEquals(new BigDecimal("10.5"), Validators.positive(new BigDecimal("10.5"), "Сумма"));
    }

    @Test void colorFormat() {
        assertNull(Validators.color(""));
        assertEquals("#36B9E9", Validators.color("#36B9E9"));
        assertThrows(AppException.class, () -> Validators.color("blue"));
    }
}
