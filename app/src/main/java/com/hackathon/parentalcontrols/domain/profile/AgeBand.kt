package com.hackathon.parentalcontrols.domain.profile

/** Stored instead of a birth date. The scoring rubric (step 2) is selected by this value. */
enum class AgeBand(val label: String, val youngest: Int, val oldest: Int) {
    UNDER_13("Under 13", 0, 12),
    AGE_13_15("13–15", 13, 15),
    AGE_16_17("16–17", 16, 17),
}

data class ChildProfile(val id: Long, val nickname: String, val ageBand: AgeBand)
