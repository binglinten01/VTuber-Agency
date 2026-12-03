package com.vtuberagency.ui;

import com.vtuberagency.database.FanFunction;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

/** Frontend mapping; all queries remain in the existing backend. */
public final class ExistingFanScheduleOperations implements Callable<ExistingFanScheduleOperations.Result> {
    private final int fanId;
    private final String fallbackName;

    ExistingFanScheduleOperations(int fanId, String fallbackName) {
        this.fanId = fanId;
        this.fallbackName = fallbackName;
    }

    @Override
    public Result call() throws SQLException {
        String fanName = readFanName();
        ArrayList<FanStreamView> streams = new ArrayList<FanStreamView>();
        // The returned cursor and statement belong to this read, but the connection is shared.
        try (ResultSet rows = requireRows(FanFunction.getFollowedSchedules(fanId));
             Statement statement = rows.getStatement()) {
            Timestamp now = new Timestamp(System.currentTimeMillis());
            while (rows.next()) {
                Timestamp scheduledAt = rows.getTimestamp("scheduled_at");
                if (scheduledAt == null) {
                    throw new SQLException("A saved stream has no scheduled time.");
                }
                // The existing query orders all followed streams, including past streams.
                if (!scheduledAt.before(now)) {
                    FanStreamView stream = new FanStreamView(rows.getString("stage_name"),
                            rows.getString("title"), scheduledAt, rows.getString("platform"));
                    streams.add(stream);
                }
            }
        }
        return new Result(fanName, streams);
    }

    private String readFanName() throws SQLException {
        try (ResultSet rows = requireRows(FanFunction.getFanProfile(fanId));
             Statement statement = rows.getStatement()) {
            if (!rows.next()) {
                throw new SQLException("Fan profile not found.");
            }
            String name = rows.getString("display_name");
            if (name == null || name.isBlank()) {
                name = rows.getString("username");
            }
            if (name == null || name.isBlank()) {
                name = fallbackName;
            }
            return name;
        }
    }

    private ResultSet requireRows(ResultSet rows) throws SQLException {
        if (rows == null) {
            throw new SQLException("The backend could not load the fan schedule.");
        }
        return rows;
    }

    /** Keeps the fan name and stream list together as one completed read. */
    public static class Result {
        private final String fanName;
        private final ArrayList<FanStreamView> streams;

        public Result(String fanName, List<FanStreamView> streams) {
            if (streams == null) {
                throw new IllegalArgumentException("Stream results must not be null.");
            }
            this.fanName = fanName;
            this.streams = new ArrayList<FanStreamView>();
            for (FanStreamView stream : streams) {
                if (stream == null) {
                    throw new IllegalArgumentException("Stream results must not contain null.");
                }
                this.streams.add(stream);
            }
        }

        public String getFanName() {
            return fanName;
        }

        public ArrayList<FanStreamView> getStreams() {
            return new ArrayList<FanStreamView>(streams);
        }
    }
}
