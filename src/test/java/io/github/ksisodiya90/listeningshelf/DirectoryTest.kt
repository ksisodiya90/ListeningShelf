package io.github.ksisodiya90.listeningshelf

import org.junit.Assert.assertEquals
import org.junit.Test

class DirectoryTest {
    @Test fun publicPodverseFeedsOnly() {
        val data = """[[{"title":"One","feedUrls":[{"url":"https://example.org/feed"}]},
            {"title":"Private","credentialsRequired":true,"feedUrls":[{"url":"https://example.org/p"}]}],2]"""
        assertEquals(listOf("One"), parsePodverse(data).map { it.title })
    }

    @Test fun fyydFiltersUnsafeAndDuplicateFeeds() {
        val data = """{"status":1,"data":[{"title":"One","xmlURL":"https://example.org/feed"},
            {"title":"Repeat","xmlURL":"https://example.org/feed"},
            {"title":"Hidden","xmlURL":"https://user@example.org/feed"}]}"""
        assertEquals(listOf("One"), parseFyyd(data).map { it.title })
    }
}
