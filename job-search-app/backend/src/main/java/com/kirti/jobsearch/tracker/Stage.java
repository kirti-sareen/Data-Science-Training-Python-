package com.kirti.jobsearch.tracker;

/**
 * Pipeline stages. {@code rank} orders the funnel; anything at or beyond
 * CALLBACK counts as a callback for metrics. Terminal negative outcomes have
 * rank -1 and never count as progress on their own (the history of how far an
 * application got is preserved in stage events / firstCallbackAt).
 */
public enum Stage {
    SAVED(0),
    APPLIED(1),
    CALLBACK(2),
    PHONE_SCREEN(3),
    TECHNICAL(4),
    ONSITE(5),
    OFFER(6),
    ACCEPTED(7),
    REJECTED(-1),
    GHOSTED(-1),
    WITHDRAWN(-1);

    private final int rank;

    Stage(int rank) {
        this.rank = rank;
    }

    public int rank() {
        return rank;
    }

    public boolean isCallbackOrBeyond() {
        return rank >= CALLBACK.rank;
    }

    public boolean isTerminal() {
        return this == REJECTED || this == GHOSTED || this == WITHDRAWN || this == ACCEPTED;
    }
}
