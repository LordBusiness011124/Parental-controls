package com.hackathon.parentalcontrols.domain.scoring

import kotlinx.serialization.Serializable

@Serializable
enum class Dimension(val label: String, val weight: Int) {
    PRIVACY("Privacy and data collection", 20),
    SECURITY("Security posture and incident response", 20),
    STRANGER_CONTACT("Stranger contact and social interaction", 20),
    CONTENT("Age-sensitive content exposure", 20),
    SPENDING("Spending and commercial pressure", 10),
    ENGAGEMENT("Engagement and time pressure", 10),
}

/** Observable app characteristics that age rules key off. Set only where evidence supports them. */
@Serializable
enum class Trait {
    OPEN_STRANGER_MESSAGING,
    PUBLIC_PROFILE_DEFAULT,
    LOCATION_SHARING,
    UNMODERATED_USER_CONTENT,
    PERSONALIZED_ADS_TO_MINORS,
    RANDOMIZED_PAID_REWARDS,
    AUTOPLAY_INFINITE_FEED,
}
