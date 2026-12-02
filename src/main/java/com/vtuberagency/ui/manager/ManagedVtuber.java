package com.vtuberagency.ui.manager;

/** The supplied display data for one creator on the Manage VTubers page. */
public class ManagedVtuber {
    private final String id;
    private final String displayName;
    private final String platform;
    private final String channelHandle;
    private final String audienceText;
    private final String nextStreamText;

    public ManagedVtuber(String id, String displayName, String platform,
            String channelHandle, String audienceText, String nextStreamText) {
        this.id = id;
        this.displayName = displayName;
        this.platform = platform;
        this.channelHandle = channelHandle;
        this.audienceText = audienceText;
        this.nextStreamText = nextStreamText;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPlatform() {
        return platform;
    }

    public String getChannelHandle() {
        return channelHandle;
    }

    public String getAudienceText() {
        return audienceText;
    }

    public String getNextStreamText() {
        return nextStreamText;
    }
}
