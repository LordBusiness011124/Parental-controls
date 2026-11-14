package com.hackathon.parentalcontrols.domain.scoring

import com.hackathon.parentalcontrols.domain.profile.AgeBand

/** One named, explainable adjustment to inherent severity. Never LLM-generated. */
data class AgeRule(
    val name: String,
    val ages: Set<AgeBand>,
    val dimension: Dimension,
    val trait: Trait,
    val delta: Double,
    val explanation: String,
)

data class Rubric(val version: String, val rules: List<AgeRule>) {
    fun applicable(dimension: Dimension, traits: Set<Trait>, age: AgeBand) =
        rules.filter { it.dimension == dimension && it.trait in traits && age in it.ages }

    companion object {
        private val YOUNGER = setOf(AgeBand.UNDER_13)
        private val TEEN = setOf(AgeBand.AGE_13_15)
        private val ALL = AgeBand.entries.toSet()

        /** Prototype rubric: values are design choices that need later validation. */
        val V1 = Rubric(
            version = "age-rubric-1",
            rules = listOf(
                AgeRule("stranger-dm-under13", YOUNGER, Dimension.STRANGER_CONTACT, Trait.OPEN_STRANGER_MESSAGING, 1.0,
                    "Younger children are less able to judge unsolicited contact from strangers."),
                AgeRule("stranger-dm-13-15", TEEN, Dimension.STRANGER_CONTACT, Trait.OPEN_STRANGER_MESSAGING, 0.5,
                    "Early teens are frequent targets of unsolicited contact and still developing judgment."),
                AgeRule("public-profile-under13", YOUNGER, Dimension.STRANGER_CONTACT, Trait.PUBLIC_PROFILE_DEFAULT, 0.5,
                    "A public profile lets strangers find and approach a younger child."),
                AgeRule("location-all", ALL, Dimension.PRIVACY, Trait.LOCATION_SHARING, 0.5,
                    "Location sharing exposes where a child physically is at any age."),
                AgeRule("ads-minors-under13", YOUNGER, Dimension.PRIVACY, Trait.PERSONALIZED_ADS_TO_MINORS, 1.0,
                    "Personalized advertising to young children is the most heavily restricted use of their data."),
                AgeRule("ads-minors-teen", TEEN + setOf(AgeBand.AGE_16_17), Dimension.PRIVACY, Trait.PERSONALIZED_ADS_TO_MINORS, 0.5,
                    "Teens remain minors; personalized advertising still draws on their data."),
                AgeRule("ugc-under13", YOUNGER, Dimension.CONTENT, Trait.UNMODERATED_USER_CONTENT, 1.0,
                    "Younger children are more affected by unfiltered user-generated content."),
                AgeRule("ugc-13-15", TEEN, Dimension.CONTENT, Trait.UNMODERATED_USER_CONTENT, 0.5,
                    "Unfiltered user-generated content can still include material unsuitable for early teens."),
                AgeRule("paid-random-under16", YOUNGER + TEEN, Dimension.SPENDING, Trait.RANDOMIZED_PAID_REWARDS, 1.0,
                    "Randomized paid rewards resemble gambling mechanics and are harder for younger users to evaluate."),
                AgeRule("paid-random-16-17", setOf(AgeBand.AGE_16_17), Dimension.SPENDING, Trait.RANDOMIZED_PAID_REWARDS, 0.5,
                    "Randomized paid rewards still encourage repeat spending for older teens."),
                AgeRule("autoplay-under16", YOUNGER + TEEN, Dimension.ENGAGEMENT, Trait.AUTOPLAY_INFINITE_FEED, 1.0,
                    "Autoplay and endless feeds weigh more on younger users' self-regulation."),
                AgeRule("autoplay-16-17", setOf(AgeBand.AGE_16_17), Dimension.ENGAGEMENT, Trait.AUTOPLAY_INFINITE_FEED, 0.5,
                    "Autoplay and endless feeds still extend sessions for older teens."),
            ),
        )
    }
}
