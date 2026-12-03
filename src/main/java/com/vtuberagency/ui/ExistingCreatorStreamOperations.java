package com.vtuberagency.ui;

import com.vtuberagency.controller.ScheduleController;
import com.vtuberagency.database.VTuberFunction;
import com.vtuberagency.model.Schedule;
import com.vtuberagency.ui.Vtuber_contentController.StreamOperations;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** Uses the existing backend with the creator ID captured by the screen. No SQL is added here. */
public final class ExistingCreatorStreamOperations implements StreamOperations {
    private final int creatorId;
    private final String fallbackName;

    ExistingCreatorStreamOperations(int creatorId, String fallbackName) {
        this.creatorId = creatorId;
        this.fallbackName = fallbackName;
    }

    @Override
    public Result load() throws SQLException {
        String name = readCreatorName();
        ArrayList<Schedule> upcoming = new ArrayList<Schedule>();
        Timestamp now = new Timestamp(System.currentTimeMillis());
        for (Schedule stream : readAll(name)) {
            if (!stream.getScheduledAt().before(now)) {
                upcoming.add(stream);
            }
        }
        return new Result(name, upcoming);
    }

    private String readCreatorName() throws SQLException {
        try (ResultSet rows = requireRows(VTuberFunction.getVTuberProfile(creatorId));
             Statement statement = rows.getStatement()) {
            if (!rows.next()) {
                throw new SQLException("Creator profile not found.");
            }
            String name = rows.getString("stage_name");
            if (name == null || name.isBlank()) {
                name = rows.getString("username");
            }
            if (name == null || name.isBlank()) {
                name = fallbackName;
            }
            return name;
        }
    }

    private ArrayList<Schedule> readAll(String name) throws SQLException {
        ArrayList<Schedule> streams = new ArrayList<Schedule>();
        // The raw list is also used for verification: filtering a row out is not proof of deletion.
        try (ResultSet rows = requireRows(VTuberFunction.getSchedulesByVTuber(creatorId));
             Statement statement = rows.getStatement()) {
            while (rows.next()) {
                int id = rows.getInt("schedule_id");
                Timestamp start = rows.getTimestamp("scheduled_at");
                if (id <= 0 || start == null) {
                    throw new SQLException("Invalid saved schedule.");
                }
                streams.add(new Schedule(id, creatorId, rows.getString("title"), start,
                        rows.getString("platform"), name, null));
            }
        }
        return streams;
    }

    @Override
    public boolean add(String title, Timestamp start, String platform) {
        List<String> errors = ScheduleController.validateScheduleInput(title, start, platform);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }
        requireFuture(start);
        return VTuberFunction.addSchedule(creatorId, title, start, platform);
    }

    @Override
    public boolean reschedule(int scheduleId, Timestamp start) throws SQLException {
        requireFuture(start);
        requireOwned(scheduleId);
        boolean reported = VTuberFunction.updateSchedule(scheduleId, creatorId, start);
        Schedule saved = find(readAll(fallbackName), scheduleId);
        return reported && saved != null && saved.getScheduledAt().toInstant().equals(start.toInstant());
    }

    @Override
    public boolean cancel(int scheduleId) throws SQLException {
        requireOwned(scheduleId);
        boolean reported = VTuberFunction.cancelSchedule(scheduleId, creatorId);
        return reported && find(readAll(fallbackName), scheduleId) == null;
    }

    private void requireOwned(int scheduleId) throws SQLException {
        if (scheduleId <= 0 || find(readAll(fallbackName), scheduleId) == null) {
            throw new IllegalStateException("This stream is no longer in your saved schedule. Refresh first.");
        }
    }

    private Schedule find(List<Schedule> streams, int scheduleId) {
        for (Schedule stream : streams) {
            if (stream.getScheduleId() == scheduleId) {
                return stream;
            }
        }
        return null;
    }

    private void requireFuture(Timestamp start) {
        if (start == null || !start.after(new Timestamp(System.currentTimeMillis()))) {
            throw new IllegalArgumentException("Choose a future start date and time (UTC).");
        }
    }

    private ResultSet requireRows(ResultSet rows) throws SQLException {
        if (rows == null) {
            throw new SQLException("The backend could not load creator streams.");
        }
        return rows;
    }

    public static class Result {
        private final String creatorName;
        private final ArrayList<Schedule> streams;

        public Result(String creatorName, List<Schedule> streams) {
            if (streams == null) {
                throw new IllegalArgumentException("Stream results must not be null.");
            }
            this.creatorName = creatorName;
            this.streams = new ArrayList<Schedule>();
            for (Schedule stream : streams) {
                if (stream == null || stream.getScheduleId() <= 0 || stream.getScheduledAt() == null) {
                    throw new IllegalArgumentException("Saved stream IDs and start times are required.");
                }
                this.streams.add(stream);
            }
        }

        public String getCreatorName() { return creatorName; }
        public ArrayList<Schedule> getStreams() { return new ArrayList<Schedule>(streams); }
    }

    public static class ChangeResult {
        private final boolean confirmed;
        private final Result result;

        public ChangeResult(boolean confirmed, Result result) {
            this.confirmed = confirmed;
            this.result = result;
        }

        public boolean isConfirmed() { return confirmed; }
        public Result getResult() { return result; }
    }
}
