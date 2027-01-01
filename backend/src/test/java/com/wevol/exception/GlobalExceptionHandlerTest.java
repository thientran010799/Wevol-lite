package com.wevol.exception;

import com.wevol.savings.controller.SavingsController;
import com.wevol.savings.service.SavingsService;
import com.wevol.trip.controller.TripController;
import com.wevol.trip.service.TripService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {

    private static final String ID = UUID.randomUUID().toString();

    private SavingsService savings;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        savings = mock(SavingsService.class);
        mvc = MockMvcBuilders
                .standaloneSetup(new SavingsController(savings), new TripController(mock(TripService.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // The third one breaks inside a field, where Jackson adds that field's path to the syntax error.
    @ParameterizedTest
    @ValueSource(strings = {"", "{", "{\"pricePerChi\": 01}", "{\"pricePerChi\": }", "null", "[]", "\"text\"", "not json"})
    void unusableBodyIsAMalformedRequest(String body) throws Exception {
        mvc.perform(put("/api/savings/gold-prices/SJC_BAR").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed request"))
                .andExpect(jsonPath("$.errors").doesNotExist());
        verifyNoInteractions(savings);
    }

    @Test
    void unreadableValueNamesTheFieldWithoutRepeatingTheValue() throws Exception {
        mvc.perform(post("/api/savings/deposits").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountLast4\":{\"full\":\"9876543210\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.accountLast4").value("Invalid value"))
                .andExpect(content().string(not(containsString("9876"))));
    }

    @Test
    void unreadableNestedValueKeepsItsIndex() throws Exception {
        mvc.perform(post("/api/trips/" + ID + "/checklist/bulk").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"title\":\"a\"},{\"title\":[]}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['items[1].title']").value("Invalid value"));
    }

    @Test
    void beanValidationReportsEachField() throws Exception {
        mvc.perform(post("/api/savings/gold").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.length()").value(4))
                .andExpect(jsonPath("$.errors.goldType").value("Gold type is required"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SILVER", "1", "sjc_bar", " "})
    void badGoldTypeInThePath(String type) throws Exception {
        mvc.perform(put("/api/savings/gold-prices/{type}", type).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pricePerChi\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.goldType").value("Invalid value"));
        verifyNoInteractions(savings);
    }

    @Test
    void badIdInThePath() throws Exception {
        mvc.perform(delete("/api/savings/gold/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("Invalid value"));
    }

    @Test
    void fieldValidationException() throws Exception {
        when(savings.sellGold(any(), any()))
                .thenThrow(new FieldValidationException(Map.of("sellDate", "Sell date cannot be in the future")));
        sell().andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.sellDate").value("Sell date cannot be in the future"));
    }

    @Test
    void lostConcurrentUpdateIsAConflict() throws Exception {
        when(savings.sellGold(any(), any()))
                .thenThrow(new ObjectOptimisticLockingFailureException("GoldHolding", ID));
        sell().andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(content().string(not(containsString(ID))));
    }

    @Test
    void appExceptionKeepsItsStatus() throws Exception {
        when(savings.deleteDeposit(any())).thenThrow(new AppException(HttpStatus.NOT_FOUND, "Deposit not found"));
        mvc.perform(delete("/api/savings/deposits/" + ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Deposit not found"));
    }

    private org.springframework.test.web.servlet.ResultActions sell() throws Exception {
        return mvc.perform(post("/api/savings/gold/" + ID + "/sell").contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantityChi\":1,\"sellDate\":\"2026-06-01\",\"sellPricePerChi\":1,\"version\":0}"));
    }
}
