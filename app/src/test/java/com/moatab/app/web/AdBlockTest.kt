package com.moatab.app.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdBlockTest {
    private val domains = setOf("doubleclick.net", "ads.example.co.kr")

    @Test
    fun blocksListedDomainAndItsSubdomains_fromOtherSites() {
        assertTrue(isAdRequest("doubleclick.net", "news.example.com", domains))
        assertTrue(isAdRequest("ad.g.doubleclick.net", "news.example.com", domains))
        assertFalse(isAdRequest("notdoubleclick.net", "news.example.com", domains))
    }

    @Test
    fun keepsThePagesOwnSite() {
        assertFalse(isAdRequest("ads.example.co.kr", "www.example.co.kr", domains))
        assertTrue(isAdRequest("ads.example.co.kr", "www.other.co.kr", domains))
    }
}
