package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.data.checkin.BodyRegion
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.inventory.ExportColumn
import com.raddware.flaremap.core.data.inventory.ExportWord
import com.raddware.flaremap.core.data.meals.Portion
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.sleep.DayKind
import com.raddware.flaremap.core.data.sleep.SleepTag
import com.raddware.flaremap.core.data.treatments.DoseStatus
import com.raddware.flaremap.core.data.treatments.TreatmentKind
import com.raddware.flaremap.core.localization.isolate

/** [DataStrings.Export] in English. */
internal object EnglishExportStrings : DataStrings.Export {
    override val kinds: DataStrings.ExportKinds = EnglishExportKinds

    override fun column(key: ExportColumn): String = when (key) {
        ExportColumn.Person -> "Person"
        ExportColumn.Relation -> "Relation"
        ExportColumn.Hidden -> "Hidden"
        ExportColumn.Added -> "Added"
        ExportColumn.Illness -> "Illness"
        ExportColumn.Archived -> "Archived"
        ExportColumn.Metric -> "Metric"
        ExportColumn.Type -> "Type"
        ExportColumn.Unit -> "Unit"
        ExportColumn.Direction -> "Better when"
        ExportColumn.Required -> "Required in check-in"
        ExportColumn.Retired -> "No longer used since"
        ExportColumn.Date -> "Date"
        ExportColumn.Time -> "Time"
        ExportColumn.Item -> "Item"
        ExportColumn.Value -> "Value"
        ExportColumn.Meal -> "Meal"
        ExportColumn.Portion -> "Portion"
        ExportColumn.Tags -> "Tags"
        ExportColumn.Drinks -> "Drinks"
        ExportColumn.EatingOut -> "Eating out"
        ExportColumn.Start -> "Start"
        ExportColumn.End -> "End"
        ExportColumn.Minutes -> "Minutes"
        ExportColumn.Quality -> "Quality (1 to 5)"
        ExportColumn.Wakings -> "Times woken"
        ExportColumn.WokeBecauseOf -> "Woken by"
        ExportColumn.DayType -> "Day type"
        ExportColumn.Treatment -> "Treatment"
        ExportColumn.DoseNote -> "Dose note"
        ExportColumn.Illnesses -> "Illnesses"
        ExportColumn.AsNeeded -> "As needed"
        ExportColumn.StartDate -> "Start date"
        ExportColumn.StopDate -> "Stop date"
        ExportColumn.ScheduledTime -> "Scheduled time"
        ExportColumn.Status -> "Status"
        ExportColumn.MarkedAt -> "Marked at"
        ExportColumn.Reason -> "Reason"
    }

    override fun word(key: ExportWord): String = when (key) {
        ExportWord.Yes -> "Yes"
        ExportWord.No -> "No"
        ExportWord.Night -> "Night"
        ExportWord.Nap -> "Nap"
        ExportWord.CheckInNote -> "Check-in note"
        ExportWord.Travel -> "Travel"
        ExportWord.StressFlag -> "Stressful day"
    }

    override fun regionSeverity(region: String, severity: Int): String = "$region $severity"

    override fun trackerAmount(tracker: String, unit: UnitKey?, count: Int): String {
        val amount = unit?.let { EnglishDataStrings.units.amount(it, count) } ?: count.toString()
        return "$tracker: $amount"
    }

    override fun list(items: List<String>): String =
        items.singleOrNull() ?: items.joinToString("; ", transform = ::isolate)

    override fun region(key: BodyRegion): String = when (key) {
        BodyRegion.FrontHead -> "Head (front)"
        BodyRegion.FrontNeck -> "Neck (front)"
        BodyRegion.FrontLeftShoulder -> "Left shoulder (front)"
        BodyRegion.FrontRightShoulder -> "Right shoulder (front)"
        BodyRegion.FrontLeftUpperArm -> "Left upper arm (front)"
        BodyRegion.FrontRightUpperArm -> "Right upper arm (front)"
        BodyRegion.FrontLeftForearm -> "Left forearm (front)"
        BodyRegion.FrontRightForearm -> "Right forearm (front)"
        BodyRegion.FrontLeftHand -> "Left hand (front)"
        BodyRegion.FrontRightHand -> "Right hand (front)"
        BodyRegion.FrontLeftThigh -> "Left thigh (front)"
        BodyRegion.FrontRightThigh -> "Right thigh (front)"
        BodyRegion.FrontLeftLowerLeg -> "Left lower leg (front)"
        BodyRegion.FrontRightLowerLeg -> "Right lower leg (front)"
        BodyRegion.FrontLeftFoot -> "Left foot (front)"
        BodyRegion.FrontRightFoot -> "Right foot (front)"
        BodyRegion.FrontFace -> "Face"
        BodyRegion.FrontChest -> "Chest"
        BodyRegion.FrontAbdomen -> "Abdomen"
        BodyRegion.FrontPelvis -> "Pelvis"
        BodyRegion.BackHead -> "Head (back)"
        BodyRegion.BackNeck -> "Neck (back)"
        BodyRegion.BackLeftShoulder -> "Left shoulder (back)"
        BodyRegion.BackRightShoulder -> "Right shoulder (back)"
        BodyRegion.BackLeftUpperArm -> "Left upper arm (back)"
        BodyRegion.BackRightUpperArm -> "Right upper arm (back)"
        BodyRegion.BackLeftForearm -> "Left forearm (back)"
        BodyRegion.BackRightForearm -> "Right forearm (back)"
        BodyRegion.BackLeftHand -> "Left hand (back)"
        BodyRegion.BackRightHand -> "Right hand (back)"
        BodyRegion.BackLeftThigh -> "Left thigh (back)"
        BodyRegion.BackRightThigh -> "Right thigh (back)"
        BodyRegion.BackLeftLowerLeg -> "Left lower leg (back)"
        BodyRegion.BackRightLowerLeg -> "Right lower leg (back)"
        BodyRegion.BackLeftFoot -> "Left foot (back)"
        BodyRegion.BackRightFoot -> "Right foot (back)"
        BodyRegion.BackUpperBack -> "Upper back"
        BodyRegion.BackLowerBack -> "Lower back"
        BodyRegion.BackButtocks -> "Buttocks"
    }
}

private object EnglishExportKinds : DataStrings.ExportKinds {
    override fun relation(key: Relation): String = when (key) {
        Relation.Me -> "Me"
        Relation.CaredFor -> "Someone I care for"
    }

    override fun metricType(key: MetricType): String = when (key) {
        MetricType.Scale -> "Scale 0 to 10"
        MetricType.YesNo -> "Yes or no"
        MetricType.Count -> "Count"
        MetricType.Duration -> "Duration"
        MetricType.Bristol -> "Bristol scale"
        MetricType.BodyArea -> "Body area"
        MetricType.Photo -> "Photo"
        MetricType.Note -> "Note"
    }

    override fun direction(key: MetricDirection): String? = when (key) {
        MetricDirection.Lower -> "Lower"
        MetricDirection.Higher -> "Higher"
        MetricDirection.None -> null
    }

    override fun portion(key: Portion): String = when (key) {
        Portion.Small -> "Small"
        Portion.Medium -> "Medium"
        Portion.Large -> "Large"
    }

    override fun sleepTag(key: SleepTag): String = when (key) {
        SleepTag.LateMeal -> "Late meal"
        SleepTag.Screens -> "Screens"
        SleepTag.Caffeine -> "Caffeine"
    }

    override fun dayKind(key: DayKind): String = when (key) {
        DayKind.Work -> "Work day"
        DayKind.Free -> "Free day"
    }

    override fun treatmentKind(key: TreatmentKind): String = when (key) {
        TreatmentKind.Med -> "Medicine"
        TreatmentKind.Cream -> "Cream"
        TreatmentKind.Supplement -> "Supplement"
        TreatmentKind.Therapy -> "Therapy"
    }

    override fun doseStatus(key: DoseStatus): String = when (key) {
        DoseStatus.Taken -> "Taken"
        DoseStatus.Skipped -> "Skipped"
    }
}
