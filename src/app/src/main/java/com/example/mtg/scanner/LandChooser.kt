package com.example.mtg.scanner

sealed interface LandVerdict {
    data class Sure(val printing: LandPrinting, val exact: Boolean, val lead: Float) : LandVerdict

    data class Unsure(val printings: List<LandPrinting>) : LandVerdict

    data object Unknown : LandVerdict
}

object LandChooser {

    fun decide(
        printings: List<LandPrinting>,
        frames: List<LandScores>,
        reads: List<CardText>,
        minLead: Float = MIN_LEAD,
        moreToCome: Boolean = true,
    ): LandVerdict {
        if (printings.isEmpty() || frames.isEmpty()) return LandVerdict.Unknown
        val support = printings.map { PrintingFilter.support(it.setCode, it.collectorNumber, it.year, reads) }
        val score = printings.indices.associateWith { i ->
            frames.map { it.badge[i] + it.art[i] }.average().toFloat() + TEXT_WEIGHT * support[i].toFloat() - if (printings[i].goldBorder) GOLD_PENALTY else 0f
        }
        val groups = printings.indices.groupBy { lookOf(printings[it]) }.values
            .map { group -> group.sortedByDescending { score.getValue(it) } }
            .sortedByDescending { score.getValue(it.first()) }
        val best = groups.first()
        if (frames.maxOf { frame -> best.maxOf { frame.art[it] } } < MIN_ART) return LandVerdict.Unknown

        fun behind(group: List<Int>) = score.getValue(best.first()) - score.getValue(group.first())
        val lead = groups.getOrNull(1)?.let(::behind) ?: 1f
        val readFooter = reads.any { it.setCode != null || it.collectorNumber != null || it.year != null }
        val doubts = groups.drop(1).filter { rival ->
            behind(rival) < DOUBTFUL_LEAD && if (readFooter) support[rival.first()] - support[best.first()] > 0.5
            else moreToCome && frames.size < PATIENCE && printings[rival.first()].illustration == printings[best.first()].illustration
        }
        if (lead < minLead || doubts.isNotEmpty()) {
            val close = groups.filter { behind(it) < minLead }
            return LandVerdict.Unsure((close + doubts).distinct().map { regular(it, printings, support).first })
        }
        val (printing, exact) = regular(best, printings, support)
        return LandVerdict.Sure(printing, exact, lead)
    }

    fun isOther(printings: List<LandPrinting>, frame: LandScores, look: Pair<String, String>): Boolean {
        val score = printings.indices.map { frame.badge[it] + frame.art[it] }
        val best = score.indices.maxByOrNull { score[it] } ?: return false
        val same = printings.indices.filter { lookOf(printings[it]) == look }.maxOfOrNull { score[it] } ?: return false
        return frame.art[best] >= MIN_ART && score[best] - same >= OTHER_LEAD
    }

    fun lookOf(printing: LandPrinting): Pair<String, String> =
        PrintingFilter.printedSetAndNumber(printing.setCode, printing.collectorNumber).first to printing.illustration

    private fun regular(group: List<Int>, printings: List<LandPrinting>, support: List<Double>): Pair<LandPrinting, Boolean> {
        val best = group.maxOf { support[it] }
        val fitting = group.filter { best - support[it] < 0.3 }.map { printings[it] }
        val regular = fitting.filterNot { PrintingFilter.isStampedCopy(it.setCode, it.collectorNumber) }.ifEmpty { fitting }
        return regular.minWith(compareBy({ it.collectorNumber.length }, { it.collectorNumber })) to (fitting.size == 1)
    }

    private const val MIN_LEAD = 0.09f
    private const val OTHER_LEAD = 0.15f
    private const val DOUBTFUL_LEAD = 0.25f

    private const val PATIENCE = 4
    private const val MIN_ART = 0.7f
    private const val TEXT_WEIGHT = 0.06f
    private const val GOLD_PENALTY = 0.15f
}
