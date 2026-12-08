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
    // Arms hang straight; the shoulders (and the weight with them) rise toward the ears.
    val shrug = listOf(front(p(21, 84)).copy(straightArms = true), front(p(21, 91)).copy(straightArms = true, shrug = 7f))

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

        "arm_circles" to run {
            val frames = listOf(90f, 0f, -90f, 180f).map { a -> stand(hands = p(0, 141) + dir(a) * 57f).copy(straightArms = true) }
            Demo(frames, moveMs = 260, holdMs = 0, ease = false, thumb = 1)
        },
        "prone_y_raise" to Demo(
            listOf(
                Pose(p(0, 9), 0f, rh = p(104, 12), rf = p(-85, 9), point = 90f, straightArms = true),
                Pose(p(0, 9), 6f, rh = p(102, 34), rf = p(-85, 9), point = 90f, head = 4f, straightArms = true),
            ),
        ),
        "band_lateral_raise" to Demo(
            listOf(front(p(22, 84)), front(p(73, 138))), View.FRONT, props = listOf(Band(at(10, 4), RH), Band(at(-10, 4), LH)),
        ),
        "arnold_press" to Demo(listOf(stand(hands = p(14, 150)), stand(hands = p(3, 198))), props = listOf(Dumbbell(RH))),
        "kb_press" to Demo(press, props = listOf(Kettlebell(RH))),
        "cable_lateral_raise" to Demo(
            listOf(front(p(22, 84)), front(p(73, 138)).copy(lh = p(-22, 84))), View.FRONT,
            props = listOf(Block(-52, 0, -44, 40), Cable(at(-48, 14), RH, front = true), Handle(RH)),
        ),
        // ---------- TRAPS ----------
        "db_shrug" to Demo(shrug, View.FRONT, props = listOf(Dumbbell(RH), Dumbbell(LH)), moveMs = 700, holdMs = 400),
        "bb_shrug" to Demo(shrug, View.FRONT, props = listOf(FrontBarbell(LH, RH)), moveMs = 700, holdMs = 400),
        "cable_shrug" to Demo(
            shrug, View.FRONT, moveMs = 700, holdMs = 400,
            props = listOf(
                Block(-9, 0, 9, 16), Cable(at(0, 12), RH, front = true), Cable(at(0, 12), LH, front = true),
                Pole(LH.off(-5, 0), RH.off(5, 0), 3f, front = true),
            ),
        ),
        "band_shrug" to Demo(
            shrug, View.FRONT, props = listOf(Band(at(10, 4), RH), Band(at(-10, 4), LH)), moveMs = 700, holdMs = 400,
        ),
        "scapular_pull_up" to run {
            // Arms stay straight and the hands stay on the bar: pulling the shoulders down lifts the body.
            fun hang(pelvisY: Float, shrug: Float) = Pose(
                p(0, pelvisY), 90f, rh = p(27, 212), lh = p(-27, 212), rf = p(8, pelvisY - 84), lf = p(-8, pelvisY - 84),
                straightArms = true, straightLegs = true, shrug = shrug,
            )
            Demo(
                listOf(hang(94.9f, 10f), hang(104.9f, 0f)), View.FRONT, moveMs = 700, holdMs = 400,
                props = listOf(Pole(at(-62, 212), at(62, 212), 4f), Pole(at(-62, 212), at(-62, 236), 4f), Pole(at(62, 212), at(62, 236), 4f)),
            )
        },
        "wall_angel" to Demo(listOf(front(p(46, 162)), front(p(50, 188))), View.FRONT, moveMs = 1100),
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

        "doorway_curl" to Demo(
            listOf(doorLean(133.86, p(52, 150)), doorLean(141.26, p(52, 150))), props = listOf(Block(56, 0, 64, 215)),
        ),
        "towel_curl" to Demo(listOf(stand(hands = p(30, 112))), props = listOf(Strap(at(14, 3), RH))),
        "incline_db_curl" to Demo(
            listOf(Pose(p(0, 52), 130f, rh = p(-29, 33.3), rf = p(55, 7)), Pose(p(0, 52), 130f, rh = p(-20, 88), rf = p(55, 7))),
            props = inclineBench() + Dumbbell(RH),
        ),
        "kb_curl" to Demo(curl, props = listOf(Kettlebell(RH))),
        "zottman_curl" to Demo(curl, props = listOf(Dumbbell(RH)), moveMs = 1100),
        "machine_preacher_curl" to Demo(
            listOf(Pose(p(0, 52), 90f, rh = p(46.5, 66.5), rf = p(42, 7)), Pose(p(0, 52), 90f, rh = p(30.8, 109.7), rf = p(42, 7))),
            props = seat + Pole(at(2, 92), at(30, 64), 9f) + Handle(RH),
        ),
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
        "bw_triceps_ext" to run {
            fun lean(shoulderY: Number): Pose {
                val (pelvis, ang) = line(p(-60, 8), LEG, shoulderY)
                return Pose(pelvis, ang, rh = p(75, 80), rf = p(-60, 8), point = -35f)
            }
            Demo(listOf(lean(112), lean(92)), props = listOf(Block(72, 0, 130, 80)), thumb = 1)
        },
        "band_overhead_ext" to Demo(
            listOf(stand(hands = p(0, 198)), stand(hands = p(-22, 158))), props = listOf(Band(at(-10, 4), RH)),
        ),
        "cable_overhead_ext" to Demo(
            listOf(
                Pose(p(0, 86), 65f, rh = p(11.4, 134.7), rf = p(28, 7), lf = p(-30, 7)),
                Pose(p(0, 86), 65f, rh = p(40.6, 184.9), rf = p(28, 7), lf = p(-30, 7)),
            ),
            props = pulley(-85, 120, RH) + Handle(RH),
        ),
        "machine_dip" to Demo(
            listOf(Pose(p(0, 52), 90f, rh = p(6, 88), rf = p(42, 7)), Pose(p(0, 52), 90f, rh = p(8, 50), rf = p(42, 7))),
            props = seat + Block(-25, 50, -14, 130) + Handle(RH),
        ),
        "kb_overhead_ext" to Demo(listOf(stand(hands = p(0, 198)), stand(hands = p(-22, 158))), props = listOf(Kettlebell(RH))),
    )
}
