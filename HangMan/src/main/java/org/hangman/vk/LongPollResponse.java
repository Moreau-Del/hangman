package org.hangman.vk;

import java.util.List;

public class LongPollResponse {

    private final String ts;
    private final List<LongPollUpdate> updates;
    private final Integer failed;

    public LongPollResponse(
            String ts,
            List<LongPollUpdate> updates,
            Integer failed
    ) {
        this.ts = ts;
        this.updates = List.copyOf(updates);
        this.failed = failed;
    }

    public String getTs() {
        return ts;
    }

    public List<LongPollUpdate> getUpdates() {
        return updates;
    }

    public Integer getFailed() {
        return failed;
    }
}
