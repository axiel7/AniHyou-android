package com.axiel7.anihyou.core.model.stats.wrapped

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import com.apollographql.apollo.network.okHttpClient
import com.axiel7.anihyou.core.model.media.AnimeSeason
import com.axiel7.anihyou.core.network.UserBasicInfoQuery
import com.axiel7.anihyou.core.network.UserWrappedMediaListQuery
import com.axiel7.anihyou.core.network.type.MediaListSort
import com.axiel7.anihyou.core.network.type.MediaSeason
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.ScoreFormat
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * ./gradlew :core:model:testDebugUnitTest --tests "*.WrappedIntegrationTest" \
 *   -Dwrapped.userId=12345 -Dwrapped.year=2026 -Dwrapped.season=1
 *
 * wrapped.userId: AniList id, or a username
 * wrapped.year:   default = last year
 * wrapped.season: optional 1-4 (1=winter ... 4=fall); omit for the yearly wrapped
 */
class WrappedIntegrationTest {

    @Test
    fun `build wrapped from a public profile`() = runBlocking {
        val year = System.getProperty("wrapped.year")?.toIntOrNull()
            ?: LocalDate.now().year
        val scoreFormat = System.getProperty("wrapped.scoreFormat")?.let { value ->
            ScoreFormat.entries.firstOrNull { it.name == value || it.rawValue == value }
                ?: error("Unknown wrapped.scoreFormat: $value")
        }

        // 1=winter, 2=spring, 3=summer, 4=fall; unset = whole year
        val seasonNumber = System.getProperty("wrapped.season")?.toIntOrNull()
        val period: WrappedPeriod = seasonNumber?.let { n ->
            val season = when (n) {
                1 -> MediaSeason.WINTER
                2 -> MediaSeason.SPRING
                3 -> MediaSeason.SUMMER
                4 -> MediaSeason.FALL
                else -> error("wrapped.season must be 1-4 (1=winter, 4=fall)")
            }
            WrappedPeriod.Season(AnimeSeason(year, season))
        } ?: WrappedPeriod.Year(year)

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("Referer", "https://anilist.co/")
                        .build()
                )
            }
            .build()

        val client = ApolloClient.Builder()
            .serverUrl("https://graphql.anilist.co")
            .okHttpClient(okHttpClient)
            .build()

        try {
            val userIdProperty = System.getProperty("wrapped.userId") ?: "x8laye4rtest"
            val userId = userIdProperty.toIntOrNull()
                ?: client.query(
                    UserBasicInfoQuery(userId = Optional.absent(), name = Optional.present(userIdProperty))
                ).execute().data?.User?.userInfo?.id
                ?: error("User not found: $userIdProperty")

            val mediaTypes =
                if (period is WrappedPeriod.Season) listOf(MediaType.ANIME)
                else listOf(MediaType.ANIME, MediaType.MANGA)

            val entries = mutableListOf<WrappedEntry>()
            for (mediaType in mediaTypes) {
                var chunk = 1
                while (true) {
                    val response = client.query(
                        UserWrappedMediaListQuery(
                            userId = Optional.present(userId),
                            type = Optional.present(mediaType),
                            sort = Optional.present(listOf(MediaListSort.UPDATED_TIME_DESC)),
                            chunk = Optional.present(chunk),
                            perChunk = Optional.present(500),
                        )
                    ).execute()

                    val collection = response.data?.MediaListCollection
                        ?: error("No data for ${mediaType.rawValue} chunk $chunk: ${response.errors}")

                    entries += collection.lists.orEmpty()
                        .filterNotNull()
                        .filterNot { it.isCustomList == true }
                        .flatMap { list -> list.entries.orEmpty().filterNotNull() }
                        .mapNotNull { it.wrappedMediaListEntry.toWrappedEntry() }

                    if (collection.hasNextChunk != true) break
                    chunk++
                }
            }

            assertTrue("Profile has no list entries at all", entries.isNotEmpty())

            val wrapped = WrappedAlgorithm.build(period, entries, scoreFormat = scoreFormat)

            assertEquals(
                "entriesCount != in-period entries",
                entries.filter { period.contains(it.watchDate) }.distinctBy { it.mediaId }.count(),
                wrapped.totals.entriesCount,
            )
            assertTrue("period label empty", wrapped.periodLabel.isNotEmpty())

            fun line() = println("─".repeat(52))
            fun h1(s: String) = println("\n┌${"─".repeat(50)}┐\n│${s.padEnd(50)}│\n└${"─".repeat(50)}┘")

            h1("  ANIHYOU WRAPPED ${wrapped.periodLabel}  —  $userIdProperty")
            line()
            println("  Entries          ${wrapped.totals.entriesCount}")
            println("  Completed        ${wrapped.totals.completedCount}")
            println("  Dropped          ${wrapped.totals.droppedCount}")
            println("  In progress      ${wrapped.totals.inProgressCount}")
            println("  Planning         ${wrapped.totals.planningCount}")
            line()
            println("  Episodes watched ${wrapped.totals.episodesWatched}")
            println("  Chapters read    ${wrapped.totals.chaptersRead}")
            println("  Volumes read     ${wrapped.totals.volumesRead}")
            println("  Time on anime    ${wrapped.totals.minutesWatched / 60}h (${wrapped.totals.minutesWatched / 1440} days)")
            println("  Rewatched eps    ${wrapped.totals.rewatchedUnits}")
            println("  Mean score       ${"%.2f".format(wrapped.totals.meanScore)} (${wrapped.totals.scoredCount} scored)")
            line()

            if (wrapped.topGenres.isNotEmpty()) {
                println("  TOP GENRES")
                wrapped.topGenres.forEachIndexed { i, g -> println("  ${i + 1}. ${g.name.padEnd(16)} ${g.count}") }
                line()
            }
            if (wrapped.topStudios.isNotEmpty()) {
                println("  TOP STUDIOS")
                wrapped.topStudios.forEachIndexed { i, s -> println("  ${i + 1}. ${s.studio.name.padEnd(24)} ${s.entriesCount} entries") }
                line()
            }
            if (wrapped.topScoredStudios.isNotEmpty()) {
                println("  MOST LIKED STUDIOS")
                wrapped.topScoredStudios.forEachIndexed { i, s -> println("  ${i + 1}. ${s.studio.name.padEnd(24)} avg ${"%.2f".format(s.userAverageScore)}") }
                line()
            }
            if (wrapped.topFormats.isNotEmpty()) {
                println("  TOP FORMATS")
                println("  " + wrapped.topFormats.joinToString("  ") { "${it.name}(${it.count})" })
                line()
            }
            if (wrapped.topCountries.isNotEmpty()) {
                println("  TOP COUNTRIES")
                println("  " + wrapped.topCountries.joinToString("  ") { "${it.name}(${it.count})" })
                line()
            }
            fun printTop(label: String, list: List<WrappedEntry>, value: (WrappedEntry) -> String) {
                if (list.isEmpty()) return
                println("  $label")
                list.forEachIndexed { i, e ->
                    val feat = listOfNotNull(
                        e.coverColor?.let { "◈" },
                    ).joinToString("")
                    println("  ${i + 1}. ${(e.title ?: "?").padEnd(38).take(38)} ${value(e)} $feat")
                }
                line()
            }
            printTop("TOP RATED", wrapped.topRated) { "${it.score}" }
            printTop("MOST REWATCHED", wrapped.mostRewatched) { "x${it.repeat}" }
            printTop("LONGEST COMPLETED", wrapped.longestCompleted) { "${it.episodeLength} eps" }

            println("  OBSCURITY")
            if (wrapped.obscurity.sampleSize == 0) {
                println("  NO POPULARITY DATA")
            } else {
                println(
                    "  Under 10k popularity: ${wrapped.obscurity.underCount}/${wrapped.obscurity.sampleSize} " +
                            "(${"%.1f".format(wrapped.obscurity.underPercent)}%)"
                )
                wrapped.obscurity.buckets.forEach { stat ->
                    println(
                        "  ${stat.bucket.label.padEnd(20)} ${stat.count} entries " +
                                "(${"%.1f".format(stat.percent)}%)"
                    )
                }
            }
            line()

            println("  RECENCY")
            if (wrapped.recencySampleSize == 0) {
                println("  NO CLASSIFIABLE ANIME")
            } else {
                println("  Known anime    ${wrapped.recencySampleSize}")
                println("  Current        ${"%.1f".format(wrapped.currentFraction)}%")
                println("  Backlog        ${"%.1f".format(wrapped.backlogFraction)}%")
            }
            line()

            // if ScoreFormat is POINT_3 it outputs empty lists because it's too inaccurate
            fun printHottestTakes(label: String, takes: List<HottestTakesStat>) {
                println("  $label")
                if (takes.isEmpty()) {
                    println("  NONE")
                } else {
                    takes.forEachIndexed { i, take ->
                        val sign = if (take.difference >= 0) "+" else ""
                        println(
                            "  ${i + 1}. ${(take.media.title ?: "?").padEnd(38).take(38)} " +
                                    "$sign${"%.1f".format(take.difference)}% — ${take.tier.label}"
                        )
                    }
                }
                line()
            }
            printHottestTakes("HOTTEST TAKES OVERRATED", wrapped.hottestTakesOverrated)
            printHottestTakes("HOTTEST TAKES UNDERRATED", wrapped.hottestTakesUnderrated)


            h1("  INSIGHTS")
            wrapped.insights.forEach { insight ->
                val feature = insight.feature?.let { " — feat: ${it.title}" } ?: ""
                println("  ${insight.title.padEnd(28)} ${insight.description}$feature")
            }
            if (wrapped.insights.isEmpty()) println("  (none)")
            println()

            h1("  BADGES & TITLES")
            wrapped.badges.forEach { b ->
                val kind = b.tier?.let { tier ->
                    when (tier) {
                        WrappedBadgeTier.BRONZE -> "🥉 BRONZE"
                        WrappedBadgeTier.SILVER -> "🥈 SILVER"
                        WrappedBadgeTier.GOLD -> "🥇 GOLD"
                        WrappedBadgeTier.PLATINUM -> "💠 PLATINUM"
                        WrappedBadgeTier.DIAMOND -> "💎 DIAMOND"
                    }
                } ?: "★ TITLE"
                val feat = b.feature?.let { " — feat: ${it.title}" } ?: ""
                println("  $kind  ${b.title.padEnd(28)} ${b.description}$feat")
            }
            if (wrapped.badges.isEmpty()) println("  (none — not enough activity in $year)")
            println()
        } finally {
            client.close()
        }
    }
}