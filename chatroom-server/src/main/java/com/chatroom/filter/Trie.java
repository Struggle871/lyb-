package com.chatroom.filter;

public class Trie {

    private final TrieNode root;

    public Trie() {
        this.root = new TrieNode();
    }

    public TrieNode getRoot() {
        return root;
    }

    public void insert(String word, long wordId, int level) {
        TrieNode node = root;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            node = node.children.computeIfAbsent(c, k -> new TrieNode());
        }
        node.isEnd = true;
        node.wordId = wordId;
        node.level = level;
    }

    public boolean search(String text) {
        TrieNode node = root;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            node = node.children.get(c);
            if (node == null) {
                return false;
            }
            if (node.isEnd) {
                return true;
            }
        }
        return node.isEnd;
    }
}
