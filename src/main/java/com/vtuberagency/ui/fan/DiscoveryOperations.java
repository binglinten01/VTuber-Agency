package com.vtuberagency.ui.fan;

import com.vtuberagency.model.Vtuber;
import java.util.ArrayList;

/** Read-only UI dependency; returns already mapped creators, without JDBC or follow actions. */
public interface DiscoveryOperations {
    ArrayList<Vtuber> load() throws Exception;
}
