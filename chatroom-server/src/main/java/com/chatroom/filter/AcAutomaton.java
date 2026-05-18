package com.chatroom.filter;

import java.util.*;

public class AcAutomaton {

    private final TrieNode root;

    public AcAutomaton(Trie trie) {
        this.root = trie.getRoot();
        buildFailPointers();
    }

    private void buildFailPointers() {
        Queue<TrieNode> queue = new LinkedList<>();

        for (TrieNode child : root.children.values()) {
            child.fail = root;
            queue.offer(child);
        }

        while (!queue.isEmpty()) {
            TrieNode current = queue.poll();

            for (Map.Entry<Character, TrieNode> entry : current.children.entrySet()) {
                char c = entry.getKey();
                TrieNode child = entry.getValue();

                TrieNode failNode = current.fail;
                while (failNode != null && !failNode.children.containsKey(c)) {
                    failNode = failNode.fail;
                }

                child.fail = (failNode != null) ? failNode.children.getOrDefault(c, root) : root;

                if (child.fail.isEnd) {
                    if (!child.isEnd) {
                        child.isEnd = true;
                        child.wordId = child.fail.wordId;
                        child.level = child.fail.level;
                    }
                }

                queue.offer(child);
            }
        }
    }

    public List<MatchResult> match(String text) {
        List<MatchResult> results = new ArrayList<>();
        TrieNode node = root;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            while (node != root && !node.children.containsKey(c)) {
                node = node.fail;
            }

            node = node.children.getOrDefault(c, root);

            TrieNode temp = node;
            while (temp != root && temp.isEnd) {
                int endPos = i + 1;
                int startPos = endPos - getWordLength(temp);
                results.add(new MatchResult(startPos, endPos, temp.wordId, temp.level));
                temp = temp.fail;
            }
        }

        return results;
    }

    private int getWordLength(TrieNode node) {
        int len = 0;
        TrieNode current = node;
        while (current != root) {
            len++;
            current = findParent(current);
        }
        return len;
    }

    private TrieNode findParent(TrieNode target) {
        Queue<TrieNode> queue = new LinkedList<>();
        queue.offer(root);
        while (!queue.isEmpty()) {
            TrieNode node = queue.poll();
            for (TrieNode child : node.children.values()) {
                if (child == target) {
                    return node;
                }
                queue.offer(child);
            }
        }
        return root;
    }

    public static class MatchResult {
        private final int start;
        private final int end;
        private final long wordId;
        private final int level;

        public MatchResult(int start, int end, long wordId, int level) {
            this.start = start;
            this.end = end;
            this.wordId = wordId;
            this.level = level;
        }

        public int getStart() { return start; }
        public int getEnd() { return end; }
        public long getWordId() { return wordId; }
        public int getLevel() { return level; }
    }
}
