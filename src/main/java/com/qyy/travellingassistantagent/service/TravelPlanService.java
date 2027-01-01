package com.qyy.travellingassistantagent.service;

import reactor.core.publisher.Flux;

public interface TravelPlanService {
    String plan(String question, String sessionId);

    Flux<String> planWithStream(String question, String sessionId);
}
