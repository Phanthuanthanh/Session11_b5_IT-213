package ra.demo.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class LlmCostCalculator {

    public static final String MODEL_GEMINI_2_5_FLASH = "gemini-2.5-flash";

    private static final BigDecimal MILLION = new BigDecimal("1000000");
    private static final BigDecimal GEMINI_INPUT_RATE = new BigDecimal("0.075");
    private static final BigDecimal GEMINI_OUTPUT_RATE = new BigDecimal("0.300");

    private LlmCostCalculator() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static BigDecimal calculateCost(long inputTokens, long outputTokens, String model) {
        if (inputTokens < 0 || outputTokens < 0) {
            throw new IllegalArgumentException("Token counts cannot be negative");
        }
        if (model == null) {
            throw new IllegalArgumentException("Model cannot be null");
        }
        if (!model.equalsIgnoreCase(MODEL_GEMINI_2_5_FLASH)) {
            return BigDecimal.ZERO;
        }

        BigDecimal inputCount = BigDecimal.valueOf(inputTokens);
        BigDecimal inputCost = inputCount.multiply(GEMINI_INPUT_RATE)
                .divide(MILLION, 12, RoundingMode.HALF_UP);

        BigDecimal outputCount = BigDecimal.valueOf(outputTokens);
        BigDecimal outputCost = outputCount.multiply(GEMINI_OUTPUT_RATE)
                .divide(MILLION, 12, RoundingMode.HALF_UP);

        return inputCost.add(outputCost);
    }

    public static String formatCost(BigDecimal cost) {
        if (cost == null) {
            return "$0.00000000";
        }
        BigDecimal scaledCost = cost.setScale(8, RoundingMode.HALF_UP);
        return "$" + scaledCost.toPlainString();
    }
}
