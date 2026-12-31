package io.github.isaacrecomp;

import java.util.ArrayList;
import java.util.List;

/** All times use Android elapsedRealtime. This class never receives protocol data. */
final class DsSetupTimer {
    enum Startup { PROVIDER, HTTP, STORAGE, CLIENT, INSTALL }

    // Only code identifiers and line numbers. Never include messages, files or suppressed errors.
    static String describe(Startup step, Throwable error) {
        StringBuilder out = new StringBuilder("\n").append(step.name());
        for (int depth = 0; error != null && depth < 4; depth++, error = error.getCause()) {
            out.append("\n").append(error.getClass().getSimpleName());
            StackTraceElement[] frames = error.getStackTrace();
            for (int i = 0; i < frames.length; i++) {
                StackTraceElement frame = frames[i];
                boolean local = frame.getClassName().startsWith("io.github.isaacrecomp.");
                if (i == 0 || local) {
                    String name = frame.getClassName();
                    out.append(" ").append(name.substring(name.lastIndexOf('.') + 1))
                            .append(".").append(frame.getMethodName());
                    if (frame.getLineNumber() > 0) out.append(":").append(frame.getLineNumber());
                }
                if (local) break;
            }
        }
        return out.toString();
    }

    String startupDetails(String details) { return stage == Stage.START ? details : ""; }

    enum Stage {
        LOCAL("checking game files", 20),
        START("starting Steam", 35),
        DIRECTORY("finding Steam servers", 35),
        SOCKET("connecting to Steam", 35),
        BACKUP("connecting to the backup server", 35),
        REQUEST("requesting a QR code", 35),
        SCAN("waiting for Steam Guard", 180),
        LOGIN("signing in to Steam", 45),
        LICENSE("checking game ownership", 45),
        CLOUD("reading Steam Cloud", 120),
        CATALOG("finding the Windows edition", 60),
        DOWNLOAD("downloading the game", 60),
        VERIFY("checking the game file", 60);

        final String description;
        final int seconds;
        Stage(String description, int seconds) {
            this.description = description;
            this.seconds = seconds;
        }
        boolean beforeCode() {
            return this == START || this == DIRECTORY || this == SOCKET || this == BACKUP || this == REQUEST;
        }
    }
    enum Result { TIMEOUT, STEAM, STORAGE, UNAVAILABLE, ERROR }
    private long deadline, entered;
    private Stage stage;
    private final List<String> completed = new ArrayList<>();

    void enter(Stage next, long now) {
        // One budget from tap to QR. Rotating a code cannot prolong approval forever.
        if (stage == null || !(stage.beforeCode() && next.beforeCode() || stage == Stage.SCAN && next == Stage.SCAN))
            deadline = now + next.seconds * 1000L;
        if (stage != next) {
            if (stage != null && completed.size() < 12) completed.add(duration(now));
            stage = next;
            entered = now;
        }
    }
    boolean running() { return stage != null; }
    long remainingMillis(long now) { return Math.max(0, deadline - now); }
    long remaining(long now) { return (remainingMillis(now) + 999) / 1000; }
    String countdown(long now) {
        if (!running()) return "";
        if (stage.beforeCode()) return "Connection timeout in " + remaining(now) + "s";
        if (stage == Stage.SCAN) return "Approval expires in " + remaining(now) + "s";
        return "";
    }
    static final String START_ERROR = "Steam couldn’t start. View setup details for diagnostics.";
    String failure() {
        if (stage == Stage.START) return START_ERROR;
        return "Setup stopped while " + stage.description + ". Check your connection and retry.";
    }
    String error() {
        if (stage == Stage.SCAN) return "This QR code expired. Try again for a new code.";
        if (stage == Stage.LOCAL) return "Checking game files took too long. Check storage access and try again.";
        return "Timed out while " + stage.description + ". Check your connection or try another network, then retry.";
    }
    private String duration(long now) {
        return stage.name() + " " + Math.max(0, now - entered) + "ms";
    }
    String report(Result result, long now, int api) {
        StringBuilder out = new StringBuilder("Android API ").append(api).append(" · ").append(result.name());
        for (String row : completed) out.append("\n").append(row);
        if (running()) out.append("\n").append(duration(now));
        return out.toString();
    }
    void clear() { stage = null; deadline = 0; completed.clear(); }
}
