package com.example.agri.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IndicatorParserTest {

    private final IndicatorParser parser = new IndicatorParser();

    @Test
    void parseExplicitRateAndIndex() {
        IndicatorParser.Indicators result = parser.parse(null, null, "病叶率：8%，病情指数 15");
        assertEquals(BigDecimal.valueOf(8), result.leafRate());
        assertEquals(BigDecimal.valueOf(15), result.diseaseIndex());
    }

    @Test
    void parseFarmerFriendlyWords() {
        IndicatorParser.Indicators result = parser.parse(null, null, "十片叶中三片有斑，病情较重");
        assertEquals(BigDecimal.valueOf(30), result.leafRate());
        assertEquals(BigDecimal.valueOf(25), result.diseaseIndex());
    }

    @Test
    void parseLevelOptions() {
        IndicatorParser.Indicators result = parser.parse("FEW", "LIGHT", "");
        assertEquals(BigDecimal.valueOf(1), result.leafRate());
        assertEquals(BigDecimal.valueOf(5), result.diseaseIndex());
    }
}
