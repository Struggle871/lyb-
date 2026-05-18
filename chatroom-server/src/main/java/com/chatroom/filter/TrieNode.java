package com.chatroom.filter;

import java.util.HashMap;
import java.util.Map;

public class TrieNode {
    Map<Character, TrieNode> children;
    boolean isEnd;
    long wordId;
    int level;
    TrieNode fail;

    public TrieNode() {
        this.children = new HashMap<>();
        this.isEnd = false;
        this.wordId = -1;
        this.level = 0;
        this.fail = null;
    }
}
