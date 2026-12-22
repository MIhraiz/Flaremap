package com.raddware.flaremap.feature.onboarding.impl

/** Onboarding's English texts (onboarding drafts). */
internal object EnglishOnboardingStrings : OnboardingStrings {
    override val back: String = "Back"
    override val next: String = "Next"
    override val skip: String = "Skip"
    override val start: String = "Start"
    override val tryAgain: String = "Try again"
    override val didNotLoad: String = "Couldn't load your setup"
    override val didNotSave: String = "Couldn't save this step"
    override val nameTitle: String = "Who is this for?"
    override val illnessesTitle: String = "What do you want to track?"
    override val illnessesLine: String = "Pick one or more. You can change this later."
    override val metricsTitle: String = "Confirm what to log"
    override val trackersTitle: String = "What else do you want to track?"
    override val workDaysTitle: String = "Which are work or school days?"
    override val workDaysLine: String = "Leave empty if every day is free."
    override val reminderTitle: String = "When should we remind you?"
    override val reminderLine: String = "Evening works for most people."
    override val me: String = "Me"
    override val someoneICareFor: String = "Someone I care for"
    override val nameLabel: String = "Name"

    override fun count(step: Int, of: Int): String = "$step of $of"

    override fun spokenCount(step: Int, of: Int): String = "Step $step of $of"
}
