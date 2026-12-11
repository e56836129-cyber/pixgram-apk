package com.example.ui.screens

import com.example.data.StarterShowcase
import com.example.data.model.PostItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFiltersTest {

    @Test
    fun `type Photos and Videos partition starter posts accurately`() {
        val photos = SearchFilterEngine.filterPosts(
            allPosts = StarterShowcase.starterPosts,
            query = "",
            state = SearchFilterState(type = SearchResultType.PHOTOS)
        )
        val videos = SearchFilterEngine.filterPosts(
            allPosts = StarterShowcase.starterPosts,
            query = "",
            state = SearchFilterState(type = SearchResultType.VIDEOS)
        )

        assertTrue(photos.isNotEmpty())
        assertTrue(videos.isNotEmpty())
        assertTrue(photos.all { !it.isVideoPost })
        assertTrue(videos.all { it.isVideoPost })
        assertEquals(StarterShowcase.starterPosts.size, photos.size + videos.size)
    }

    @Test
    fun `type Profile returns matching creator profiles and hides posts`() {
        val profiles = SearchFilterEngine.buildSearchProfiles(StarterShowcase.starterPosts)
        val state = SearchFilterState(type = SearchResultType.PROFILE)

        val matchedProfiles = SearchFilterEngine.filterProfiles(profiles, "milan", state)
        val matchedPosts = SearchFilterEngine.filterPosts(StarterShowcase.starterPosts, "milan", state)

        assertEquals(1, matchedProfiles.size)
        assertEquals("atelier_milan", matchedProfiles.first().handle)
        assertTrue(matchedPosts.isEmpty())

        val allProfilesWhenBlank = SearchFilterEngine.filterProfiles(profiles, "", state)
        assertEquals(StarterShowcase.creators.size, allProfilesWhenBlank.size)
    }

    @Test
    fun `features and sort prioritize filter posts accurately`() {
        val filtered = SearchFilterEngine.filterPosts(
            allPosts = StarterShowcase.starterPosts,
            query = "",
            state = SearchFilterState(
                type = SearchResultType.VIDEOS,
                sortBy = SearchSortBy.MOST_LIKED,
                features = setOf(SearchFeatureFilter.SHORTS, SearchFeatureFilter.LOCATION)
            )
        )

        assertEquals(2, filtered.size)
        assertTrue(filtered.all { it.mediaType == PostItem.MEDIA_SHORT && it.location.isNotBlank() })
        assertTrue(filtered[0].likesCount >= filtered[1].likesCount)
    }

    @Test
    fun `filter state tracks default and active count`() {
        val defaultState = SearchFilterState()
        assertTrue(defaultState.isDefault)
        assertEquals(0, defaultState.activeCount)

        val customized = SearchFilterState(
            type = SearchResultType.PHOTOS,
            uploadDate = SearchUploadDate.THIS_WEEK,
            features = setOf(SearchFeatureFilter.LOCATION, SearchFeatureFilter.CAROUSEL)
        )
        assertFalse(customized.isDefault)
        assertEquals(4, customized.activeCount)
    }

    @Test
    fun `slash u username queries parse cleanly and match creator profiles and posts`() {
        val parsedRoute = SearchFilterEngine.parseUserQuery("/u/atelier_milan")
        assertTrue(parsedRoute.isUserRoute)
        assertEquals("atelier_milan", parsedRoute.cleanQuery)
        assertEquals("atelier_milan", parsedRoute.explicitHandle)

        val profiles = SearchFilterEngine.buildSearchProfiles(StarterShowcase.starterPosts)
        val matched = SearchFilterEngine.filterProfiles(profiles, "/u/atelier_milan", SearchFilterState())
        assertEquals(1, matched.size)
        assertEquals("atelier_milan", matched.first().handle)

        val matchedAt = SearchFilterEngine.filterProfiles(profiles, "@milan", SearchFilterState())
        assertEquals(1, matchedAt.size)
        assertEquals("atelier_milan", matchedAt.first().handle)

        val matchedPosts = SearchFilterEngine.filterPosts(
            StarterShowcase.starterPosts,
            "/u/atelier_milan",
            SearchFilterState()
        )
        assertTrue(matchedPosts.isNotEmpty())
        assertTrue(matchedPosts.all { it.authorHandle.equals("atelier_milan", ignoreCase = true) })

        val unknownUser = SearchFilterEngine.parseUserQuery("/u/new_creator_99")
        assertTrue(unknownUser.isUserRoute)
        assertEquals("new_creator_99", unknownUser.explicitHandle)
    }
}
