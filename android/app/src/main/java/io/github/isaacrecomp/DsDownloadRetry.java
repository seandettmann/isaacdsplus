package io.github.isaacrecomp;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

final class DsDownloadRetry {
    interface Attempt<T> { T run() throws Exception; }
    interface Pause { void next(int attempt) throws InterruptedException; }
    static <T> T fetch(Attempt<T> attempt, Pause pause) throws Exception {
        for (int i = 1; ; i++) {
            DsGameInstall.checkCancelled();
            try { return attempt.run(); }
            catch (ExecutionException | TimeoutException failed) {
                DsGameInstall.checkCancelled();
                if (i == 3) throw new DsGameInstall.Problem(
                        "Steam download interrupted. Sign in again to retry. Available chunks will be checked and reused.");
                pause.next(i);
            }
        }
    }
}
