package com.devansh.marketdata.market;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/market")
public class MarketController {

    private final OkxMarketDataService marketDataService;

    public MarketController(OkxMarketDataService marketDataService) {
        this.marketDataService = marketDataService;
    }

    @GetMapping("/top-pairs")
    public ResponseEntity<List<MarketPairResponse>> topPairs() {
        return ResponseEntity.ok(marketDataService.getTopSpotPairsByVolume());
    }
}
