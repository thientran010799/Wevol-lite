package com.wevol.savings.service;

import com.wevol.config.ClockConfig;
import com.wevol.savings.repository.BankDepositRepository;
import com.wevol.savings.repository.GoldHoldingRepository;
import com.wevol.savings.repository.GoldPriceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SavingsServiceTest {

    @ParameterizedTest
    @CsvSource({"2026-12-30T16:59:59Z,2026-12-30", "2026-12-30T17:00:00Z,2026-12-31",
            "2026-12-30T17:30:00Z,2026-12-31"})
    void todayIsTheDateInVietnam(Instant now, LocalDate expected) {
        SavingsService service = new SavingsService(mock(GoldHoldingRepository.class),
                mock(GoldPriceRepository.class), mock(BankDepositRepository.class),
                Clock.fixed(now, ClockConfig.ZONE));
        assertThat(service.getOverview().today()).isEqualTo(expected);
    }

    @Test
    void clockBeanUsesTheVietnamZone() {
        assertThat(new ClockConfig().clock().getZone().getId()).isEqualTo("Asia/Ho_Chi_Minh");
    }
}
