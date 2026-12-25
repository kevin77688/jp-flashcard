package com.kevin77688.jpflashcard.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WordSearchTest {
    private val words = listOf(
        WordCard("eat", "食べます", "たべます", "吃", "to eat"),
        WordCard("concert", null, "コンサート", "音樂會", "Concert"),
    )

    private fun ids(query: String) = words.search(query).map { it.id }

    @Test fun findsByAnySpelling() {
        for (query in listOf("tabe", "たべ", "食べ", "吃", "eat")) assertEquals(query, listOf("eat"), ids(query))
        for (query in listOf("konsa", "コンサ", "音樂", "CONCERT")) assertEquals(query, listOf("concert"), ids(query))
    }

    @Test fun blankShowsAllAndNonsenseNothing() {
        assertEquals(listOf("eat", "concert"), ids("  "))
        assertEquals(emptyList<String>(), ids("zzz"))
    }
}
