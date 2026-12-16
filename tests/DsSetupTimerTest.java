package io.github.isaacrecomp;
import static io.github.isaacrecomp.DsSetupTimer.Stage.*;

public class DsSetupTimerTest {
    static void check(boolean valid) { if (!valid) throw new AssertionError(); }
    public static void main(String[] args) {
        DsSetupTimer timer = new DsSetupTimer();
        timer.enter(START, 1000);
        check(timer.remaining(1000) == 35);
        Throwable cause = new NoClassDefFoundError("private account");
        cause.setStackTrace(new StackTraceElement[] {
                new StackTraceElement("lib.Client", "init", "secret", 10),
                new StackTraceElement("io.github.isaacrecomp.DsSteamSession", "newClient", null, 80)
        });
        Throwable error = new IllegalStateException("private token", cause);
        error.setStackTrace(new StackTraceElement[0]);
        String details = DsSetupTimer.describe(DsSetupTimer.Startup.CLIENT, error);
        check(timer.startupDetails(details).equals(
                "\nCLIENT\nIllegalStateException\nNoClassDefFoundError Client.init:10 DsSteamSession.newClient:80"));
        check(!timer.failure().contains("connection"));
        timer.enter(DIRECTORY, 3000);
        check(timer.startupDetails(details).isEmpty());
        timer.enter(SOCKET, 11000);
        check(timer.remaining(11000) == 25);
        timer.enter(BACKUP, 18000);
        timer.enter(REQUEST, 23000);
        check(timer.remainingMillis(35999) == 1 && timer.remainingMillis(36000) == 0);
        check(timer.countdown(35999).endsWith("1s"));
        check(timer.report(DsSetupTimer.Result.TIMEOUT,36000,34).equals(
                "Android API 34 · TIMEOUT\nSTART 2000ms\nDIRECTORY 8000ms\nSOCKET 7000ms\nBACKUP 5000ms\nREQUEST 13000ms"));
        check(timer.remaining(35999) == 1 && timer.remaining(36000) == 0);
        check(timer.error().contains("QR code"));
        timer.clear();
        check(!timer.running() && timer.countdown(37000).isEmpty());
        timer.enter(START, 37000);
        check(!timer.report(DsSetupTimer.Result.ERROR,38000,34).contains("DIRECTORY"));
        check(timer.remaining(37000) == 35);
        timer.enter(SCAN, 40000);
        timer.enter(SCAN, 140000);
        check(timer.remaining(220000) == 0);
        timer.enter(DOWNLOAD, 221000);
        timer.enter(DOWNLOAD, 241000);
        check(timer.remaining(300999) == 1 && timer.remaining(301000) == 0);
        System.out.println("PASS: bounded tap-to-QR deadline, retry reset, QR rotation and download inactivity timeout");
    }
}
