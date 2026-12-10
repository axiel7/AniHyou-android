package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.media.AnimeSeason
import com.axiel7.anihyou.core.model.media.CountryOfOrigin
import com.axiel7.anihyou.core.network.type.MediaListStatus
import com.axiel7.anihyou.core.network.type.MediaSeason
import com.axiel7.anihyou.core.network.type.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WrappedAlgorithmTest {

    // test data helpers

    private fun entry(
        mediaId: Int,
        title: String = "Media $mediaId",
        type: MediaType = MediaType.ANIME,
        listStatus: MediaListStatus = MediaListStatus.COMPLETED,
        genres: List<String> = emptyList(),
        studios: List<WrappedStudio> = emptyList(),
        countryOfOrigin: CountryOfOrigin? = CountryOfOrigin.JAPAN,
        weightedScore: Int? = 70,
        progress: Int? = 12,
        durationPerEpisode: Int? = 24,
        repeat: Int = 0,
        score: Double = 0.0,
        completedAt: LocalDate? = LocalDate.of(2025, 6, 15),
    ) = WrappedEntry(
        mediaId = mediaId,
        title = title,
        coverUrl = null,
        coverColor = null,
        type = type,
        format = null,
        listStatus = listStatus,
        genres = genres,
        studios = studios,
        countryOfOrigin = countryOfOrigin,
        episodes = progress,
        chapters = null,
        volumes = null,
        durationPerEpisode = durationPerEpisode,
        progress = progress,
        progressVolumes = null,
        repeat = repeat,
        score = score,
        startedAt = null,
        completedAt = completedAt,
        updatedAtEpoch = 0L,
        weightedScore = weightedScore,
    )

    private val studioA = WrappedStudio(1, "Studio A", isAnimationStudio = true)
    private val studioB = WrappedStudio(2, "Studio B", isAnimationStudio = true)

    // period

    @Test
    fun `year period only includes entries completed inside it`() {
        val in2025 = entry(1, completedAt = LocalDate.of(2025, 3, 10))
        val in2024 = entry(2, completedAt = LocalDate.of(2024, 3, 10))
        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), listOf(in2025, in2024))
        assertEquals(1, result.totals.entriesCount)
    }

    @Test
    fun `winter period spans december of previous year`() {
        val dec2024 = entry(1, completedAt = LocalDate.of(2024, 12, 20))
        val feb2025 = entry(2, completedAt = LocalDate.of(2025, 2, 28))
        val mar2025 = entry(3, completedAt = LocalDate.of(2025, 3, 1)) // spring
        val period = WrappedPeriod.Season(AnimeSeason(2025, MediaSeason.WINTER))
        val result = WrappedAlgorithm.build(period, listOf(dec2024, feb2025, mar2025))
        assertEquals(2, result.totals.entriesCount)
    }

    @Test
    fun `entries with no dates fall out of every period`() {
        val undated = entry(1, completedAt = null).let {
            it.copy(startedAt = null)
        }
        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), listOf(undated))
        assertEquals(0, result.totals.entriesCount)
    }

    // totals

    @Test
    fun `rewatch counts towards consumed units`() {
        val once = entry(1, progress = 12, repeat = 0)
        val thrice = entry(2, progress = 12, repeat = 2)
        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            listOf(once, thrice),
        )
        assertEquals(48L, result.totals.episodesWatched)
        assertEquals(24, result.totals.rewatchedUnits)
    }

    // studios

    @Test
    fun `top studios require two entries and ranked by count`() {
        val onlyOne = entry(1, studios = listOf(studioB))
        val twoA = entry(2, studios = listOf(studioA))
        val threeA = entry(3, studios = listOf(studioA))
        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            listOf(onlyOne, twoA, threeA),
        )
        assertEquals(1, result.topStudios.size)
        assertEquals("Studio A", result.topStudios.first().studio.name)
        assertEquals(2, result.topStudios.first().entriesCount)
    }

    @Test
    fun `most liked studio is ranked by average score`() {
        val lowScores = listOf(
            entry(1, studios = listOf(studioA), score = 5.0),
            entry(2, studios = listOf(studioA), score = 6.0),
        )
        val highScores = listOf(
            entry(3, studios = listOf(studioB), score = 9.0),
            entry(4, studios = listOf(studioB), score = 10.0),
        )
        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            lowScores + highScores,
        )
        assertEquals("Studio B", result.topScoredStudios.first().studio.name)
        assertEquals(9.5, result.topScoredStudios.first().userAverageScore, 0.001)
    }

    // ranked badges

    @Test
    fun `truck kun badge tiers escalate with isekai count`() {
        fun isekai(id: Int) = entry(id, genres = listOf("Isekai"))

        val none = WrappedAlgorithm.build(WrappedPeriod.Year(2025), listOf(entry(1)))
        assertTrue(none.badges.none { it.id == "truck_kun" })

        val bronze = WrappedAlgorithm.build(WrappedPeriod.Year(2025), List(3) { isekai(it + 1) })
        assertEquals(WrappedBadgeTier.BRONZE, bronze.badges.first { it.id == "truck_kun" }.tier)
        assertEquals(3, bronze.badges.first { it.id == "truck_kun" }.metric)

        val silver = WrappedAlgorithm.build(WrappedPeriod.Year(2025), List(10) { isekai(it + 1) })
        assertEquals(WrappedBadgeTier.SILVER, silver.badges.first { it.id == "truck_kun" }.tier)
    }

    @Test
    fun `fine tuner counts oddly precise scores`() {
        val precise = listOf(
            entry(1, score = 8.85),
            entry(2, score = 7.3),
            entry(3, score = 6.7),
        )
        val round = listOf(entry(4, score = 8.0), entry(5, score = 7.5))
        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), precise + round)
        val badge = result.badges.first { it.id == "fine_tuner" }
        assertEquals(WrappedBadgeTier.SILVER, badge.tier)
        assertEquals(3, badge.metric)
    }

    @Test
    fun `earned badge has a featured cover from its pool`() {
        val isekai = List(3) { entry(it + 1, genres = listOf("Isekai")) }
        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), isekai)
        val badge = result.badges.first { it.id == "truck_kun" }
        assertNotNull(badge.feature)
        assertTrue("Isekai" in badge.feature!!.genres)
    }

    // titles

    @Test
    fun `trash enjoyer granted when 70 percent of watched media is low rated`() {
        val trash = List(7) { entry(it + 1, weightedScore = 50) }
        val acclaimed = List(3) { entry(it + 10, weightedScore = 95) }
        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), trash + acclaimed)
        val title = result.badges.first { it.id == "trash_enjoyer" }
        assertEquals(null, title.tier)
        assertEquals(70, title.metric)
    }

    @Test
    fun `michelin granted when 90 percent of watched media is acclaimed`() {
        val acclaimed = List(9) { entry(it + 1, weightedScore = 93) }
        val trash = listOf(entry(10, weightedScore = 40))
        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), acclaimed + trash)
        val title = result.badges.first { it.id == "michelin" }
        assertEquals(90, title.metric)
        assertNotNull(title.feature)
        assertEquals(93, title.feature!!.weightedScore)
    }

    @Test
    fun `titles require the minimum sample size`() {
        val trash = List(3) { entry(it + 1, weightedScore = 50) }
        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), trash)
        assertFalse(result.badges.any { it.id == "trash_enjoyer" })
    }

    @Test
    fun `mixed taste earns neither title`() {
        val trash = List(4) { entry(it + 1, weightedScore = 50) }
        val mid = List(6) { entry(it + 10, weightedScore = 75) }
        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), trash + mid)
        assertFalse(result.badges.any { it.id == "trash_enjoyer" })
        assertFalse(result.badges.any { it.id == "michelin" })
    }
}