package com.qyy.travellingassistantagent.service;

import com.qyy.travellingassistantagent.constant.IntentType;

public interface IntentService {
    IntentType getIntent(String question);
}
