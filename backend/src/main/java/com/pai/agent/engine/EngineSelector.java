package com.pai.agent.engine;

/**
 * Placeholder for engine selection logic.
 * Currently only supports the built-in LangGraph4j engine.
 * Future: can add LangChain4j or custom engine support.
 */
public class EngineSelector {

    public enum EngineType {
        LANGGRAPH4J,
        CUSTOM
    }

    private static final EngineType DEFAULT_ENGINE = EngineType.LANGGRAPH4J;

    public EngineType selectEngine() {
        return DEFAULT_ENGINE;
    }

    public EngineType selectEngine(String engineName) {
        if (engineName == null || engineName.isEmpty()) {
            return DEFAULT_ENGINE;
        }
        try {
            return EngineType.valueOf(engineName.toUpperCase());
        } catch (IllegalArgumentException e) {
            return DEFAULT_ENGINE;
        }
    }
}
