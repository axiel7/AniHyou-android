package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.media.AnimeSeason
import com.axiel7.anihyou.core.model.media.CountryOfOrigin
import com.axiel7.anihyou.core.network.type.MediaFormat
import com.axiel7.anihyou.core.network.type.MediaListStatus
import com.axiel7.anihyou.core.network.type.MediaSeason
import com.axiel7.anihyou.core.network.type.MediaStatus
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.ScoreFormat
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
        startedAt: LocalDate? = null,
        completedAt: LocalDate? = LocalDate.of(2025, 6, 15),
        popularity: Int? = null,
        mediaStatus: MediaStatus? = null,
        mediaStartDate: LocalDate? = null,
        mediaEndDate: LocalDate? = null,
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
        startedAt = startedAt,
        completedAt = completedAt,
        updatedAtEpoch = 0L,
        weightedScore = weightedScore,
        popularity = popularity,
        mediaStatus = mediaStatus,
        mediaStartDate = mediaStartDate,
        mediaEndDate = mediaEndDate,
    )

    private val studioA = WrappedStudio(1, "Studio A", isAnimationStudio = true)
    private val studioB = WrappedStudio(2, "Studio B", isAnimationStudio = true)

    private fun recencyEntry(
        mediaId: Int = 0,
        startedAt: LocalDate? = null,
        completedAt: LocalDate? = LocalDate.of(2025, 6, 15),
        mediaStartDate: LocalDate? = LocalDate.of(2025, 1, 1),
        mediaEndDate: LocalDate? = LocalDate.of(2025, 3, 31),
        mediaStatus: MediaStatus? = MediaStatus.FINISHED,
        type: MediaType = MediaType.ANIME,
    ) = entry(
        mediaId = mediaId,
        type = type,
        startedAt = startedAt,
        completedAt = completedAt,
        mediaStatus = mediaStatus,
        mediaStartDate = mediaStartDate,
        mediaEndDate = mediaEndDate,
    )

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

    @Test
    fun `custom thresholds override badge and title defaults`() {
        val entries = List(5) {
            entry(it + 1, genres = listOf("Isekai"), weightedScore = 50)
        }
        val defaultResult = WrappedAlgorithm.build(WrappedPeriod.Year(2025), entries)
        assertTrue(defaultResult.badges.any { it.id == "truck_kun" })
        assertTrue(defaultResult.badges.any { it.id == "trash_enjoyer" })

        val thresholds = WrappedThresholds(
            truckKun = WrappedThreshold(6, 10, 25, 50, 100),
            trashEnjoyer = WrappedTitleThreshold(0, 50, 6, 70),
        )
        val customResult = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            entries,
            thresholds = thresholds,
        )
        val customTitle = defaultWrappedTitles(thresholds).first()

        assertFalse(customResult.badges.any { it.id == "truck_kun" })
        assertFalse(customResult.badges.any { it.id == "trash_enjoyer" })
        assertEquals(6, customTitle.minSample)
        assertEquals(
            "100% of what you watched scores 50 or lower",
            customTitle.description(100, customTitle.range),
        )
    }

    // hottest takes

    private fun calculateHottestTakes(
        entries: List<WrappedEntry>,
        scoreFormat: ScoreFormat = ScoreFormat.POINT_10,
    ): WrappedResult {
        val builder = WrappedResultBuilder(WrappedPeriod.Year(2025))
        HottestTakesCalculator(scoreFormat).calculate(entries, builder)
        return builder.build()
    }

    @Test
    fun `hottest takes normalizes every supported score format against weighted score`() {
        val cases = listOf(
            Triple(ScoreFormat.POINT_100, 80.0, 40.0),
            Triple(ScoreFormat.POINT_10, 8.0, 4.0),
            Triple(ScoreFormat.POINT_10_DECIMAL, 8.0, 4.0),
            Triple(ScoreFormat.POINT_5, 4.0, 2.0),
        )

        for ([format, underratedScore, overratedScore] in cases) {
            val underrated = entry(1, score = underratedScore, weightedScore = 50)
            val overrated = entry(2, score = overratedScore, weightedScore = 85)
            val result = calculateHottestTakes(listOf(underrated, overrated), format)

            assertEquals("$format underrated ids", listOf(1), result.hottestTakesUnderrated.map { it.media.mediaId })
            assertEquals("$format underrated difference", 30.0, result.hottestTakesUnderrated.first().difference, 0.001)
            assertEquals("$format overrated ids", listOf(2), result.hottestTakesOverrated.map { it.media.mediaId })
            assertEquals("$format overrated difference", -45.0, result.hottestTakesOverrated.first().difference, 0.001)
        }
    }

    @Test
    fun `hottest takes uses the fractional part of POINT_10_DECIMAL scores`() {
        val decimalEntry = entry(1, score = 8.5, weightedScore = 50) // 85.0 - 50.0 = +35.0, not truncated to 8
        val result = calculateHottestTakes(listOf(decimalEntry), ScoreFormat.POINT_10_DECIMAL)

        assertEquals(listOf(1), result.hottestTakesUnderrated.map { it.media.mediaId })
        assertEquals(35.0, result.hottestTakesUnderrated.first().difference, 0.001)
        assertTrue(result.hottestTakesOverrated.isEmpty())
    }

    @Test
    fun `hottest takes is empty for POINT_3 and UNKNOWN score formats`() {
        // Even extreme differences are ignored: POINT_3 is too inaccurate, UNKNOWN has no scale.
        val cases = listOf(
            ScoreFormat.POINT_3 to entry(1, score = 3.0, weightedScore = 10),
            ScoreFormat.UNKNOWN__ to entry(1, score = 9.0, weightedScore = 10),
        )
        for ([format, extremeEntry] in cases) {
            val opposite = extremeEntry.copy(mediaId = 2, score = 1.0, weightedScore = 90)
            val result = calculateHottestTakes(listOf(extremeEntry, opposite), format)

            assertTrue("$format underrated empty", result.hottestTakesUnderrated.isEmpty())
            assertTrue("$format overrated empty", result.hottestTakesOverrated.isEmpty())
        }
    }

    @Test
    fun `hottest takes splits positive and negative differences sorted`() {
        val underratedSmall = entry(1, score = 9.0, weightedScore = 60) // 90 - 60 = +30
        val underratedLarge = entry(3, score = 9.0, weightedScore = 50) // 90 - 50 = +40
        val overratedLarge = entry(2, score = 4.0, weightedScore = 85) // 40 - 85 = -45
        val overratedSmall = entry(4, score = 5.0, weightedScore = 80) // 50 - 80 = -30

        val result = calculateHottestTakes(
            listOf(underratedSmall, overratedLarge, underratedLarge, overratedSmall),
            ScoreFormat.POINT_10,
        )

        assertEquals(
            listOf(3, 1),
            result.hottestTakesUnderrated.map { it.media.mediaId },
        )
        assertEquals(40.0, result.hottestTakesUnderrated[0].difference, 0.001)
        assertEquals(30.0, result.hottestTakesUnderrated[1].difference, 0.001)
        assertTrue(result.hottestTakesUnderrated.all { it.difference > 0 })

        assertEquals(
            listOf(2, 4),
            result.hottestTakesOverrated.map { it.media.mediaId },
        )
        assertEquals(-45.0, result.hottestTakesOverrated[0].difference, 0.001)
        assertEquals(-30.0, result.hottestTakesOverrated[1].difference, 0.001)
        assertTrue(result.hottestTakesOverrated.all { it.difference < 0 })
    }

    @Test
    fun `hottest takes ignores unscored entries and null or zero weighted scores`() {
        val unscored = entry(1, score = 0.0, weightedScore = 80)
        val nullWeighted = entry(2, score = 8.0, weightedScore = null)
        val zeroWeighted = entry(3, score = 8.0, weightedScore = 0)
        val valid = entry(4, score = 9.0, weightedScore = 60) // 90 - 60 = +30

        val result = calculateHottestTakes(
            listOf(unscored, nullWeighted, zeroWeighted, valid),
            ScoreFormat.POINT_10,
        )

        assertEquals(listOf(4), result.hottestTakesUnderrated.map { it.media.mediaId })
        assertTrue(result.hottestTakesOverrated.isEmpty())
    }

    //obscurity
    @Test
    fun `obscurity splits distinct popularity values into quartiles`() {
        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            listOf(
                entry(1, popularity = 1_000),
                entry(2, popularity = 5_000),
                entry(3, popularity = 20_000),
                entry(4, popularity = 100_000),
            )
        )

        fun ids(bucket: ObscurityBucket) = result.obscurity.buckets
            .first { it.bucket == bucket }
            .entries
            .map { it.mediaId }

        assertEquals(4, result.obscurity.sampleSize)
        assertEquals(2, result.obscurity.under10kCount)
        assertEquals(50.0, result.obscurity.under10kPercent, 0.001)

        assertEquals(listOf(4), ids(ObscurityBucket.MAINSTREAM))
        assertEquals(listOf(3), ids(ObscurityBucket.NICHE))
        assertEquals(listOf(2), ids(ObscurityBucket.OBSCURE))
        assertEquals(listOf(1), ids(ObscurityBucket.YOU_WATCHED_WHAT))
    }

    @Test
    fun `obscurity ignores missing popularity and uses strict under 10k threshold`() {
        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            listOf(
                entry(1, popularity = null),
                entry(2, popularity = 9_999),
                entry(3, popularity = 10_000),
            )
        )

        assertEquals(2, result.obscurity.sampleSize)
        assertEquals(1, result.obscurity.under10kCount)
        assertEquals(50.0, result.obscurity.under10kPercent, 0.001)
    }

    @Test
    fun `obscurity keeps equal popularity values in the same bucket`() {
        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            List(4) { entry(it + 1, popularity = 5_000) }
        )

        val nonEmptyBuckets = result.obscurity.buckets.filter { it.count > 0 }

        assertEquals(1, nonEmptyBuckets.size)
        assertEquals(4, nonEmptyBuckets.single().count)
        assertEquals(100.0, nonEmptyBuckets.single().percent, 0.001)
    }

    @Test
    fun `recency accepts either user date inside the airing window`() {
        val startedWhileAiring = recencyEntry(
            mediaId = 1,
            startedAt = LocalDate.of(2025, 2, 1),
            completedAt = LocalDate.of(2025, 6, 15),
        )
        val completedDuringGrace = recencyEntry(
            mediaId = 2,
            startedAt = LocalDate.of(2025, 4, 1),
            completedAt = LocalDate.of(2025, 4, 14),
        )

        assertEquals(EntryRecency.CURRENT, entryRecency(startedWhileAiring))
        assertEquals(EntryRecency.CURRENT, entryRecency(completedDuringGrace))
    }

    @Test
    fun `recency marks backlog when every user date is after the grace period`() {
        val backlog = recencyEntry(
            startedAt = LocalDate.of(2025, 6, 1),
            completedAt = LocalDate.of(2025, 6, 15),
        )
        val dayAfterGrace = recencyEntry(
            startedAt = LocalDate.of(2025, 4, 15),
            completedAt = LocalDate.of(2025, 4, 15),
        )

        assertEquals(EntryRecency.BACKLOG, entryRecency(backlog))
        assertEquals(EntryRecency.BACKLOG, entryRecency(dayAfterGrace))
    }

    @Test
    fun `recency rejects inconsistent or unusable dates`() {
        val beforeRelease = recencyEntry(
            startedAt = LocalDate.of(2024, 12, 1),
            completedAt = LocalDate.of(2024, 12, 15),
        )
        val splitAroundWindow = recencyEntry(
            startedAt = LocalDate.of(2024, 12, 1),
            completedAt = LocalDate.of(2025, 6, 15),
        )
        val invalidMediaWindow = recencyEntry(
            mediaStartDate = LocalDate.of(2025, 3, 31),
            mediaEndDate = LocalDate.of(2025, 1, 1),
        )

        assertEquals(EntryRecency.UNKNOWN, entryRecency(beforeRelease))
        assertEquals(EntryRecency.UNKNOWN, entryRecency(splitAroundWindow))
        assertEquals(EntryRecency.UNKNOWN, entryRecency(invalidMediaWindow))
    }

    @Test
    fun `recency handles releasing anime and movies without end dates`() {
        val releasing = recencyEntry(
            startedAt = LocalDate.of(2025, 2, 1),
            mediaStatus = MediaStatus.RELEASING,
            mediaEndDate = null,
        )
        val releasingBeforeStart = recencyEntry(
            startedAt = LocalDate.of(2024, 12, 1),
            completedAt = null,
            mediaStatus = MediaStatus.RELEASING,
            mediaEndDate = null,
        )
        val movieCurrent = recencyEntry(
            completedAt = LocalDate.of(2025, 1, 20),
            mediaStartDate = LocalDate.of(2025, 1, 10),
            mediaEndDate = null,
        ).copy(format = MediaFormat.MOVIE)
        val movieBacklog = recencyEntry(
            completedAt = LocalDate.of(2025, 6, 15),
            mediaStartDate = LocalDate.of(2025, 1, 10),
            mediaEndDate = null,
        ).copy(format = MediaFormat.MOVIE)

        assertEquals(EntryRecency.CURRENT, entryRecency(releasing))
        assertEquals(EntryRecency.UNKNOWN, entryRecency(releasingBeforeStart))
        assertEquals(EntryRecency.CURRENT, entryRecency(movieCurrent))
        assertEquals(EntryRecency.BACKLOG, entryRecency(movieBacklog))
    }

    @Test
    fun `recency excludes manga and missing dates`() {
        val manga = recencyEntry(
            startedAt = LocalDate.of(2025, 2, 1),
            type = MediaType.MANGA,
        )
        val missingMediaEnd = recencyEntry(
            startedAt = LocalDate.of(2025, 2, 1),
            mediaEndDate = null,
        )
        val missingUserDates = recencyEntry(startedAt = null, completedAt = null)

        assertEquals(EntryRecency.UNKNOWN, entryRecency(manga))
        assertEquals(EntryRecency.UNKNOWN, entryRecency(missingMediaEnd))
        assertEquals(EntryRecency.UNKNOWN, entryRecency(missingUserDates))
    }

    @Test
    fun `recency calculator exposes sample size and percentages`() {
        val entries = listOf(
            recencyEntry(1, startedAt = LocalDate.of(2025, 2, 1)),
            recencyEntry(
                2,
                startedAt = LocalDate.of(2025, 4, 1),
                completedAt = LocalDate.of(2025, 4, 10),
            ),
            recencyEntry(3, startedAt = LocalDate.of(2025, 6, 1)),
            recencyEntry(4, type = MediaType.MANGA),
            recencyEntry(5, startedAt = null, completedAt = null),
        )
        val builder = WrappedResultBuilder(WrappedPeriod.Year(2025))

        RecencyCalculator().calculate(entries, builder)
        val result = builder.build()

        assertEquals(3, result.recencySampleSize)
        assertEquals(200.0 / 3.0, result.currentFraction, 0.001)
        assertEquals(100.0 / 3.0, result.backlogFraction, 0.001)
    }

    @Test
    fun `recency badges require five known anime and format percent once`() {
        val fourEntries = List(4) {
            recencyEntry(it + 1, startedAt = LocalDate.of(2025, 2, 1))
        }
        val fourResult = WrappedAlgorithm.build(WrappedPeriod.Year(2025), fourEntries)
        assertTrue(fourResult.badges.none { it.id == "keeping_up_with_the_times" })

        val fiveEntries = List(5) {
            recencyEntry(it + 1, startedAt = LocalDate.of(2025, 2, 1))
        }
        val fiveResult = WrappedAlgorithm.build(WrappedPeriod.Year(2025), fiveEntries)
        val badge = fiveResult.badges.first { it.id == "keeping_up_with_the_times" }

        assertEquals(5, fiveResult.recencySampleSize)
        assertEquals(100.0, fiveResult.currentFraction, 0.001)
        assertEquals(0.0, fiveResult.backlogFraction, 0.001)
        assertEquals(WrappedBadgeTier.DIAMOND, badge.tier)
        assertEquals(100, badge.metric)
        assertEquals(
            "100% of your year was watched while airing or shortly after",
            badge.description,
        )
    }

    @Test
    fun `backlog badge is reachable with five known anime`() {
        val entries = List(5) {
            recencyEntry(it + 1, startedAt = LocalDate.of(2025, 6, 1))
        }

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), entries)
        val badge = result.badges.first { it.id == "backlog_watcher" }

        assertEquals(100, badge.metric)
        assertEquals(WrappedBadgeTier.DIAMOND, badge.tier)
        assertTrue(result.badges.none { it.id == "keeping_up_with_the_times" })
    }

}