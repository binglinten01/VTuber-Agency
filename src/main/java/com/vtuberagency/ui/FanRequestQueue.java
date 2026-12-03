package com.vtuberagency.ui;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/** Runs Discover, schedule, and poll requests in submission order on one background worker. */
final class FanRequestQueue {
    private static final ExecutorService REQUESTS =
            Executors.newSingleThreadExecutor(new FanThreadFactory());

    private FanRequestQueue() {
    }

    public static void execute(Runnable request) {
        REQUESTS.execute(request);
    }

    private static class FanThreadFactory implements ThreadFactory {
        @Override
        public Thread newThread(Runnable request) {
            Thread worker = new Thread(request, "fan-requests");
            worker.setDaemon(true);
            return worker;
        }
    }
}
