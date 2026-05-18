package com.chatroom.filter;

import com.chatroom.common.Constants;
import com.chatroom.model.SensitiveWord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SensitiveFilterTest {

    private SensitiveFilter filter;

    @BeforeEach
    void setUp() {
        filter = new SensitiveFilter();
        List<SensitiveWord> words = new ArrayList<>();

        SensitiveWord sw1 = new SensitiveWord();
        sw1.setId(1L);
        sw1.setWord("bad");
        sw1.setLevel(Constants.SENSITIVE_LEVEL_LOW);
        sw1.setStatus(1);
        words.add(sw1);

        SensitiveWord sw2 = new SensitiveWord();
        sw2.setId(2L);
        sw2.setWord("badword");
        sw2.setLevel(Constants.SENSITIVE_LEVEL_HIGH);
        sw2.setStatus(1);
        words.add(sw2);

        SensitiveWord sw3 = new SensitiveWord();
        sw3.setId(3L);
        sw3.setWord("testbad");
        sw3.setLevel(Constants.SENSITIVE_LEVEL_MEDIUM);
        sw3.setStatus(1);
        words.add(sw3);

        filter.loadSensitiveWords(words);
    }

    @Test
    void testPassCleanText() {
        SensitiveFilter.FilterResult result = filter.filterText("hello world");
        assertFalse(result.isBlocked());
        assertEquals("hello world", result.getText());
    }

    @Test
    void testReplaceLowLevelWord() {
        SensitiveFilter.FilterResult result = filter.filterText("this is bad");
        assertFalse(result.isBlocked());
        assertEquals("this is ***", result.getText());
    }

    @Test
    void testBlockHighLevelWord() {
        SensitiveFilter.FilterResult result = filter.filterText("this is badword");
        assertTrue(result.isBlocked());
    }

    @Test
    void testFilterMultipleWords() {
        SensitiveFilter.FilterResult result = filter.filterText("this is bad and testbad");
        assertFalse(result.isBlocked());
        assertEquals("this is *** and *******", result.getText());
    }

    @Test
    void testEmptyText() {
        SensitiveFilter.FilterResult result = filter.filterText("");
        assertFalse(result.isBlocked());
        assertEquals("", result.getText());
    }

    @Test
    void testHotReload() {
        List<SensitiveWord> newWords = new ArrayList<>();
        SensitiveWord sw = new SensitiveWord();
        sw.setId(10L);
        sw.setWord("newbad");
        sw.setLevel(Constants.SENSITIVE_LEVEL_HIGH);
        sw.setStatus(1);
        newWords.add(sw);

        filter.reload(newWords);

        SensitiveFilter.FilterResult result = filter.filterText("this is newbad");
        assertTrue(result.isBlocked());
    }
}
