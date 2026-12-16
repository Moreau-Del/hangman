package org.hangman.vk;

import com.fasterxml.jackson.databind.JsonNode;

public class LongPollUpdate {

    private final String type;
    private final JsonNode object;

    public LongPollUpdate(String type, JsonNode object) {
        this.type = type;
        this.object = object;
    }

    public String getType() {
        return type;
    }

    public JsonNode getObject() {
        return object;
    }
}
