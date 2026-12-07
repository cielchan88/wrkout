package fit.wrkout.app.ui.figure

internal fun shouldersArms(): Map<String, Demo> {
    val press = listOf(stand(hands = p(6, 148)), stand(hands = p(3, 198)))
    val curl = listOf(stand(hands = p(4, 84)), stand(hands = p(20, 132)))
    val pushdown = listOf(stand(hands = p(18, 125)), stand(hands = p(8, 84)))
    val seat = listOf(Block(-14, 38, 24, 46), Pole(at(5, 0), at(5, 38), 5f))
    val lying = listOf(supine(p(-23, 112), pelvis = p(25, 55), feet = p(72, 7)), supine(p(-45, 75), pelvis = p(25, 55), feet = p(72, 7)))
    val benchPress = listOf(supine(p(-23, 112), pelvis = p(25, 55), feet = p(72, 7)), supine(p(-10, 72), pelvis = p(25, 55), feet = p(72, 7)))
    fun front(rh: P, torsoLen: Float = Body.TORSO, pelvisY: Number = 91) = Pose(
        p(0, pelvisY), 90f, rh = rh, lh = P(-rh.x, rh.y), rf = p(12, 7), lf = p(-12, 7), torsoLen = torsoLen,
    )

    return mapOf(
        // ---------- SHOULDERS ----------
        "pike_push_up" to Demo(
            listOf(Pose(p(-5, 92), -55f, rh = p(45, 2), rf = p(-43, 16)), Pose(p(-3, 86), -70f, rh = p(45, 2), rf = p(-43, 16))),
        ),
        "wall_handstand_hold" to Demo(
            listOf(Pose(p(0, 110), -90f, rh = p(0, 2), rf = p(6, 194))), props = listOf(Block(16, 0, 26, 215)),
        ),
        "db_shoulder_press" to Demo(press, props = listOf(Dumbbell(RH))),
        "db_lateral_raise" to Demo(
            listOf(front(p(22, 84)), front(p(73, 138))), View.FRONT, props = listOf(Dumbbell(RH), Dumbbell(LH)),
        ),
        "db_front_raise" to Demo(listOf(stand(hands = p(4, 84)), stand(hands = p(57, 140))), props = listOf(Dumbbell(RH))),
        "db_rear_fly" to Demo(
            listOf(front(p(20, 62), 24f, 90), front(p(72, 112), 24f, 90)), View.FRONT, props = listOf(Dumbbell(RH), Dumbbell(LH)),
        ),
        "band_overhead_press" to Demo(press, props = listOf(Band(at(8, 1), RH))),
        "bb_overhead_press" to Demo(listOf(stand(hands = p(15, 140)), stand(hands = p(3, 198))), props = listOf(Plate(RH, 13f))),
        "machine_shoulder_press" to Demo(
            listOf(Pose(p(0, 52), 90f, rh = p(6, 109), rf = p(42, 7)), Pose(p(0, 52), 90f, rh = p(3, 158), rf = p(42, 7))),
            props = seat + Block(-25, 50, -14, 140) + Handle(RH),
        ),
        "face_pull" to Demo(
            listOf(stand(hands = p(55, 148)), stand(hands = p(-2, 170))), props = pulley(135, 158, RH) + Handle(RH),
        ),

        // ---------- BICEPS ----------
        "db_curl" to Demo(curl, props = listOf(Dumbbell(RH))),
        "hammer_curl" to Demo(curl, props = listOf(Dumbbell(RH))),
        "concentration_curl" to Demo(
            listOf(Pose(p(0, 52), 45f, rh = p(48, 32), rf = p(55, 7)), Pose(p(0, 52), 45f, rh = p(52, 78), rf = p(55, 7))),
            props = bench(-35, 25) + Dumbbell(RH),
        ),
        "band_curl" to Demo(curl, props = listOf(Band(at(8, 1), RH))),
        "bb_curl" to Demo(curl, props = listOf(Plate(RH, 15f))),
        "cable_curl" to Demo(curl, props = pulley(45, 12, RH) + Handle(RH)),

        // ---------- TRICEPS ----------
        "chair_dip" to Demo(
            listOf(Pose(p(2, 54), 90f, rh = p(-10, 47), rf = p(70, 10)), Pose(p(4, 28), 92f, rh = p(-10, 47), rf = p(70, 10))),
            props = listOf(
                Pole(at(-50, 0), at(-50, 38)), Pole(at(-14, 0), at(-14, 38)), Pole(at(-52, 45), at(-52, 102), 5f),
                Block(-56, 38, -8, 45),
            ),
        ),
        "diamond_push_up" to pushUp(ankle = p(-68, 15), handDx = -6),
        "db_overhead_ext" to Demo(listOf(stand(hands = p(0, 198)), stand(hands = p(-22, 158))), props = listOf(Dumbbell(RH))),
        "db_kickback" to Demo(
            listOf(Pose(p(-10, 85), 25f, rh = p(20, 75), rf = p(0, 7)), Pose(p(-10, 85), 25f, rh = p(-20, 95), rf = p(0, 7))),
            props = listOf(Dumbbell(RH)),
        ),
        "band_pushdown" to Demo(pushdown, props = listOf(Block(58, 0, 66, 210), Band(at(60, 200), RH))),
        "skull_crusher" to Demo(lying, props = bench(-62, 48) + Dumbbell(RH)),
        "cable_pushdown" to Demo(pushdown, props = pulley(42, 215, RH) + Handle(RH)),
        "close_grip_bench" to Demo(benchPress, props = bench(-62, 48) + Plate(RH)),
    )
}
