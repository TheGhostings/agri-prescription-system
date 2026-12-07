package com.example.agri.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class IndicatorParser {
    public record Indicators(BigDecimal leafRate, BigDecimal diseaseIndex) {
    }

    private static final Pattern LEAF_PATTERN =
            Pattern.compile("病叶率\\s*[:：]?\\s*(\\d+(?:\\.\\d+)?)\\s*%?");
    private static final Pattern INDEX_PATTERN =
            Pattern.compile("病情指数\\s*[:：]?\\s*(\\d+(?:\\.\\d+)?)");
    private static final Pattern TEN_LEAF_PATTERN =
            Pattern.compile("(十|10)\\s*片(?:叶子|叶)?[^。；;，,]{0,10}?(一|二|三|四|五|六|七|八|九|\\d+)\\s*片");

    public Indicators parse(String leafLevel, String severityLevel, String symptomText) {
        BigDecimal leafRate = fromLeafLevel(leafLevel);
        BigDecimal diseaseIndex = fromSeverityLevel(severityLevel);
        String text = symptomText == null ? "" : symptomText;

        if (leafRate == null) {
            leafRate = firstNumber(LEAF_PATTERN, text);
        }
        if (diseaseIndex == null) {
            diseaseIndex = firstNumber(INDEX_PATTERN, text);
        }
        if (leafRate == null) {
            leafRate = leafFromWords(text);
        }
        if (diseaseIndex == null) {
            diseaseIndex = indexFromWords(text);
        }
        return new Indicators(leafRate, diseaseIndex);
    }

    private BigDecimal fromLeafLevel(String level) {
        if (level == null || level.isBlank()) {
            return null;
        }
        return switch (level.toUpperCase(Locale.ROOT)) {
            case "FEW" -> value(1);
            case "LOW" -> value(10);
            case "MEDIUM" -> value(30);
            case "HIGH" -> value(60);
            default -> null;
        };
    }

    private BigDecimal fromSeverityLevel(String level) {
        if (level == null || level.isBlank()) {
            return null;
        }
        return switch (level.toUpperCase(Locale.ROOT)) {
            case "LIGHT" -> value(5);
            case "MEDIUM" -> value(15);
            case "HEAVY" -> value(40);
            default -> null;
        };
    }

    private BigDecimal leafFromWords(String text) {
        Matcher tenLeaves = TEN_LEAF_PATTERN.matcher(text);
        if (tenLeaves.find()) {
            String count = tenLeaves.group(2);
            int n = switch (count) {
                case "一" -> 1;
                case "二" -> 2;
                case "三" -> 3;
                case "四" -> 4;
                case "五" -> 5;
                case "六" -> 6;
                case "七" -> 7;
                case "八" -> 8;
                case "九" -> 9;
                default -> parseCount(count);
            };
            return value(n * 10);
        }
        if (text.contains("三成")) return value(30);
        if (text.contains("一半") || text.contains("半田")) return value(50);
        if (text.contains("大部分") || text.contains("很多")) return value(60);
        if (text.contains("一成")) return value(10);
        if (text.contains("零星") || text.contains("很少") || text.contains("几片")) return value(1);
        return null;
    }

    private BigDecimal indexFromWords(String text) {
        if (text.contains("严重") || text.contains("很重")) return value(40);
        if (text.contains("较重")) return value(25);
        if (text.contains("中等")) return value(15);
        if (text.contains("较轻") || text.contains("轻微")) return value(5);
        return null;
    }

    private BigDecimal firstNumber(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? value(matcher.group(1)) : null;
    }

    private int parseCount(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private BigDecimal value(String number) {
        try {
            return new BigDecimal(number);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private BigDecimal value(int number) {
        return BigDecimal.valueOf(number);
    }
}
