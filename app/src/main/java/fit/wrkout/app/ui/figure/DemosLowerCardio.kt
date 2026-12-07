package fit.wrkout.app.ui.figure

internal fun lowerCardio(): Map<String, Demo> {
    val up = stand()
    val bridgeUp = supine(p(25, 4), pelvis = p(8.3, 42.1), torso = 220, feet = p(55, 7), head = -40, straightArms = true)
    val quad = Pose(p(0, 50), 11.5f, rh = p(50, 3), rf = p(-40, 8), point = 90f)
    val hydrant = Pose(
        p(0, 50), 90f, rh = p(17, 2), lh = p(-17, 2), rf = p(9, 5), lf = p(-9, 5), torsoLen = 10f,
        straightArms = true, straightLegs = true,
    )
    val thrust = listOf(Pose(p(26, 26.3), 145f, rh = p(26, 40), rf = p(75, 7)), Pose(p(35, 55), 180f, rh = p(35, 69), rf = p(75, 7)))
    val calf = listOf(
        Pose(p(0, 99.2), 90f, rh = p(4, 92), rf = p(0, 14.2), point = -19.8f),
        Pose(p(6.2, 118.9), 90f, rh = p(10, 112), rf = p(6.2, 33.9), point = 55f),
    )
    val step = Block(5, 0, 45, 20)
    val crouch = Pose(p(-10, 38), 20f, rh = p(45, 3), rf = p(0, 7), point = -45f)
    val bear = Pose(p(0, 46), 15f, rh = p(62, 3), lh = p(42, 3), rf = p(-20, 12), lf = p(-5, 12), point = -50f)
    val kick = Pose(p(-12, 58), 0f, rh = p(45, 3), rf = p(-40, 30)) // feet in the air, hips up
    val skate = Pose(p(30, 72), 95f, rh = p(0, 95), lh = p(-30, 120), rf = p(32, 7), lf = p(62, 24))

    return mapOf(
        // ---------- HAMSTRINGS ----------
        "single_leg_rdl" to Demo(
            listOf(
                Pose(p(0, 91), 90f, rh = p(4, 84), rf = p(0, 7), lf = p(-5, 12)),
                Pose(p(-5, 85), 5f, rh = p(46, 33), rf = p(0, 7), lf = p(-90, 78)),
            ),
        ),
        "db_rdl" to Demo(listOf(up, Pose(p(-22, 86), 20f, rh = p(30, 47), rf = p(0, 7))), props = listOf(Dumbbell(RH))),
        "kb_swing" to Demo(
            listOf(Pose(p(-20, 80), 25f, rh = p(-5, 55), rf = p(0, 7)), Pose(p(0, 91), 92f, rh = p(55, 130), rf = p(0, 7))),
            props = listOf(Kettlebell(RH)), moveMs = 600, holdMs = 100,
        ),
        "bb_rdl" to Demo(listOf(up, Pose(p(-22, 86), 20f, rh = p(28, 50), rf = p(0, 7))), props = listOf(Plate(RH))),
        "leg_curl" to Demo(
            listOf(Pose(p(0, 59), 3f, rh = p(72, 52), rf = p(-85, 60)), Pose(p(0, 59), 3f, rh = p(72, 52), rf = p(-20, 100))),
            props = listOf(Pole(at(-40, 0), at(-40, 42)), Pole(at(70, 0), at(70, 42)), Block(-50, 42, 82, 50), Pad(shinPad(-9f), 7f)),
        ),

        // ---------- GLUTES ----------
        "glute_bridge" to Demo(listOf(supine(p(25, 4), feet = p(55, 7), straightArms = true), bridgeUp)),
        "single_leg_bridge" to Demo(
            listOf(
                supine(p(25, 4), feet = p(100, 40), lf = p(55, 7), straightArms = true),
                bridgeUp.copy(rf = p(73.4, 96.7)),
            ),
        ),
        "donkey_kick" to Demo(listOf(quad, quad.copy(rf = p(-43, 92), point = 0f, lPoint = 90f))),
        "fire_hydrant" to Demo(listOf(hydrant, hydrant.copy(rf = p(52, 44))), View.FRONT),
        "db_hip_thrust" to Demo(thrust, props = bench(-60, -12) + Dumbbell(RH)),
        "bb_hip_thrust" to Demo(thrust, props = bench(-60, -12) + Plate(RH)),
        "cable_kickback" to Demo(
            listOf(Pose(p(0, 91), 75f, rh = p(55, 120), rf = p(3, 12), lf = p(0, 7)), Pose(p(0, 91), 75f, rh = p(55, 120), rf = p(-55, 30), lf = p(0, 7))),
            props = listOf(Block(58, 0, 66, 190), Cable(at(62, 12), RF)),
        ),

        // ---------- CALVES ----------
        "calf_raise" to Demo(calf, props = listOf(step)),
        "db_calf_raise" to Demo(calf, props = listOf(step, Dumbbell(RH))),
        "machine_calf_raise" to Demo(
            calf.map { val h = it.pelvis + p(12, 56); it.copy(rh = h, lh = h) },
            props = listOf(step, Block(-32, 0, -24, 200), Pole(at(-28, 180), NECK.off(-6, 3), 4f), Pad(NECK.off(-6, 3), 7f)),
        ),

        // ---------- CARDIO ----------
        "jumping_jacks" to Demo(
            listOf(
                Pose(p(0, 91), 90f, rh = p(22, 84), lh = p(-22, 84), rf = p(6, 7), lf = p(-6, 7)),
                Pose(p(0, 88), 90f, rh = p(20, 196), lh = p(-20, 196), rf = p(38, 9), lf = p(-38, 9)),
            ),
            View.FRONT, moveMs = 380, holdMs = 80,
        ),
        "high_knees" to Demo(
            listOf(
                Pose(p(0, 93), 90f, rh = p(-20, 105), lh = p(25, 130), rf = p(15, 55), lf = p(0, 10), point = 30f),
                Pose(p(0, 93), 90f, rh = p(25, 130), lh = p(-20, 105), rf = p(0, 10), lf = p(15, 55), point = 30f),
            ),
            moveMs = 300, holdMs = 60,
        ),
        "skaters" to Demo(listOf(skate, skate.mirror()), View.FRONT, moveMs = 450, holdMs = 120),
        "burpee" to Demo(
            listOf(
                stand(), crouch, kick, plank(ankle = p(-83, 15), shoulderY = 58) { p(45, 2) }, kick, crouch,
                Pose(p(0, 110), 90f, rh = p(8, 205), rf = p(0, 25), point = 40f),
            ),
            moveMs = 380, holdMs = 90, thumb = 3,
        ),
        "bear_crawl" to Demo(
            listOf(bear, bear.copy(rh = p(42, 3), lh = p(62, 3), rf = p(-5, 12), lf = p(-20, 12))), moveMs = 500, holdMs = 80,
        ),
        "db_thruster" to Demo(
            listOf(Pose(p(-28, 52), 65f, rh = p(-4.9, 106.3), rf = p(0, 7)), stand(hands = p(3, 198))),
            props = listOf(Dumbbell(RH)), moveMs = 700,
        ),
        "rowing_machine" to Demo(
            listOf(Pose(p(25, 30), 70f, rh = p(90, 62), rf = p(72, 30)), Pose(p(-12, 30), 105f, rh = p(0, 65), rf = p(72, 30))),
            props = listOf(
                Pole(at(-45, 20), at(118, 20), 5f), Pole(at(78, 22), at(70, 48), 5f), Pad(at(112, 42), 14f),
                Cable(at(106, 50), RH), Handle(RH), Pole(PELVIS.off(-12, -11), PELVIS.off(12, -11), 6f),
            ),
        ),
    )
}
