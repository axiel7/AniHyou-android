package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.media.AnimeSeason
import com.axiel7.anihyou.core.model.media.CountryOfOrigin
import com.axiel7.anihyou.core.model.stats.wrapped.content.WrappedObscurityThreshold
import com.axiel7.anihyou.core.model.stats.wrapped.content.WrappedThreshold
import com.axiel7.anihyou.core.model.stats.wrapped.content.WrappedThresholds
import com.axiel7.anihyou.core.model.stats.wrapped.content.WrappedTitleThreshold
import com.axiel7.anihyou.core.model.stats.wrapped.content.defaultWrappedTitles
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
        format: MediaFormat? = null,
        listStatus: MediaListStatus = MediaListStatus.COMPLETED,
        genres: List<String> = emptyList(),
        tags: List<WrappedTag> = emptyList(),
        studios: List<WrappedStudio> = emptyList(),
        countryOfOrigin: CountryOfOrigin? = CountryOfOrigin.JAPAN,
        weightedScore: Int? = 70,
        progress: Int? = 12,
        episodes: Int? = null,
        durationPerEpisode: Int? = 24,
        repeat: Int = 0,
        score: Double = 0.0,
        scoreFormat: ScoreFormat? = null,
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
        format = format,
        listStatus = listStatus,
        genres = genres,
        tags = tags,
        studios = studios,
        countryOfOrigin = countryOfOrigin,
        episodes = episodes ?: progress,
        chapters = null,
        volumes = null,
        durationPerEpisode = durationPerEpisode,
        progress = progress,
        progressVolumes = null,
        repeat = repeat,
        score = score,
        scoreFormat = scoreFormat,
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

    private fun tag(id: Int, name: String, rank: Int = 100) = WrappedTag(id, name, rank)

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

    @Test
    fun `studio loyalty insight uses top studios and consumed entries`() {
        val entries = listOf(
            entry(1, title = "A1", studios = listOf(studioA), score = 7.0),
            entry(2, title = "A2", studios = listOf(studioA), score = 9.0),
            entry(3, title = "B1", studios = listOf(studioB), score = 8.0),
            entry(4, title = "B2", studios = listOf(studioB), score = 6.0),
            entry(
                5,
                studios = listOf(studioA),
                listStatus = MediaListStatus.PLANNING,
                progress = 0,
            ),
        )

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), entries)
        val insight = result.insights.single { it.id == "studio_loyalty" }

        assertEquals("studio_loyalty", insight.id)
        assertEquals("Studio Loyalty", insight.title)
        assertEquals("50% of your consumed titles featured Studio A", insight.description)
        assertEquals("A2", insight.feature?.title)
    }

    @Test
    fun `studio loyalty insight is absent without a qualifying top studio`() {
        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            listOf(
                entry(1, studios = listOf(studioA)),
                entry(2, studios = listOf(studioB)),
            ),
        )

        assertTrue(result.insights.none { it.id == "studio_loyalty" })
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
    fun `fine tuner counts scores outside the format step`() {
        val precise = listOf(
            entry(1, score = 8.85),
            entry(2, score = 7.35),
            entry(3, score = 6.75),
        )
        val onStep = listOf(
            entry(4, score = 8.0),
            entry(5, score = 7.5),
            entry(6, score = 8.3),
        )
        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            precise + onStep,
            scoreFormat = ScoreFormat.POINT_10_DECIMAL,
        )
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
        val measure = customTitle.measure(entries, ScoreFormat.POINT_10)
        assertFalse(measure.enabled)
        assertEquals(
            "100% of your consumed titles with nonzero community scores are rated 50 or lower",
            customTitle.description(BadgeMeasure(count = 100)),
        )
    }

    @Test
    fun `leading ladies excludes ambiguous tags and non anime entries`() {
        val female = tag(1, "Female Protagonist")
        val male = tag(2, "Male Protagonist")
        val entries = listOf(
            entry(1, tags = listOf(female)),
            entry(2, tags = listOf(female)),
            entry(3, tags = listOf(female)),
            entry(4, tags = listOf(male)),
            entry(5, tags = listOf(male)),
            entry(6, tags = listOf(female, male)),
            entry(7, tags = listOf(tag(3, "Ensemble Cast"))),
            entry(8, type = MediaType.MANGA, tags = listOf(female)),
        )

        val title = WrappedAlgorithm.build(WrappedPeriod.Year(2025), entries)
            .badges.single { it.id == "leading_ladies" }

        assertEquals(60, title.metric)
        assertTrue(title.feature?.mediaId in setOf(1, 2, 3))
    }

    @Test
    fun `leading ladies enforces rank sample and percentage thresholds`() {
        val female = tag(1, "Female Protagonist")
        val male = tag(2, "Male Protagonist")
        val lowRank = List(3) {
            entry(it + 1, tags = listOf(female.copy(rank = 49)))
        } + List(2) {
            entry(it + 10, tags = listOf(male))
        }
        val tooFew = List(2) {
            entry(it + 1, tags = listOf(female))
        } + entry(3, tags = listOf(male))
        val belowPercent = List(4) {
            entry(it + 1, tags = listOf(female))
        } + List(3) {
            entry(it + 10, tags = listOf(male))
        }

        assertTrue(WrappedAlgorithm.build(WrappedPeriod.Year(2025), lowRank)
            .badges.none { it.id == "leading_ladies" })
        assertTrue(WrappedAlgorithm.build(WrappedPeriod.Year(2025), tooFew)
            .badges.none { it.id == "leading_ladies" })
        assertTrue(WrappedAlgorithm.build(WrappedPeriod.Year(2025), belowPercent)
            .badges.none { it.id == "leading_ladies" })
    }

    @Test
    fun `ensemble and anti hero titles use anime tag percentages`() {
        val ensemble = tag(1, "Ensemble Cast")
        val multiple = tag(2, "Multiple Protagonists")
        val antiHero = tag(3, "Anti-Hero Protagonist")
        val drama = tag(4, "Drama")
        val ensembleEntries = listOf(
            entry(1, tags = listOf(ensemble)),
            entry(2, tags = listOf(multiple)),
            entry(3, tags = listOf(drama)),
            entry(4, tags = listOf(drama)),
            entry(5, tags = listOf(drama)),
        ) + List(5) {
            entry(it + 10, type = MediaType.MANGA, tags = listOf(ensemble))
        }
        val antiHeroEntries = List(2) {
            entry(it + 1, tags = listOf(antiHero))
        } + List(3) {
            entry(it + 10, tags = listOf(drama))
        } + List(5) {
            entry(it + 20, type = MediaType.MANGA, tags = listOf(antiHero))
        }

        val ensembleResult = WrappedAlgorithm.build(WrappedPeriod.Year(2025), ensembleEntries)
        val antiHeroResult = WrappedAlgorithm.build(WrappedPeriod.Year(2025), antiHeroEntries)

        assertEquals(40, ensembleResult.badges.single { it.id == "ensemble_era" }.metric)
        assertEquals(40, antiHeroResult.badges.single { it.id == "anti_hero_era" }.metric)
    }

    @Test
    fun `tag titles enforce rank sample and percentage thresholds`() {
        val ensemble = tag(1, "Ensemble Cast")
        val drama = tag(2, "Drama")
        val tooFew = List(4) { entry(it + 1, tags = listOf(ensemble)) }
        val lowRank = List(5) {
            entry(it + 1, tags = listOf(ensemble.copy(rank = 49)))
        }
        val belowPercent = listOf(entry(1, tags = listOf(ensemble))) + List(4) {
            entry(it + 10, tags = listOf(drama))
        }

        assertTrue(WrappedAlgorithm.build(WrappedPeriod.Year(2025), tooFew)
            .badges.none { it.id == "ensemble_era" })
        assertTrue(WrappedAlgorithm.build(WrappedPeriod.Year(2025), lowRank)
            .badges.none { it.id == "ensemble_era" })
        assertTrue(WrappedAlgorithm.build(WrappedPeriod.Year(2025), belowPercent)
            .badges.none { it.id == "ensemble_era" })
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

    @Test
    fun `hottest takes uses deterministic tie breaks`() {
        val entries = listOf(
            entry(1, title = "Zulu", score = 9.0, weightedScore = 50),
            entry(2, title = "Alpha", score = 9.0, weightedScore = 50),
            entry(3, title = "Zulu", score = 4.0, weightedScore = 85),
            entry(4, title = "Alpha", score = 4.0, weightedScore = 85),
        )

        val result = calculateHottestTakes(entries, ScoreFormat.POINT_10)

        assertEquals(listOf(2, 1), result.hottestTakesUnderrated.map { it.media.mediaId })
        assertEquals(listOf(4, 3), result.hottestTakesOverrated.map { it.media.mediaId })
    }

    //obscurity
    @Test
    fun `obscurity uses absolute popularity bands`() {
        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            listOf(
                entry(1, popularity = 1_000),
                entry(2, popularity = 5_000),
                entry(3, popularity = 10_000),
                entry(4, popularity = 25_000),
                entry(5, popularity = 100_000),
            )
        )

        fun ids(bucket: ObscurityBucket) = result.obscurity.buckets
            .first { it.bucket == bucket }
            .entries
            .map { it.mediaId }

        assertEquals(5, result.obscurity.sampleSize)
        assertEquals(2, result.obscurity.underCount)
        assertEquals(40.0, result.obscurity.underPercent, 0.001)

        assertEquals(listOf(5), ids(ObscurityBucket.MAINSTREAM))
        assertEquals(listOf(4), ids(ObscurityBucket.NICHE))
        assertEquals(listOf(3), ids(ObscurityBucket.OBSCURE))
        assertEquals(listOf(1, 2), ids(ObscurityBucket.YOU_WATCHED_WHAT))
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
        assertEquals(1, result.obscurity.underCount)
        assertEquals(50.0, result.obscurity.underPercent, 0.001)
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
    fun `duplicate media ids are counted once`() {
        val outOfPeriod = entry(
            1,
            title = "Out of period",
            score = 10.0,
            completedAt = LocalDate.of(2024, 6, 15),
        )
        val first = entry(1, title = "First", score = 8.0)
        val duplicate = entry(1, title = "Duplicate", score = 9.0, progress = 24)

        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            listOf(outOfPeriod, first, duplicate),
        )

        assertEquals(1, result.totals.entriesCount)
        assertEquals("First", result.topRated.single().title)
    }

    @Test
    fun `score format is inferred from entries`() {
        val entries = listOf(
            entry(1, score = 4.0, weightedScore = 50),
        ) + List(4) {
            entry(
                it + 2,
                score = 4.0,
                scoreFormat = ScoreFormat.POINT_5,
                weightedScore = 50,
            )
        }

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), entries)
        val hottestTake = result.hottestTakesUnderrated.first()
        val connoisseur = result.badges.first { it.id == "connoisseur" }

        assertEquals(30.0, hottestTake.difference, 0.001)
        assertEquals(80, connoisseur.metric)
    }

    @Test
    fun `explicit score format overrides entry formats`() {
        val entries = List(5) {
            entry(
                it + 1,
                score = 4.0,
                scoreFormat = ScoreFormat.POINT_10,
                weightedScore = 50,
            )
        }

        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            entries,
            scoreFormat = ScoreFormat.POINT_5,
        )

        assertEquals(30.0, result.hottestTakesUnderrated.first().difference, 0.001)
        assertEquals(80, result.badges.first { it.id == "connoisseur" }.metric)
    }

    @Test
    fun `unknown score format does not produce connoisseur`() {
        val entries = List(5) {
            entry(it + 1, score = 8.0, scoreFormat = ScoreFormat.UNKNOWN__)
        }

        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            entries,
            thresholds = WrappedThresholds(
                connoisseur = WrappedThreshold(0, 0, 0, 0, 0),
            ),
        )

        assertTrue(result.badges.none { it.id == "connoisseur" })
    }

    @Test
    fun `non consumed entries are excluded from watched calculations`() {
        val planning = List(5) {
            entry(
                it + 1,
                type = MediaType.MANGA,
                format = MediaFormat.ONA,
                listStatus = MediaListStatus.PLANNING,
                genres = listOf("Isekai"),
                studios = listOf(studioA),
                countryOfOrigin = CountryOfOrigin.SOUTH_KOREA,
                weightedScore = 50,
                progress = 0,
                score = 9.0,
                popularity = 1_000,
            )
        }
        val consumed = List(5) {
            entry(
                it + 10,
                format = MediaFormat.TV,
                genres = listOf("Drama"),
                studios = listOf(studioB),
                weightedScore = 90,
                score = 8.0,
                popularity = 50_000,
            )
        }

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), planning + consumed)

        assertEquals(10, result.totals.entriesCount)
        assertEquals(5, result.totals.planningCount)
        assertEquals(listOf("Drama"), result.topGenres.map { it.name })
        assertEquals(listOf("TV"), result.topFormats.map { it.name })
        assertEquals(listOf("Japan"), result.topCountries.map { it.name })
        assertEquals(listOf(studioB), result.topStudios.map { it.studio })
        assertEquals(listOf(studioB), result.topScoredStudios.map { it.studio })
        assertTrue(result.topRated.all { it.mediaId >= 10 })
        assertTrue(result.hottestTakesUnderrated.isEmpty())
        assertEquals(5, result.obscurity.sampleSize)
        assertTrue(result.badges.none { it.id == "truck_kun" })
        assertTrue(result.badges.none { it.id == "manhwa_addict" })
    }

    @Test
    fun `titles exclude zero community scores and non consumed entries`() {
        val zeroScores = List(5) { entry(it + 1, weightedScore = 0) }
        val zeroResult = WrappedAlgorithm.build(WrappedPeriod.Year(2025), zeroScores)
        assertTrue(zeroResult.badges.none { it.id == "trash_enjoyer" })

        val planning = List(5) {
            entry(
                it + 1,
                listStatus = MediaListStatus.PLANNING,
                progress = 0,
                weightedScore = 50,
            )
        }
        val planningResult = WrappedAlgorithm.build(WrappedPeriod.Year(2025), planning)
        assertTrue(planningResult.badges.none { it.id == "trash_enjoyer" })

        val consumed = List(5) { entry(it + 1, weightedScore = 50) }
        val consumedResult = WrappedAlgorithm.build(WrappedPeriod.Year(2025), consumed)
        val title = consumedResult.badges.first { it.id == "trash_enjoyer" }
        assertEquals(100, title.metric)
        assertEquals(
            "100% of your consumed titles with nonzero community scores are rated 60 or lower",
            title.description,
        )
    }

    @Test
    fun `scored studios require two scores and count only scored entries`() {
        val entries = listOf(
            entry(1, studios = listOf(studioA), score = 10.0),
            entry(2, studios = listOf(studioB), score = 5.0),
            entry(3, studios = listOf(studioB), score = 6.0),
            entry(4, studios = listOf(studioB), score = 0.0),
        )

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), entries)
        val studio = result.topScoredStudios.single()

        assertEquals(studioB, studio.studio)
        assertEquals(2, studio.entriesCount)
        assertEquals(5.5, studio.userAverageScore, 0.001)
    }

    @Test
    fun `country names are formatted without underscores`() {
        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            listOf(entry(1, countryOfOrigin = CountryOfOrigin.SOUTH_KOREA)),
        )

        assertEquals("South Korea", result.topCountries.single().name)
    }

    @Test
    fun `episode length falls back to base progress without repeats`() {
        val entry = entry(1, progress = 37).copy(episodes = null, repeat = 2)

        assertEquals(37, entry.episodeLength)
    }

    @Test
    fun `longest completed uses media episodes and features the winner`() {
        val rewatched = entry(
            1,
            title = "Rewatched",
            progress = 24,
            episodes = 24,
            repeat = 1,
            score = 10.0,
        )
        val longest = entry(
            2,
            title = "Longest",
            progress = 12,
            episodes = 100,
            score = 1.0,
        )
        val manga = entry(3, type = MediaType.MANGA, progress = 500)
        val zeroProgress = entry(4, progress = 0, episodes = 200)

        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            listOf(rewatched, longest, manga, zeroProgress),
        )
        val badge = result.badges.first { it.id == "marathoner" }

        assertEquals(listOf(2, 1), result.longestCompleted.map { it.mediaId })
        assertEquals(100, badge.metric)
        assertEquals(2, badge.feature?.mediaId)
        assertEquals("Longest completed series: 100 episodes", badge.description)
    }

    @Test
    fun `completionist excludes zero progress entries`() {
        val consumed = List(5) { entry(it + 1) }
        val zeroProgress = entry(6, progress = 0)

        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            consumed + zeroProgress,
        )
        val badge = result.badges.first { it.id == "completionist" }

        assertEquals(5, badge.metric)
    }

    @Test
    fun `rewatcher badge counts anime episodes only`() {
        val anime = entry(1, progress = 12, repeat = 2)
        val manga = entry(2, type = MediaType.MANGA, progress = 100, repeat = 2)

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), listOf(anime, manga))
        val badge = result.badges.first { it.id == "rewatcher" }

        assertEquals(24, badge.metric)
    }

    @Test
    fun `manhwa badge requires consumed manga`() {
        val entries = listOf(
            entry(1, type = MediaType.MANGA, countryOfOrigin = CountryOfOrigin.SOUTH_KOREA),
            entry(2, type = MediaType.ANIME, countryOfOrigin = CountryOfOrigin.SOUTH_KOREA),
            entry(
                3,
                type = MediaType.MANGA,
                listStatus = MediaListStatus.PLANNING,
                progress = 0,
                countryOfOrigin = CountryOfOrigin.SOUTH_KOREA,
            ),
        )

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), entries)
        val badge = result.badges.first { it.id == "manhwa_addict" }

        assertEquals(1, badge.metric)
        assertEquals(1, badge.feature?.mediaId)
    }

    @Test
    fun `obscurity thresholds are configurable`() {
        val thresholds = WrappedThresholds(
            obscurity = WrappedObscurityThreshold(1_000, 500, 100, 500),
        )
        val entries = listOf(
            entry(1, popularity = 1_000),
            entry(2, popularity = 500),
            entry(3, popularity = 100),
            entry(4, popularity = 99),
        )

        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            entries,
            thresholds = thresholds,
        )

        fun ids(bucket: ObscurityBucket) = result.obscurity.buckets
            .first { it.bucket == bucket }
            .entries
            .map { it.mediaId }

        assertEquals(listOf(1), ids(ObscurityBucket.MAINSTREAM))
        assertEquals(listOf(2), ids(ObscurityBucket.NICHE))
        assertEquals(listOf(3), ids(ObscurityBucket.OBSCURE))
        assertEquals(listOf(4), ids(ObscurityBucket.YOU_WATCHED_WHAT))
        assertEquals(2, result.obscurity.underCount)
        assertEquals(50.0, result.obscurity.underPercent, 0.001)
    }

    @Test
    fun `top rated ties do not use consumption units`() {
        val longer = entry(1, title = "Zulu", progress = 100, score = 8.0)
        val shorter = entry(2, title = "Alpha", progress = 1, score = 8.0)

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), listOf(longer, shorter))

        assertEquals(listOf(2, 1), result.topRated.map { it.mediaId })
    }

    @Test
    fun `fine tuner accepts half steps on the five point scale`() {
        val entries = listOf(
            entry(1, score = 7.5),
            entry(2, score = 7.3),
        )

        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            entries,
            scoreFormat = ScoreFormat.POINT_5,
        )
        val badge = result.badges.first { it.id == "fine_tuner" }

        assertEquals(1, badge.metric)
        assertEquals(2, badge.feature?.mediaId)
    }

    @Test
    fun `couch potato features the largest time investment`() {
        val shorter = entry(1, progress = 24, durationPerEpisode = 24, score = 10.0)
        val longer = entry(2, progress = 48, durationPerEpisode = 24, score = 1.0)

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), listOf(shorter, longer))
        val badge = result.badges.first { it.id == "couch_potato" }

        assertEquals(1, badge.metric)
        assertEquals(2, badge.feature?.mediaId)
    }

    @Test
    fun `rewatcher features the most rewatched episodes`() {
        val less = entry(1, progress = 12, repeat = 1, score = 10.0)
        val more = entry(2, progress = 12, repeat = 2, score = 1.0)

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), listOf(less, more))
        val badge = result.badges.first { it.id == "rewatcher" }

        assertEquals(36, badge.metric)
        assertEquals(2, badge.feature?.mediaId)
    }

    @Test
    fun `connoisseur features the score closest to the average`() {
        val entries = List(3) { entry(it + 1, score = (it + 8).toDouble()) }

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), entries)
        val badge = result.badges.first { it.id == "connoisseur" }

        assertEquals(90, badge.metric)
        assertEquals(2, badge.feature?.mediaId)
    }

    @Test
    fun `fine tuner features the largest off step distance`() {
        val entries = listOf(
            entry(1, score = 8.81),
            entry(2, score = 7.35),
        )

        val result = WrappedAlgorithm.build(
            WrappedPeriod.Year(2025),
            entries,
            scoreFormat = ScoreFormat.POINT_10_DECIMAL,
        )
        val badge = result.badges.first { it.id == "fine_tuner" }

        assertEquals(2, badge.metric)
        assertEquals(2, badge.feature?.mediaId)
    }

    @Test
    fun `backlog watcher features the oldest finished anime`() {
        val entries = List(5) { index ->
            val year = 2020 + index
            recencyEntry(
                mediaId = index + 1,
                startedAt = LocalDate.of(2025, 6, 1),
                mediaStartDate = LocalDate.of(year, 1, 1),
                mediaEndDate = LocalDate.of(year, 3, 31),
            ).copy(score = index.toDouble())
        }

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), entries)
        val badge = result.badges.first { it.id == "backlog_watcher" }

        assertEquals(100, badge.metric)
        assertEquals(1, badge.feature?.mediaId)
    }

    @Test
    fun `keeping up features the most recent current watch`() {
        val entries = List(5) { index ->
            recencyEntry(
                mediaId = index + 1,
                startedAt = LocalDate.of(2025, 2, 1),
                completedAt = LocalDate.of(2025, 5, index + 1),
            ).copy(score = (5 - index).toDouble())
        }

        val result = WrappedAlgorithm.build(WrappedPeriod.Year(2025), entries)
        val badge = result.badges.first { it.id == "keeping_up_with_the_times" }

        assertEquals(100, badge.metric)
        assertEquals(5, badge.feature?.mediaId)
    }

    @Test
    fun `titles feature the matching community score extreme`() {
        val trashEntries = List(10) { index ->
            entry(index + 1, weightedScore = if (index < 7) 50 + index else 90)
        }
        val trashResult = WrappedAlgorithm.build(WrappedPeriod.Year(2025), trashEntries)
        val trash = trashResult.badges.first { it.id == "trash_enjoyer" }

        assertEquals(70, trash.metric)
        assertEquals(1, trash.feature?.mediaId)

        val michelinEntries = List(10) { index ->
            entry(index + 1, weightedScore = if (index < 7) 90 + index else 50)
        }
        val michelinResult = WrappedAlgorithm.build(WrappedPeriod.Year(2025), michelinEntries)
        val michelin = michelinResult.badges.first { it.id == "michelin" }

        assertEquals(70, michelin.metric)
        assertEquals(7, michelin.feature?.mediaId)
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