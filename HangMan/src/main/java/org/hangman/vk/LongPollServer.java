package org.hangman.vk;

public class LongPollServer {

    private final String server;
    private final String key;
    private final String ts;

    public LongPollServer(String server, String key, String ts) {
        this.server = server;
        this.key = key;
        this.ts = ts;
    }

    public String getServer() {
        return server;
    }

    public String getKey() {
        return key;
    }

    public String getTs() {
        return ts;
    }
}
