package com.fitmix.analysis.application;

final class AnalysisStyleMismatchException extends RuntimeException {
    AnalysisStyleMismatchException() {
        this(null);
    }

    AnalysisStyleMismatchException(Throwable cause) {
        super("Generated image did not match the analysis output format", cause);
    }
}
