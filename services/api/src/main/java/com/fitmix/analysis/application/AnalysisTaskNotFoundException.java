package com.fitmix.analysis.application;

public class AnalysisTaskNotFoundException extends RuntimeException {
    public AnalysisTaskNotFoundException() {
        super("Analysis task was not found");
    }
}
