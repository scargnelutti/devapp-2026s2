package com.dappunq.service;

import com.dappunq.model.valuation.StrategyRequest;
import com.dappunq.model.valuation.StrategyState;

public interface StrategyConfigurationService {

    StrategyState configure(Long id, StrategyRequest r);
    StrategyState get(Long id);
}
