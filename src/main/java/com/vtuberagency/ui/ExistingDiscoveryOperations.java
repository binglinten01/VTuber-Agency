package com.vtuberagency.ui;

import com.vtuberagency.database.FanFunction;
import com.vtuberagency.database.UtilityFunction;
import com.vtuberagency.model.TalentStatus;
import com.vtuberagency.model.Vtuber;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Frontend mapping only: delegates queries and writes to the unchanged backend. */
final class ExistingDiscoveryOperations implements DiscoveryOperations {
    private final int fanId;
    private final String fallbackName;

    ExistingDiscoveryOperations(int fanId, String fallbackName) {
        this.fanId = fanId;
        this.fallbackName = fallbackName;
    }

    @Override
    public Snapshot load(String stageName) throws SQLException {
        String name = readFanName();
        List<Vtuber> creators = readCreators(stageName);
        Set<Integer> followedIds = new HashSet<>();
        try (ResultSet rows = requireRows(FanFunction.getFollowedVTubers(fanId));
             Statement statement = rows.getStatement()) {
            while (rows.next()) followedIds.add(rows.getInt("user_id"));
        }
        return new Snapshot(name, creators, followedIds);
    }

    private String readFanName() throws SQLException {
        // Close returned cursors/statements, never the backend's shared connection.
        try (ResultSet rows = requireRows(FanFunction.getFanProfile(fanId));
             Statement statement = rows.getStatement()) {
            if (!rows.next()) throw new SQLException("Fan profile not found.");
            String name = rows.getString("display_name");
            if (name == null || name.isBlank()) name = rows.getString("username");
            return name == null || name.isBlank() ? fallbackName : name;
        }
    }

    private List<Vtuber> readCreators(String stageName) throws SQLException {
        boolean searching = !stageName.isBlank();
        List<Vtuber> creators = new ArrayList<>();
        try (ResultSet rows = requireRows(searching
                ? UtilityFunction.searchVTubers(stageName) : UtilityFunction.getAllVTubers());
             Statement statement = rows.getStatement()) {
            while (rows.next()) {
                String status = rows.getString("talent_status");
                // Search returns fewer columns than the complete discovery query.
                Integer managerId = searching ? null : rows.getObject("managed_by", Integer.class);
                creators.add(new Vtuber(rows.getInt("user_id"), rows.getString("username"),
                        rows.getString("stage_name"), status == null ? null : TalentStatus.valueOf(status),
                        searching ? null : rows.getDate("debut_date"), managerId,
                        rows.getObject("follower_count", Integer.class)));
            }
        }
        // The existing search SQL has no ORDER BY; keep grouping stable after every reload.
        creators.sort(Comparator.comparing(ExistingDiscoveryOperations::displayName,
                String.CASE_INSENSITIVE_ORDER).thenComparingInt(Vtuber::getUserId));
        return creators;
    }

    private static String displayName(Vtuber creator) {
        String name = creator.getStageName();
        if (name == null || name.isBlank()) name = creator.getUsername();
        return name == null ? "" : name;
    }

    private static ResultSet requireRows(ResultSet rows) throws SQLException {
        if (rows == null) throw new SQLException("The backend could not load discovery data.");
        return rows;
    }

    @Override
    public boolean setFollowing(int vtuberId, boolean following) {
        if (vtuberId <= 0) throw new IllegalArgumentException("A saved creator is required.");
        return following ? FanFunction.followVTuber(fanId, vtuberId)
                : FanFunction.unfollowVTuber(fanId, vtuberId);
    }
}
