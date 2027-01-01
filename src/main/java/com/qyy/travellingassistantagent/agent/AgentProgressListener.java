package com.qyy.travellingassistantagent.agent;
@FunctionalInterface
public interface AgentProgressListener {
    void onProgress(String message);
}