package io.github.ksisodiya90.listeningshelf

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeTest {
    @Test fun picksFavorLikedShowsAndSkipPlayedSavedOrQueuedEpisodes() {
        val a = Show(feed="https://a.org")
        val b = Show(feed="https://b.org")
        val played = Episode(a,"Played","https://a.org/old")
        val fresh = Episode(a,"Fresh","https://a.org/new")
        val excluded = Episode(b,"Saved","https://b.org/saved")
        val suggestion = Episode(b,"Suggested","https://b.org/new")
        val feeds = mapOf(a.feed to listOf(played, fresh), b.feed to listOf(excluded, suggestion))
        assertEquals(listOf(suggestion, fresh), recommendations(listOf(a,b),feeds,listOf(played),listOf(excluded),setOf(excluded.id)))
    }
}
