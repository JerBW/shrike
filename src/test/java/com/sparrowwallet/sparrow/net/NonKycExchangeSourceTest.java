package com.sparrowwallet.sparrow.net;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Currency;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * NonKYC quotes this chain's coin against USDT only, so USD is the one currency it offers.
 */
public class NonKycExchangeSourceTest {
    private static final Currency USD = Currency.getInstance("USD");
    private static final Currency EUR = Currency.getInstance("EUR");

    //Trimmed from https://api.nonkyc.io/api/v2/ticker/XBT_USDT
    private static final String TICKER = "{\"ticker_id\":\"XBT_USDT\",\"type\":\"market\",\"base_currency\":\"XBT\",\"target_currency\":\"USDT\",\"last_price\":\"173.7\",\"bid\":\"173.70\",\"ask\":\"173.75\"}";
    //Trimmed from https://api.nonkyc.io/api/v2/market/candles?symbol=XBT/USDT&resolution=1440&countBack=5&firstDataRequest=1
    private static final String CANDLES = "{\"bars\":[" +
            "{\"time\":1795737600000,\"close\":226.73,\"open\":224.74,\"high\":234.49,\"low\":213.01,\"volume\":2817.847}," +
            "{\"time\":1795824000000,\"close\":228.88,\"open\":226.94,\"high\":236,\"low\":220,\"volume\":2921.955}]," +
            "\"meta\":{\"noData\":false}}";

    @Test
    public void testOnlyUsdIsOffered() {
        Assertions.assertEquals(List.of(USD), ExchangeSource.NONKYC.getSupportedCurrencies());
        Assertions.assertNull(ExchangeSource.NONKYC.getExchangeRate(EUR));
        Assertions.assertTrue(ExchangeSource.NONKYC.getHistoricalExchangeRates(EUR, new Date(0), new Date()).isEmpty());
    }

    @Test
    public void testTickerParsesStringPrice() throws Exception {
        ExchangeSource.NonKycTicker ticker = new ObjectMapper().readValue(TICKER, ExchangeSource.NonKycTicker.class);
        Assertions.assertEquals(173.7, ticker.getLastPrice());
    }

    @Test
    public void testBarsParseToDailyClosesFromMilliseconds() throws Exception {
        ExchangeSource.NonKycCandles candles = new ObjectMapper().readValue(CANDLES, ExchangeSource.NonKycCandles.class);
        //1795737600000 ms is 27 Nov 2026 00:00 UTC
        LocalDate first = LocalDate.of(2026, 11, 27);
        Map<Date, Double> rates = ExchangeSource.toNonKycDailyRates(candles, localMidnight(first), localMidnight(first.plusDays(1)));

        Assertions.assertEquals(2, rates.size());
        Assertions.assertEquals(226.73, rates.get(localMidnight(first)));
        Assertions.assertEquals(228.88, rates.get(localMidnight(first.plusDays(1))));
    }

    @Test
    public void testCountBackDependsOnlyOnToday() {
        Assertions.assertEquals(48, ExchangeSource.getNonKycCountBack(Instant.parse("2026-10-17T12:00:00Z")));
    }

    private static Date localMidnight(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
