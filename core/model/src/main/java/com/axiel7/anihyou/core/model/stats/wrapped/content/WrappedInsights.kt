package com.axiel7.anihyou.core.model.stats.wrapped.content

import com.axiel7.anihyou.core.model.maxValue
import com.axiel7.anihyou.core.model.stats.wrapped.NamedEntries
import com.axiel7.anihyou.core.model.stats.wrapped.ScoredEntry
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedAlignmentClassification
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedBacklogNemesisPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedComfortUnit
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedComfortWatchPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedCommunityAlignmentPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedDropoutDetectivePayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedEntry
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedFormatPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedFormatRebelPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedGenrePayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedGenrePlotTwistPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedGuiltyPleasurePayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedHiddenGemPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedInsightContent
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedInsightContext
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedInsightDef
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedMediaClass
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedMediaLength
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedMediaLengthUnit
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedRatedGenrePayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedRatedTagStatPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedRaterLabel
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedScoreDistributionPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedStudioLoyaltyPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedStudioSoulmatePayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedTagPlotTwistPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedTagStatPayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedTimePayload
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedTimeWellSpentPayload
import com.axiel7.anihyou.core.model.stats.wrapped.compact
import com.axiel7.anihyou.core.model.stats.wrapped.featuredEntry
import com.axiel7.anihyou.core.model.stats.wrapped.featuredScoredEntry
import com.axiel7.anihyou.core.model.stats.wrapped.formatDuration
import com.axiel7.anihyou.core.model.stats.wrapped.formatLabel
import com.axiel7.anihyou.core.model.stats.wrapped.groupByName
import com.axiel7.anihyou.core.model.stats.wrapped.groupStudiosById
import com.axiel7.anihyou.core.model.stats.wrapped.groupTagsById
import com.axiel7.anihyou.core.model.stats.wrapped.mediaClasses
import com.axiel7.anihyou.core.model.stats.wrapped.mediaScope
import com.axiel7.anihyou.core.model.stats.wrapped.payloadDimension
import com.axiel7.anihyou.core.model.stats.wrapped.scorePercent
import com.axiel7.anihyou.core.network.type.MediaFormat
import com.axiel7.anihyou.core.network.type.MediaListStatus
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.ScoreFormat
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

val defaultWrappedInsights = defaultWrappedInsights(WrappedThresholds())

fun defaultWrappedInsights(thresholds: WrappedThresholds) = listOf(
    WrappedInsightDef(
        id = "studio_loyalty",
        title = "Studio Loyalty",
        build = insight@{ context ->
            val topStudio = context.result.topStudios.firstOrNull() ?: return@insight null
            val consumed = context.entries.filter { it.hasConsumed }
            if (consumed.isEmpty()) return@insight null

            val pool = consumed.filter { entry ->
                entry.studios.any { studio ->
                    studio.id == topStudio.studio.id && studio.isAnimationStudio
                }
            }
            val feature = pool.featuredEntry()
            val percent = topStudio.entriesCount * 100 / consumed.size

            return@insight WrappedInsightContent(
                description = "%d%% of your consumed titles featured %s".format(
                    percent,
                    topStudio.studio.name,
                ),
                payload = WrappedStudioLoyaltyPayload(
                    studio = topStudio.studio,
                    studioEntries = topStudio.entriesCount,
                    consumedEntries = consumed.size,
                    percent = percent,
                ),
                feature = feature,
            )
        },
    ),
    WrappedInsightDef(
        id = "studio_soulmate",
        title = "Studio Soulmate",
        build = insight@{ context ->
            val mostWatched = context.result.topStudios.firstOrNull() ?: return@insight null
            val highestRated = context.result.topScoredStudios.firstOrNull() ?: return@insight null
            val featurePool = context.entries.filter { entry ->
                entry.hasConsumed && entry.studios.any { studio ->
                    studio.id == highestRated.studio.id && studio.isAnimationStudio
                }
            }
            val description = if (mostWatched.studio.id == highestRated.studio.id) {
                "Most watched and highest rated: ${mostWatched.studio.name}"
            } else {
                "Most watched: ${mostWatched.studio.name} • Highest rated: ${highestRated.studio.name}"
            }

            return@insight WrappedInsightContent(
                description = description,
                payload = WrappedStudioSoulmatePayload(
                    mostWatchedStudio = mostWatched.studio,
                    mostWatchedEntries = mostWatched.entriesCount,
                    highestRated = highestRated,
                    scoreFormat = context.scoreFormat,
                ),
                feature = featurePool.featuredEntry(),
            )
        },
    ),
    WrappedInsightDef(
        id = "format_rebel",
        title = "Anime Format Rebel",
        build = insight@{ context ->
            val known = context.entries.filter {
                WrappedMediaClass.ANIME.matches(it) &&
                        it.hasConsumed &&
                        it.format != null &&
                        it.format != MediaFormat.UNKNOWN__
            }
            val formats = known.groupBy { it.format?.name.orEmpty() }
                .map { (name, entries) -> name to entries.size }
                .sortedWith(
                    compareByDescending<Pair<String, Int>> { it.second }
                        .thenBy { it.first }
                )
            if (formats.isEmpty()) return@insight null

            val topName = formats.first().first
            val payloadFormats = formats.map { (name, count) ->
                WrappedFormatPayload(name, count, count * 100 / known.size)
            }
            val distribution = payloadFormats.take(3).joinToString(" • ") {
                "${formatLabel(it.name)} ${it.percent}%"
            }
            val joke = when (topName) {
                "ONA" -> " — ONAs were the whole personality this year"
                "MOVIE" -> " — Movies: commitment optional"
                else -> ""
            }

            return@insight WrappedInsightContent(
                description = distribution + joke,
                payload = WrappedFormatRebelPayload(WrappedMediaClass.ANIME, payloadFormats),
                feature = known.filter { it.format?.name == topName }.featuredEntry(),
            )
        },
    ),
    WrappedInsightDef(
        id = "community_alignment",
        title = "Community Alignment",
        build = insight@{ context ->
            val communityThresholds = thresholds.insights.communityAlignment
            val pairs = context.entries.mapNotNull { entry ->
                val community = entry.weightedScore ?: return@mapNotNull null
                if (community <= 0) return@mapNotNull null
                val user = entry.scorePercent(context.scoreFormat) ?: return@mapNotNull null
                CommunityScore(entry, user, community.toDouble())
            }
            if (pairs.size < communityThresholds.minSample) return@insight null

            val userMean = pairs.sumOf { it.userPercent } / pairs.size
            val communityMean = pairs.sumOf { it.communityPercent } / pairs.size
            val userVariance = pairs.sumOf { pair ->
                val delta = pair.userPercent - userMean
                delta * delta
            }
            val communityVariance = pairs.sumOf { pair ->
                val delta = pair.communityPercent - communityMean
                delta * delta
            }
            if (userVariance <= 0.0 || communityVariance <= 0.0) return@insight null

            val covariance = pairs.sumOf { pair ->
                (pair.userPercent - userMean) * (pair.communityPercent - communityMean)
            }
            val correlation = (covariance / sqrt(userVariance * communityVariance))
                .coerceIn(-1.0, 1.0)
            val alignmentLabel = when {
                correlation >= communityThresholds.strongCorrelation -> WrappedAlignmentClassification.SAME_DIRECTION
                correlation >= communityThresholds.moderateCorrelation -> WrappedAlignmentClassification.SOMEWHAT_ALIGNED
                correlation >= communityThresholds.weakCorrelation -> WrappedAlignmentClassification.LOOSELY_ALIGNED
                correlation <= communityThresholds.opposedCorrelation -> WrappedAlignmentClassification.OPPOSED
                else -> WrappedAlignmentClassification.MIXED
            }
            val agreementCount = pairs.count { pair ->
                abs(pair.userPercent - pair.communityPercent) <= communityThresholds.agreementTolerancePoints
            }
            val agreementPercent = agreementCount * 100 / pairs.size
            val scope = mediaScope(pairs.map { it.entry })
            val feature = pairs.sortedWith(
                compareByDescending<CommunityScore> { abs(it.userPercent - it.communityPercent) }
                    .thenBy { it.entry.title ?: "" }
                    .thenBy { it.entry.mediaId }
            ).first().entry

            return@insight WrappedInsightContent(
                description = "${alignmentLabel.debugLabel()} — $agreementPercent% are within " +
                        "${communityThresholds.agreementTolerancePoints.compact()} points " +
                        "(${pairs.size} scores, $scope)",
                payload = WrappedCommunityAlignmentPayload(
                    sampleSize = pairs.size,
                    correlation = correlation,
                    classification = alignmentLabel,
                    agreementCount = agreementCount,
                    agreementPercent = agreementPercent,
                    agreementTolerancePoints = communityThresholds.agreementTolerancePoints,
                    mediaClasses = mediaClasses(pairs.map { it.entry }),
                ),
                feature = feature,
            )
        },
    ),
    WrappedInsightDef(
        id = "score_distribution",
        title = "Score Distribution",
        build = insight@{ context ->
            val scoreThresholds = thresholds.insights.scoreDistribution
            val scores = context.entries.mapNotNull { entry ->
                entry.scorePercent(context.scoreFormat)?.let { percent -> ScoredEntry(entry, percent) }
            }
            if (scores.size < scoreThresholds.minSample) return@insight null

            val highCount = scores.count { it.percent >= scoreThresholds.highScoreMinPercent }
            val highPercent = highCount * 100 / scores.size
            val mean = scores.sumOf { it.percent } / scores.size
            val raterLabel = when {
                mean >= scoreThresholds.generousMeanPercent -> WrappedRaterLabel.GENEROUS
                mean <= scoreThresholds.harshMeanPercent -> WrappedRaterLabel.HARSH
                else -> WrappedRaterLabel.BALANCED
            }
            val highLabel = highScoreLabel(context.scoreFormat, scoreThresholds.highScoreMinPercent)
            val scope = mediaScope(scores.map { it.entry })

            return@insight WrappedInsightContent(
                description = "$scope: %d%% of your scores were %s (average %d%% of scale) — %s".format(
                    highPercent,
                    highLabel,
                    mean.roundToInt(),
                    raterLabel.debugLabel(),
                ),
                payload = WrappedScoreDistributionPayload(
                    sampleSize = scores.size,
                    highScoreCount = highCount,
                    highScorePercent = highPercent,
                    highScoreMinPercent = scoreThresholds.highScoreMinPercent,
                    meanPercent = mean,
                    raterLabel = raterLabel,
                    scoreFormat = context.scoreFormat,
                    mediaClasses = mediaClasses(scores.map { it.entry }),
                ),
                feature = scores.featuredScoredEntry(),
            )
        },
    ),
    WrappedInsightDef(
        id = "genre_plot_twist",
        title = "Genre Plot Twist",
        build = insight@{ context ->
            val genreThresholds = thresholds.insights.genre
            val consumed = context.entries.filter { it.hasConsumed }
            val scope = mediaScope(consumed)
            val groups = groupByName(consumed) { it.genres }
            val mostWatched = groups.sortedWith(
                compareByDescending<NamedEntries> { it.entries.size }
                    .thenBy { it.name }
            ).firstOrNull() ?: return@insight null
            val highestRated = groups.mapNotNull { group ->
                val scored = group.entries.mapNotNull { entry ->
                    entry.scorePercent(context.scoreFormat)?.let { percent -> ScoredEntry(entry, percent) }
                }
                if (scored.size < genreThresholds.minRatedSample) return@mapNotNull null
                RatedGenre(group.name, group.entries.size, scored.sumOf { it.percent } / scored.size, scored)
            }.sortedWith(
                compareByDescending<RatedGenre> { it.average }
                    .thenByDescending { it.scored.size }
                    .thenBy { it.name }
            ).firstOrNull()
            val payload = WrappedGenrePlotTwistPayload(
                mostWatched = WrappedGenrePayload(mostWatched.name, mostWatched.entries.size),
                highestRated = highestRated?.let {
                    WrappedRatedGenrePayload(
                        name = it.name,
                        entriesCount = it.entriesCount,
                        sampleSize = it.scored.size,
                        averagePercent = it.average,
                    )
                },
                mediaClasses = mediaClasses(consumed),
            )

            if (highestRated == null) {
                return@insight WrappedInsightContent(
                    description = "$scope • Your most-watched genre was ${mostWatched.name} " +
                            "(${mostWatched.entries.size} titles)",
                    payload = payload,
                    feature = mostWatched.entries.featuredEntry(),
                )
            }

            val average = highestRated.average.roundToInt()
            val description = if (mostWatched.name == highestRated.name) {
                "$scope • ${mostWatched.name} led your year with ${mostWatched.entries.size} titles " +
                        "and also had your highest genre average ($average%)"
            } else {
                "$scope • ${mostWatched.name} dominated your year (${mostWatched.entries.size} titles), " +
                        "but ${highestRated.name} had your highest genre average relative to your other " +
                        "genres ($average%)"
            }

            return@insight WrappedInsightContent(
                description = description,
                payload = payload,
                feature = highestRated.scored.featuredScoredEntry(),
            )
        },
    ),
    WrappedInsightDef(
        id = "tag_plot_twist",
        title = "Tag Plot Twist",
        build = insight@{ context ->
            val tagThresholds = thresholds.tags
            val consumed = context.entries.filter { it.hasConsumed }
            val scope = mediaScope(consumed)
            val groups = groupTagsById(consumed, tagThresholds.minRank)
            val mostWatched = groups.sortedWith(
                compareByDescending<NamedEntries> { it.entries.size }
                    .thenBy { it.name }
                    .thenBy { it.id }
            ).firstOrNull() ?: return@insight null
            val highestRated = groups.mapNotNull { group ->
                val scored = group.entries.mapNotNull { entry ->
                    entry.scorePercent(context.scoreFormat)?.let { percent -> ScoredEntry(entry, percent) }
                }
                if (scored.size < tagThresholds.tagPlotTwistMinRatedSample) return@mapNotNull null
                RatedTag(
                    id = group.id.toInt(),
                    name = group.name,
                    entriesCount = group.entries.size,
                    average = scored.sumOf { it.percent } / scored.size,
                    scored = scored,
                )
            }.sortedWith(
                compareByDescending<RatedTag> { it.average }
                    .thenByDescending { it.scored.size }
                    .thenBy { it.name }
                    .thenBy { it.id }
            ).firstOrNull()
            val payload = WrappedTagPlotTwistPayload(
                mostWatched = WrappedTagStatPayload(
                    tagId = mostWatched.id.toInt(),
                    name = mostWatched.name,
                    entriesCount = mostWatched.entries.size,
                ),
                highestRated = highestRated?.let {
                    WrappedRatedTagStatPayload(
                        tagId = it.id,
                        name = it.name,
                        entriesCount = it.entriesCount,
                        sampleSize = it.scored.size,
                        averagePercent = it.average,
                    )
                },
                mediaClasses = mediaClasses(consumed),
                minRank = tagThresholds.minRank,
            )

            if (highestRated == null) {
                return@insight WrappedInsightContent(
                    description = "$scope • Your most-watched tag was ${mostWatched.name} " +
                            "(${mostWatched.entries.size} titles)",
                    payload = payload,
                    feature = mostWatched.entries.featuredEntry(),
                )
            }

            val average = highestRated.average.roundToInt()
            val description = if (mostWatched.id == highestRated.id.toString()) {
                "$scope • ${mostWatched.name} led your year with ${mostWatched.entries.size} titles " +
                        "and also had your highest tag average ($average%)"
            } else {
                "$scope • ${mostWatched.name} was your most-watched tag " +
                        "(${mostWatched.entries.size} titles), but ${highestRated.name} had your highest " +
                        "tag average relative to your other tags ($average%)"
            }

            return@insight WrappedInsightContent(
                description = description,
                payload = payload,
                feature = highestRated.scored.featuredScoredEntry(),
            )
        },
    ),
    WrappedInsightDef(
        id = "hidden_gem",
        title = "Hidden Gem",
        build = insight@{ context ->
            val hiddenGemThresholds = thresholds.insights.hiddenGem
            val gems = context.entries.mapNotNull { entry ->
                val popularity = entry.popularity ?: return@mapNotNull null
                if (popularity >= hiddenGemThresholds.maxPopularity) return@mapNotNull null
                val percent = entry.scorePercent(context.scoreFormat) ?: return@mapNotNull null
                if (percent < hiddenGemThresholds.minScorePercent) return@mapNotNull null
                ScoredEntry(entry, percent)
            }
            val feature = gems.sortedWith(
                compareByDescending<ScoredEntry> { it.percent }
                    .thenBy { it.entry.popularity ?: Int.MAX_VALUE }
                    .thenBy { it.entry.title ?: "" }
                    .thenBy { it.entry.mediaId }
            ).firstOrNull() ?: return@insight null

            return@insight WrappedInsightContent(
                description = "%d%% personal score with only %d popularity — everybody else slept on it".format(
                    feature.percent.roundToInt(),
                    feature.entry.popularity ?: 0,
                ),
                payload = WrappedHiddenGemPayload(
                    scorePercent = feature.percent,
                    popularity = feature.entry.popularity ?: 0,
                ),
                feature = feature.entry,
            )
        },
    ),
    WrappedInsightDef(
        id = "guilty_pleasure",
        title = "Guilty Pleasure",
        build = insight@{ context ->
            val guiltyPleasureThresholds = thresholds.insights.guiltyPleasure
            val matches = context.entries.mapNotNull { entry ->
                val popularity = entry.popularity ?: return@mapNotNull null
                if (popularity >= guiltyPleasureThresholds.maxPopularity) return@mapNotNull null
                val community = entry.weightedScore ?: return@mapNotNull null
                if (community <= 0) return@mapNotNull null
                val user = entry.scorePercent(context.scoreFormat) ?: return@mapNotNull null
                val difference = user - community
                if (user < guiltyPleasureThresholds.minScorePercent || difference < guiltyPleasureThresholds.minDifference) {
                    return@mapNotNull null
                }
                GuiltyScore(entry, user, community.toDouble(), difference)
            }
            val feature = matches.sortedWith(
                compareByDescending<GuiltyScore> { it.difference }
                    .thenByDescending { it.userPercent }
                    .thenBy { it.entry.popularity ?: Int.MAX_VALUE }
                    .thenBy { it.entry.title ?: "" }
                    .thenBy { it.entry.mediaId }
            ).firstOrNull() ?: return@insight null

            return@insight WrappedInsightContent(
                description = "%d%% from you versus %d%% from the community — we don't judge".format(
                    feature.userPercent.roundToInt(),
                    feature.communityPercent.roundToInt(),
                ),
                payload = WrappedGuiltyPleasurePayload(
                    userScorePercent = feature.userPercent,
                    communityScorePercent = feature.communityPercent,
                    differencePoints = feature.difference,
                    popularity = feature.entry.popularity ?: 0,
                ),
                feature = feature.entry,
            )
        },
    ),
    WrappedInsightDef(
        id = "time_well_spent",
        title = "Anime Time Well Spent",
        build = insight@{ context ->
            val tagMinRank = thresholds.tags.minRank
            val anime = context.entries.filter { it.type == MediaType.ANIME && it.minutesWatched > 0 }
            val topStudio = groupStudiosById(anime).topByMinutes()
            val topGenre = groupByName(anime) { it.genres }.topByMinutes()
            val topFormat = groupByName(anime) { entry ->
                listOfNotNull(entry.format?.takeIf { it != MediaFormat.UNKNOWN__ }?.name)
            }.topByMinutes()
            val topTag = groupTagsById(anime, tagMinRank).topByMinutes()
            val parts = buildList {
                topStudio?.let { add("Studio: ${it.name} — ${it.minutes.formatDuration()}") }
                topGenre?.let { add("Genre: ${it.name} — ${it.minutes.formatDuration()}") }
                topFormat?.let { add("Format: ${formatLabel(it.name)} — ${it.minutes.formatDuration()}") }
                topTag?.let { add("Tag: ${it.name} — ${it.minutes.formatDuration()}") }
            }
            if (parts.isEmpty()) return@insight null

            val featurePool = when {
                topStudio != null -> topStudio.entries
                topGenre != null -> topGenre.entries
                topFormat != null -> topFormat.entries
                topTag != null -> topTag.entries
                else -> emptyList()
            }
            val feature = featurePool.sortedWith(
                compareByDescending<WrappedEntry> { it.minutesWatched }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            ).firstOrNull()

            return@insight WrappedInsightContent(
                description = parts.joinToString(" • "),
                payload = WrappedTimeWellSpentPayload(
                    studio = topStudio?.let { WrappedTimePayload(it.id, it.name, it.minutes) },
                    genre = topGenre?.let { WrappedTimePayload(it.id, it.name, it.minutes) },
                    format = topFormat?.let { WrappedTimePayload(it.id, it.name, it.minutes) },
                    tag = topTag?.let { WrappedTimePayload(it.id, it.name, it.minutes) },
                ),
                feature = feature,
            )
        },
    ),
    WrappedInsightDef(
        id = "backlog_nemesis",
        title = "Backlog Nemesis",
        build = insight@{ context ->
            val mediaClass = WrappedMediaClass.ANIME
            val feature = context.allEntries.filter {
                mediaClass.matches(it) && it.listStatus == MediaListStatus.PLANNING && !it.hasConsumed
            }.distinctBy { it.mediaId }.sortedWith(
                compareBy<WrappedEntry> { it.createdAt ?: LocalDate.MAX }
                    .thenBy { it.mediaStartDate ?: LocalDate.MAX }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            ).firstOrNull() ?: return@insight null
            val length = when (mediaClass) {
                WrappedMediaClass.ANIME -> feature.episodeLength.takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.EPISODES)
                }
                WrappedMediaClass.MANGA -> (feature.chapters ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.CHAPTERS)
                } ?: (feature.volumes ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.VOLUMES)
                }
                WrappedMediaClass.NOVEL -> (feature.volumes ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.VOLUMES)
                } ?: (feature.chapters ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.CHAPTERS)
                }
            }
            val lengthText = length?.debugLabel()
            val createdAt = feature.createdAt
            val releaseDate = feature.mediaStartDate
            val dateLabel = when {
                createdAt != null -> "In your backlog since $createdAt"
                releaseDate != null -> "Released $releaseDate"
                else -> null
            }
            val description = when {
                dateLabel != null && lengthText != null -> "$dateLabel — $lengthText and still untouched"
                dateLabel != null -> "$dateLabel and still untouched"
                lengthText != null -> "$lengthText and still untouched"
                else -> "Still untouched"
            }

            return@insight WrappedInsightContent(
                description = description,
                payload = WrappedBacklogNemesisPayload(
                    mediaClass = mediaClass,
                    createdAt = createdAt,
                    releaseDate = releaseDate,
                    length = length,
                ),
                feature = feature,
            )
        },
    ),
    WrappedInsightDef(
        id = "manga_backlog_nemesis",
        title = "Manga Backlog Nemesis",
        build = insight@{ context ->
            val mediaClass = WrappedMediaClass.MANGA
            val feature = context.allEntries.filter {
                mediaClass.matches(it) && it.listStatus == MediaListStatus.PLANNING && !it.hasConsumed
            }.distinctBy { it.mediaId }.sortedWith(
                compareBy<WrappedEntry> { it.createdAt ?: LocalDate.MAX }
                    .thenBy { it.mediaStartDate ?: LocalDate.MAX }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            ).firstOrNull() ?: return@insight null
            val length = when (mediaClass) {
                WrappedMediaClass.ANIME -> feature.episodeLength.takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.EPISODES)
                }
                WrappedMediaClass.MANGA -> (feature.chapters ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.CHAPTERS)
                } ?: (feature.volumes ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.VOLUMES)
                }
                WrappedMediaClass.NOVEL -> (feature.volumes ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.VOLUMES)
                } ?: (feature.chapters ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.CHAPTERS)
                }
            }
            val lengthText = length?.debugLabel()
            val createdAt = feature.createdAt
            val releaseDate = feature.mediaStartDate
            val dateLabel = when {
                createdAt != null -> "In your backlog since $createdAt"
                releaseDate != null -> "Released $releaseDate"
                else -> null
            }
            val description = when {
                dateLabel != null && lengthText != null -> "$dateLabel — $lengthText and still untouched"
                dateLabel != null -> "$dateLabel and still untouched"
                lengthText != null -> "$lengthText and still untouched"
                else -> "Still untouched"
            }

            return@insight WrappedInsightContent(
                description = description,
                payload = WrappedBacklogNemesisPayload(
                    mediaClass = mediaClass,
                    createdAt = createdAt,
                    releaseDate = releaseDate,
                    length = length,
                ),
                feature = feature,
            )
        },
    ),
    WrappedInsightDef(
        id = "novel_backlog_nemesis",
        title = "Novel Backlog Nemesis",
        build = insight@{ context ->
            val mediaClass = WrappedMediaClass.NOVEL
            val feature = context.allEntries.filter {
                mediaClass.matches(it) && it.listStatus == MediaListStatus.PLANNING && !it.hasConsumed
            }.distinctBy { it.mediaId }.sortedWith(
                compareBy<WrappedEntry> { it.createdAt ?: LocalDate.MAX }
                    .thenBy { it.mediaStartDate ?: LocalDate.MAX }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            ).firstOrNull() ?: return@insight null
            val length = when (mediaClass) {
                WrappedMediaClass.ANIME -> feature.episodeLength.takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.EPISODES)
                }
                WrappedMediaClass.MANGA -> (feature.chapters ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.CHAPTERS)
                } ?: (feature.volumes ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.VOLUMES)
                }
                WrappedMediaClass.NOVEL -> (feature.volumes ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.VOLUMES)
                } ?: (feature.chapters ?: 0).takeIf { it > 0 }?.let {
                    WrappedMediaLength(it, WrappedMediaLengthUnit.CHAPTERS)
                }
            }
            val lengthText = length?.debugLabel()
            val createdAt = feature.createdAt
            val releaseDate = feature.mediaStartDate
            val dateLabel = when {
                createdAt != null -> "In your backlog since $createdAt"
                releaseDate != null -> "Released $releaseDate"
                else -> null
            }
            val description = when {
                dateLabel != null && lengthText != null -> "$dateLabel — $lengthText and still untouched"
                dateLabel != null -> "$dateLabel and still untouched"
                lengthText != null -> "$lengthText and still untouched"
                else -> "Still untouched"
            }

            return@insight WrappedInsightContent(
                description = description,
                payload = WrappedBacklogNemesisPayload(
                    mediaClass = mediaClass,
                    createdAt = createdAt,
                    releaseDate = releaseDate,
                    length = length,
                ),
                feature = feature,
            )
        },
    ),
    WrappedInsightDef(
        id = "dropout_detective",
        title = "Dropout Detective",
        build = insight@{ context ->
            val dropoutThresholds = thresholds.insights.dropout
            val tagMinRank = thresholds.tags.minRank
            val resolved = context.entries.filter {
                it.listStatus == MediaListStatus.COMPLETED || it.listStatus == MediaListStatus.DROPPED
            }
            val groups = groupByName(resolved) { it.genres }
                .dropoutGroups("Genre", dropoutThresholds) +
                    groupByName(resolved) { entry ->
                        listOfNotNull(entry.format?.takeIf { it != MediaFormat.UNKNOWN__ }?.name)
                    }.dropoutGroups("Format", dropoutThresholds) +
                    groupTagsById(resolved, tagMinRank).dropoutGroups("Tag", dropoutThresholds)
            val top = groups.sortedWith(
                compareByDescending<DropoutGroup> { it.rate }
                    .thenByDescending { it.dropped }
                    .thenByDescending { it.entries.size }
                    .thenBy { it.dimension }
                    .thenBy { it.name }
                    .thenBy { it.id }
            ).firstOrNull() ?: return@insight null
            val feature = top.entries.filter { it.listStatus == MediaListStatus.DROPPED }.sortedWith(
                compareByDescending<WrappedEntry> { it.consumedUnits }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            ).firstOrNull()
            val percent = (top.rate * 100).roundToInt()
            val name = if (top.dimension == "Format") formatLabel(top.name) else top.name
            val scope = mediaScope(resolved)

            return@insight WrappedInsightContent(
                description = "$scope • ${top.dimension} $name had a $percent% dropout rate " +
                        "(${top.dropped}/${top.entries.size} resolved titles)",
                payload = WrappedDropoutDetectivePayload(
                    dimension = top.dimension.payloadDimension(),
                    id = top.id,
                    name = top.name,
                    dropped = top.dropped,
                    resolvedCount = top.entries.size,
                    rate = top.rate,
                    mediaClasses = mediaClasses(resolved),
                ),
                feature = feature,
            )
        },
    ),
    WrappedInsightDef(
        id = "comfort_watch",
        title = "Anime Comfort Watch",
        build = insight@{ context ->
            val mediaUnit = WrappedComfortUnit.EPISODES
            val tagMinRank = thresholds.tags.minRank
            val noun = when (mediaUnit) {
                WrappedComfortUnit.EPISODES -> "episodes"
                WrappedComfortUnit.MOVIES -> "movies"
            }
            val formats = when (mediaUnit) {
                WrappedComfortUnit.EPISODES -> setOf(
                    MediaFormat.TV,
                    MediaFormat.TV_SHORT,
                    MediaFormat.ONA,
                    MediaFormat.OVA,
                    MediaFormat.SPECIAL,
                )
                WrappedComfortUnit.MOVIES -> setOf(MediaFormat.MOVIE)
            }
            val anime = context.entries.filter {
                it.type == MediaType.ANIME &&
                        it.hasConsumed &&
                        it.repeat > 0 &&
                        (it.progress ?: 0) > 0 &&
                        it.format in formats
            }
            val groups = groupByName(anime) { it.genres }.comfortGroups("genre") +
                    groupStudiosById(anime).comfortGroups("studio") +
                    groupTagsById(anime, tagMinRank).comfortGroups("tag")
            val top = groups.sortedWith(
                compareByDescending<ComfortGroup> { it.units }
                    .thenBy { it.dimension }
                    .thenBy { it.name }
                    .thenBy { it.id }
            ).firstOrNull() ?: return@insight null
            val feature = top.entries.sortedWith(
                compareByDescending<WrappedEntry> { it.rewatchedUnits() }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            ).firstOrNull()
            val target = if (top.dimension == "studio") "with ${top.name}" else "in ${top.name}"

            return@insight WrappedInsightContent(
                description = "You rewatched ${top.units} $noun $target",
                payload = WrappedComfortWatchPayload(
                    unit = mediaUnit,
                    dimension = top.dimension.payloadDimension(),
                    id = top.id,
                    name = top.name,
                    units = top.units,
                ),
                feature = feature,
            )
        },
    ),
    WrappedInsightDef(
        id = "movie_comfort_watch",
        title = "Anime Movie Comfort Watch",
        build = insight@{ context ->
            val mediaUnit = WrappedComfortUnit.MOVIES
            val tagMinRank = thresholds.tags.minRank
            val noun = when (mediaUnit) {
                WrappedComfortUnit.EPISODES -> "episodes"
                WrappedComfortUnit.MOVIES -> "movies"
            }
            val formats = when (mediaUnit) {
                WrappedComfortUnit.EPISODES -> setOf(
                    MediaFormat.TV,
                    MediaFormat.TV_SHORT,
                    MediaFormat.ONA,
                    MediaFormat.OVA,
                    MediaFormat.SPECIAL,
                )
                WrappedComfortUnit.MOVIES -> setOf(MediaFormat.MOVIE)
            }
            val anime = context.entries.filter {
                it.type == MediaType.ANIME &&
                        it.hasConsumed &&
                        it.repeat > 0 &&
                        (it.progress ?: 0) > 0 &&
                        it.format in formats
            }
            val groups = groupByName(anime) { it.genres }.comfortGroups("genre") +
                    groupStudiosById(anime).comfortGroups("studio") +
                    groupTagsById(anime, tagMinRank).comfortGroups("tag")
            val top = groups.sortedWith(
                compareByDescending<ComfortGroup> { it.units }
                    .thenBy { it.dimension }
                    .thenBy { it.name }
                    .thenBy { it.id }
            ).firstOrNull() ?: return@insight null
            val feature = top.entries.sortedWith(
                compareByDescending<WrappedEntry> { it.rewatchedUnits() }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            ).firstOrNull()
            val target = if (top.dimension == "studio") "with ${top.name}" else "in ${top.name}"

            return@insight WrappedInsightContent(
                description = "You rewatched ${top.units} $noun $target",
                payload = WrappedComfortWatchPayload(
                    unit = mediaUnit,
                    dimension = top.dimension.payloadDimension(),
                    id = top.id,
                    name = top.name,
                    units = top.units,
                ),
                feature = feature,
            )
        },
    ),
)

private data class CommunityScore(
    val entry: WrappedEntry,
    val userPercent: Double,
    val communityPercent: Double,
)

private fun WrappedAlignmentClassification.debugLabel(): String = when (this) {
    WrappedAlignmentClassification.SAME_DIRECTION ->
        "Your scores tend to move in the same direction as the community"
    WrappedAlignmentClassification.SOMEWHAT_ALIGNED ->
        "Your scores are somewhat aligned with the community"
    WrappedAlignmentClassification.LOOSELY_ALIGNED ->
        "Your scores are loosely aligned with the community"
    WrappedAlignmentClassification.OPPOSED ->
        "Your scores often move opposite to the community"
    WrappedAlignmentClassification.MIXED -> "Your scores show mixed alignment with the community"
}

private fun highScoreLabel(scoreFormat: ScoreFormat, percent: Double): String {
    val native = scoreFormat.maxValue() * percent / 100.0
    val step = when (scoreFormat) {
        ScoreFormat.POINT_100, ScoreFormat.POINT_10, ScoreFormat.POINT_3 -> 1.0
        ScoreFormat.POINT_10_DECIMAL -> 0.1
        ScoreFormat.POINT_5 -> 0.5
        ScoreFormat.UNKNOWN__ -> 1.0
    }
    val steps = native / step
    val onStep = abs(steps - steps.roundToInt()) < 0.0001
    return if (onStep) "${native.compact()}+" else "${percent.compact()}%+"
}

private fun WrappedRaterLabel.debugLabel(): String = when (this) {
    WrappedRaterLabel.GENEROUS -> "generous rater"
    WrappedRaterLabel.BALANCED -> "balanced rater"
    WrappedRaterLabel.HARSH -> "harsh grader"
}

private data class RatedGenre(
    val name: String,
    val entriesCount: Int,
    val average: Double,
    val scored: List<ScoredEntry>,
)

private data class RatedTag(
    val id: Int,
    val name: String,
    val entriesCount: Int,
    val average: Double,
    val scored: List<ScoredEntry>,
)

private data class GuiltyScore(
    val entry: WrappedEntry,
    val userPercent: Double,
    val communityPercent: Double,
    val difference: Double,
)

private data class TimedGroup(
    val name: String,
    val entries: List<WrappedEntry>,
    val minutes: Long,
    val id: String = name,
)

private fun List<NamedEntries>.topByMinutes(): TimedGroup? = map { group ->
    TimedGroup(
        name = group.name,
        entries = group.entries,
        minutes = group.entries.sumOf { it.minutesWatched },
        id = group.id,
    )
}.filter { it.minutes > 0 }.sortedWith(
    compareByDescending<TimedGroup> { it.minutes }
        .thenBy { it.name }
        .thenBy { it.id }
).firstOrNull()

private fun WrappedMediaLength.debugLabel(): String = when (unit) {
    WrappedMediaLengthUnit.EPISODES -> "$value episodes"
    WrappedMediaLengthUnit.CHAPTERS -> "$value chapters"
    WrappedMediaLengthUnit.VOLUMES -> "$value volumes"
}

private data class DropoutGroup(
    val dimension: String,
    val name: String,
    val entries: List<WrappedEntry>,
    val id: String = name,
    val dropped: Int,
    val rate: Double,
)

private fun List<NamedEntries>.dropoutGroups(
    dimension: String,
    thresholds: WrappedDropoutInsightThreshold,
): List<DropoutGroup> = mapNotNull { group ->
    val dropped = group.entries.count { it.listStatus == MediaListStatus.DROPPED }
    if (group.entries.size < thresholds.minSample || dropped < thresholds.minDropped) {
        return@mapNotNull null
    }
    DropoutGroup(
        dimension = dimension,
        name = group.name,
        entries = group.entries,
        dropped = dropped,
        rate = dropped.toDouble() / group.entries.size,
        id = group.id,
    )
}

private data class ComfortGroup(
    val dimension: String,
    val name: String,
    val entries: List<WrappedEntry>,
    val units: Int,
    val id: String = name,
)

private fun List<NamedEntries>.comfortGroups(dimension: String): List<ComfortGroup> =
    mapNotNull { group ->
        val units = group.entries.sumOf { it.rewatchedUnits() }
        if (units <= 0) return@mapNotNull null
        ComfortGroup(
            dimension = dimension,
            name = group.name,
            entries = group.entries,
            units = units,
            id = group.id,
        )
    }

private fun WrappedEntry.rewatchedUnits(): Int =
    if (type == MediaType.ANIME) repeat * (progress ?: 0) else 0
