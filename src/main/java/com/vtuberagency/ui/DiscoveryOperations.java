package com.vtuberagency.ui;

import com.vtuberagency.model.Vtuber;
import java.util.List;
import java.util.Set;

/** Data needed by Discover, detached from JDBC and bound to one authenticated fan. */
public interface DiscoveryOperations {
    record Snapshot(String fanName, List<Vtuber> creators, Set<Integer> followedIds) {
        public Snapshot {
            creators = List.copyOf(creators);
            followedIds = Set.copyOf(followedIds);
        }
    }

    Snapshot load(String stageName) throws Exception;

    /** A false result can include a partially saved change; always reread before retrying. */
    boolean setFollowing(int vtuberId, boolean following) throws Exception;
}
