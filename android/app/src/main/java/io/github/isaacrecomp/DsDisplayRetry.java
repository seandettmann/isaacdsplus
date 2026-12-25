package io.github.isaacrecomp;

/** Main-thread retry budget. A successful show alone can immediately dismiss. */
final class DsDisplayRetry {
    private int failures;
    private boolean active;
    boolean active() { return active; }
    void start() { active=true; failures=0; }
    void stop() { active=false; }
    void drawn() { failures=0; }
    int nextDelayMs() {
        return active && failures<3 ? 250 << failures++ : 0;
    }
}
