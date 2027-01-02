package io.github.ksisodiya90.listeningshelf

import org.junit.Assert.*
import org.junit.Test

class DiscoverTest {
    @Test
    fun chartOrderAndPublicFeeds() {
        val result =
            discover("Top charts", "", "in") { url ->
                if ("marketingtools" in url)
                    """{"feed":{"results":[{"id":"2"},{"id":"1"},{"id":"3"},{"id":"4"}]}}"""
                else {
                    assertTrue(url.endsWith("id=2,1,3,4"))
                    """{"results":[{"collectionId":1,"collectionName":"A","feedUrl":"https://one.com/rss"},
                {"collectionId":2,"collectionName":"B","feedUrl":"https://two.com/rss"},
                {"collectionId":3,"collectionName":"C","feedUrl":"http://three.com/rss"},
                {"collectionId":4,"collectionName":"D","collectionPrice":4,"feedUrl":"https://four.com/rss"}]}"""
                }
            }
        assertEquals(listOf("B", "A"), result.map { it.title })
    }

    @Test
    fun newArrivalsUseLastDirectoryPage() {
        val result =
            discover("New", "", "us") { url ->
                if (url.endsWith("page=1"))
                    """{"status":1,"data":[{"title":"B","xmlURL":"https://b.org/"},{"title":"C","xmlURL":"https://c.org/"}]}"""
                else
                    """{"status":1,"meta":{"paging":{"last_page":1}},"data":[{"title":"A","xmlURL":"https://a.org/"}]}"""
            }
        assertEquals(listOf("C", "B", "A"), result.map { it.title })
    }

    @Test
    fun mixedResultsAlternateAndDeduplicate() {
        val a = Show(feed = "https://a.org")
        val b = Show(feed = "https://b.org")
        val c = Show(feed = "https://c.org")
        assertEquals(
            listOf(a, b, c),
            blend(listOf(listOf(a, c), listOf(b, a.copy(feed = a.feed + "/")))),
        )
    }

    @Test
    fun searchEncodesUserInput() {
        catalogs.forEach { source ->
            discover(source, "a & b", "in") { url ->
                assertTrue(url.endsWith("a+%26+b"))
                when (source) {
                    "Podverse" -> "[[]]"
                    "fyyd" -> """{"status":1,"data":[]}"""
                    else -> """{"results":[]}"""
                }
            }
        }
    }
}
