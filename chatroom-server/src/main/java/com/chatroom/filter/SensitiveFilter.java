package com.chatroom.filter;

import com.chatroom.common.Constants;
import com.chatroom.model.SensitiveWord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class SensitiveFilter {
    private static final Logger logger = LoggerFactory.getLogger(SensitiveFilter.class);

    private final AtomicReference<AcAutomaton> automatonRef;

    public SensitiveFilter() {
        this.automatonRef = new AtomicReference<>(null);
    }

    public void loadSensitiveWords(List<SensitiveWord> words) {
        Trie trie = new Trie();
        for (SensitiveWord sw : words) {
            if (sw.getStatus() == 1) {
                trie.insert(sw.getWord(), sw.getId(), sw.getLevel());
            }
        }
        AcAutomaton automaton = new AcAutomaton(trie);
        automatonRef.set(automaton);
        logger.info("Sensitive filter loaded: {} words", words.size());
    }

    public FilterResult filterText(String text) {
        AcAutomaton automaton = automatonRef.get();
        if (automaton == null) {
            return FilterResult.pass(text);
        }

        List<AcAutomaton.MatchResult> matches = automaton.match(text);
        if (matches.isEmpty()) {
            return FilterResult.pass(text);
        }

        int maxLevel = 0;
        for (AcAutomaton.MatchResult match : matches) {
            if (match.getLevel() > maxLevel) {
                maxLevel = match.getLevel();
            }
        }

        if (maxLevel >= Constants.SENSITIVE_LEVEL_HIGH) {
            return FilterResult.block();
        }

        String replaced = applyReplace(text, matches);
        return FilterResult.replace(replaced);
    }

    private String applyReplace(String text, List<AcAutomaton.MatchResult> matches) {
        StringBuilder sb = new StringBuilder(text);
        for (AcAutomaton.MatchResult match : matches) {
            if (match.getLevel() < Constants.SENSITIVE_LEVEL_HIGH) {
                for (int i = match.getStart(); i < match.getEnd() && i < sb.length(); i++) {
                    sb.setCharAt(i, '*');
                }
            }
        }
        return sb.toString();
    }

    public void reload(List<SensitiveWord> words) {
        Trie trie = new Trie();
        for (SensitiveWord sw : words) {
            if (sw.getStatus() == 1) {
                trie.insert(sw.getWord(), sw.getId(), sw.getLevel());
            }
        }
        AcAutomaton newAutomaton = new AcAutomaton(trie);
        AcAutomaton oldAutomaton = automatonRef.getAndSet(newAutomaton);
        logger.info("Sensitive filter reloaded: {} words (was {} words)",
                words.size(),
                oldAutomaton != null ? "active" : "none");
    }

    public static class FilterResult {
        private final String text;
        private final boolean blocked;

        private FilterResult(String text, boolean blocked) {
            this.text = text;
            this.blocked = blocked;
        }

        public static FilterResult pass(String text) {
            return new FilterResult(text, false);
        }

        public static FilterResult replace(String text) {
            return new FilterResult(text, false);
        }

        public static FilterResult block() {
            return new FilterResult(null, true);
        }

        public String getText() { return text; }
        public boolean isBlocked() { return blocked; }
    }
}
