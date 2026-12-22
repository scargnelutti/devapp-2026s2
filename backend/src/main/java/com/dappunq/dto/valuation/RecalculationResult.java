package com.dappunq.dto.valuation;

import java.time.Instant;

public record RecalculationResult(
    String status,
    int playersScraped,
    int recalculatedHoldings,
    Instant executedAt) {

}
