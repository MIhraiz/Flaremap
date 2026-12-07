package com.raddware.flaremap.core.data.checkin

/**
 * The regions of the body map a body-area metric records (SPEC A2, E1). Each is a front or back region; [storedName]
 * is the text stored in the database, `front_...` or `back_...`, and never changes. Left and right are the person's
 * own. Hands and feet are regions of their own, so the forearm and the lower leg stop at the wrist and the ankle, and
 * the face is a front region beside the head (owner, 2026-12-07, Q9: "Add hands, feet, face"). A region is
 * recorded only with a severity ([RegionSeverity]).
 */
public enum class BodyRegion(internal val storedName: String) {
    FrontHead("front_head"),
    FrontNeck("front_neck"),
    FrontLeftShoulder("front_left_shoulder"),
    FrontRightShoulder("front_right_shoulder"),
    FrontLeftUpperArm("front_left_upper_arm"),
    FrontRightUpperArm("front_right_upper_arm"),
    FrontLeftForearm("front_left_forearm"),
    FrontRightForearm("front_right_forearm"),
    FrontLeftHand("front_left_hand"),
    FrontRightHand("front_right_hand"),
    FrontLeftThigh("front_left_thigh"),
    FrontRightThigh("front_right_thigh"),
    FrontLeftLowerLeg("front_left_lower_leg"),
    FrontRightLowerLeg("front_right_lower_leg"),
    FrontLeftFoot("front_left_foot"),
    FrontRightFoot("front_right_foot"),
    FrontFace("front_face"),
    FrontChest("front_chest"),
    FrontAbdomen("front_abdomen"),
    FrontPelvis("front_pelvis"),
    BackHead("back_head"),
    BackNeck("back_neck"),
    BackLeftShoulder("back_left_shoulder"),
    BackRightShoulder("back_right_shoulder"),
    BackLeftUpperArm("back_left_upper_arm"),
    BackRightUpperArm("back_right_upper_arm"),
    BackLeftForearm("back_left_forearm"),
    BackRightForearm("back_right_forearm"),
    BackLeftHand("back_left_hand"),
    BackRightHand("back_right_hand"),
    BackLeftThigh("back_left_thigh"),
    BackRightThigh("back_right_thigh"),
    BackLeftLowerLeg("back_left_lower_leg"),
    BackRightLowerLeg("back_right_lower_leg"),
    BackLeftFoot("back_left_foot"),
    BackRightFoot("back_right_foot"),
    BackUpperBack("back_upper_back"),
    BackLowerBack("back_lower_back"),
    BackButtocks("back_buttocks"),
}
