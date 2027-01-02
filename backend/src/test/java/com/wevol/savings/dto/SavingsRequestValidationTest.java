package com.wevol.savings.dto;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Reads real JSON, because several rules depend on how Jackson reads the number or date. */
class SavingsRequestValidationTest {

    private static final ObjectMapper JSON = Jackson2ObjectMapperBuilder.json().build();
    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private static final String GOLD = """
            {"goldType":"SJC_BAR","quantityChi":20,"buyPricePerChi":8000000,"buyDate":"2026-05-01"}""";
    private static final String GOLD_UPDATE = """
            {"goldType":"SJC_BAR","quantityChi":20,"buyPricePerChi":8000000,"buyDate":"2026-05-01","version":0}""";
    private static final String SELL = """
            {"quantityChi":2,"sellDate":"2026-06-01","sellPricePerChi":9000000,"version":0}""";
    private static final String DEPOSIT = """
            {"bankName":"ABC Bank","accountLast4":"1234","principal":100000000,"annualRate":6.00,
             "termMonths":6,"startDate":"2026-08-31","interestPayout":"AT_MATURITY"}""";
    private static final String WITHDRAW = """
            {"withdrawnDate":"2026-09-01","withdrawnAmount":100}""";

    @Test
    void validRequestsPass() throws Exception {
        assertThat(invalidFields(GOLD, CreateGoldHoldingRequest.class)).isEmpty();
        assertThat(invalidFields(GOLD_UPDATE, UpdateGoldHoldingRequest.class)).isEmpty();
        assertThat(invalidFields(SELL, SellGoldRequest.class)).isEmpty();
        assertThat(invalidFields(DEPOSIT, BankDepositRequest.class)).isEmpty();
        assertThat(invalidFields(WITHDRAW, WithdrawDepositRequest.class)).isEmpty();
    }

    @Test
    void missingRequiredFieldsAreAllReported() throws Exception {
        assertThat(invalidFields("{}", CreateGoldHoldingRequest.class))
                .containsExactlyInAnyOrder("goldType", "quantityChi", "buyPricePerChi", "buyDate");
        assertThat(invalidFields("{}", UpdateGoldHoldingRequest.class))
                .containsExactlyInAnyOrder("goldType", "quantityChi", "buyPricePerChi", "buyDate", "version");
        assertThat(invalidFields("{}", SellGoldRequest.class))
                .containsExactlyInAnyOrder("quantityChi", "sellDate", "sellPricePerChi", "version");
        assertThat(invalidFields("{}", UpdateGoldPriceRequest.class)).containsExactly("pricePerChi");
        assertThat(invalidFields("{}", BankDepositRequest.class)).containsExactlyInAnyOrder("bankName",
                "principal", "annualRate", "termMonths", "startDate", "interestPayout");
        assertThat(invalidFields("{}", WithdrawDepositRequest.class))
                .containsExactlyInAnyOrder("withdrawnDate", "withdrawnAmount");
    }

    @ParameterizedTest
    @CsvSource({"quantityChi,0.01", "quantityChi,0.5", "quantityChi,99999.99", "buyPricePerChi,1",
            "buyPricePerChi,9999999999", "buyPricePerChi,8E6", "buyDate,'\"1900-01-01\"'",
            "goldType,'\"RING_9999\"'", "goldType,'\"GOLD_23K\"'", "goldType,'\"OTHER\"'", "shop,null"})
    void goldAccepts(String field, String value) throws Exception {
        assertThat(invalidFields(with(GOLD, field, value), CreateGoldHoldingRequest.class)).isEmpty();
        assertThat(invalidFields(with(GOLD_UPDATE, field, value), UpdateGoldHoldingRequest.class)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"quantityChi,0", "quantityChi,-1", "quantityChi,0.005", "quantityChi,1.234",
            "quantityChi,100000", "quantityChi,1E2147483647", "buyPricePerChi,0", "buyPricePerChi,-1",
            "buyPricePerChi,1.5", "buyPricePerChi,6.0", "buyPricePerChi,10000000000",
            "buyPricePerChi,1E2147483647", "buyDate,'\"1899-12-31\"'", "buyDate,'\"0026-05-01\"'",
            "goldType,'\"GOLD_22K\"'", "goldType,'\"SILVER\"'", "goldType,'\"1\"'", "goldType,1", "goldType,'\"sjc_bar\"'",
            "goldType,'\"\"'", "note,'\"a\\u0000b\"'"})
    void goldRejects(String field, String value) throws Exception {
        assertThat(invalidFields(with(GOLD, field, value), CreateGoldHoldingRequest.class)).containsExactly(field);
        assertThat(invalidFields(with(GOLD_UPDATE, field, value), UpdateGoldHoldingRequest.class))
                .containsExactly(field);
    }

    @ParameterizedTest
    @CsvSource({"quantityChi,0", "quantityChi,1.001", "sellPricePerChi,0", "sellPricePerChi,-5",
            "sellDate,'\"1899-01-01\"'", "version,null", "version,0.5"})
    void sellRejects(String field, String value) throws Exception {
        assertThat(invalidFields(with(SELL, field, value), SellGoldRequest.class)).containsExactly(field);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "0.5", "10000000000"})
    void priceRejects(String value) throws Exception {
        assertThat(invalidFields("{\"pricePerChi\":" + value + "}", UpdateGoldPriceRequest.class))
                .containsExactly("pricePerChi");
    }

    @ParameterizedTest
    @CsvSource({"principal,1", "principal,999999999999", "annualRate,0.01", "annualRate,100", "annualRate,6.12",
            "termMonths,1", "termMonths,120", "startDate,'\"1900-01-01\"'", "startDate,'\"2100-12-31\"'",
            "interestPayout,'\"MONTHLY\"'", "accountLast4,null", "accountLast4,'\"AB-1\"'"})
    void depositAccepts(String field, String value) throws Exception {
        assertThat(invalidFields(with(DEPOSIT, field, value), BankDepositRequest.class)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"principal,0", "principal,-1", "principal,1.5", "principal,1000000000000",
            "annualRate,0", "annualRate,-1", "annualRate,100.01", "annualRate,6.123", "annualRate,0.001",
            "termMonths,0", "termMonths,-1", "termMonths,121", "termMonths,6.5", "termMonths,1E2147483647",
            "startDate,'\"1899-12-31\"'", "startDate,'\"2101-01-01\"'",
            "interestPayout,'\"YEARLY\"'", "interestPayout,0", "accountLast4,'\"12345\"'", "accountLast4,12345",
            "bankName,'\"   \"'", "bankName,'\"a\\u0000\"'"})
    void depositRejects(String field, String value) throws Exception {
        assertThat(invalidFields(with(DEPOSIT, field, value), BankDepositRequest.class)).containsExactly(field);
    }

    @ParameterizedTest
    @CsvSource({"0,true", "99999999999999,true", "-1,false", "0.5,false", "100000000000000,false"})
    void withdrawnAmountLimits(String value, boolean valid) throws Exception {
        assertThat(invalidFields(with(WITHDRAW, "withdrawnAmount", value), WithdrawDepositRequest.class).isEmpty())
                .isEqualTo(valid);
    }

    @Test
    void textLengthLimitsAreInclusive() throws Exception {
        assertThat(invalidFields(withText(GOLD, "shop", 255), CreateGoldHoldingRequest.class)).isEmpty();
        assertThat(invalidFields(withText(GOLD, "shop", 256), CreateGoldHoldingRequest.class)).containsExactly("shop");
        assertThat(invalidFields(withText(GOLD, "note", 1000), CreateGoldHoldingRequest.class)).isEmpty();
        assertThat(invalidFields(withText(GOLD, "note", 1001), CreateGoldHoldingRequest.class)).containsExactly("note");
        assertThat(invalidFields(withText(DEPOSIT, "bankName", 255), BankDepositRequest.class)).isEmpty();
        assertThat(invalidFields(withText(DEPOSIT, "bankName", 256), BankDepositRequest.class))
                .containsExactly("bankName");
        assertThat(invalidFields(withText(DEPOSIT, "note", 1001), BankDepositRequest.class)).containsExactly("note");
    }

    @Test
    void textIsTrimmedAndBlankOptionalTextBecomesNull() throws Exception {
        BankDepositRequest deposit = JSON.readValue("""
                {"bankName":"  ABC  ","accountLast4":" 1234 ","note":"   "}""", BankDepositRequest.class);
        assertThat(deposit.bankName()).isEqualTo("ABC");
        assertThat(deposit.accountLast4()).isEqualTo("1234");
        assertThat(deposit.note()).isNull();
        CreateGoldHoldingRequest gold = JSON.readValue("""
                {"shop":" S ","note":""}""", CreateGoldHoldingRequest.class);
        assertThat(gold.shop()).isEqualTo("S");
        assertThat(gold.note()).isNull();
    }

    @Test
    void accountErrorDoesNotRepeatTheValue() throws Exception {
        BankDepositRequest request = JSON.readValue(
                with(DEPOSIT, "accountLast4", "\"9876543210\""), BankDepositRequest.class);
        assertThat(VALIDATOR.validate(request)).singleElement()
                .satisfies(v -> assertThat(v.getMessage()).doesNotContain("9876"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"2026-02-30\"", "\"01/05/2026\"", "\"2026-05-01T00:00:00Z\"", "\"\"", "20260501", "true"})
    void datesMustBeIsoDates(String value) {
        assertThatThrownBy(() -> JSON.readValue(with(GOLD, "buyDate", value), CreateGoldHoldingRequest.class))
                .isInstanceOf(JsonMappingException.class);
    }

    private static <T> Set<String> invalidFields(String json, Class<T> type) throws Exception {
        return VALIDATOR.validate(JSON.readValue(json, type)).stream()
                .map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    // Edits text rather than a tree, so that numbers keep the exact form they are written in.
    private static String with(String json, String field, String value) {
        String others = json.replaceAll("\"" + field + "\":(\"[^\"]*\"|[^,}]*),?", "");
        return others.replaceFirst("\\{", java.util.regex.Matcher.quoteReplacement("{\"" + field + "\":" + value + ","))
                .replaceAll(",\\s*}", "}");
    }

    private static String withText(String json, String field, int length) throws Exception {
        ObjectNode node = (ObjectNode) JSON.readTree(json);
        return node.put(field, "x".repeat(length)).toString();
    }
}
