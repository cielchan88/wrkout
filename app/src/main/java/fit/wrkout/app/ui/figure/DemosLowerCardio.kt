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

        "nordic_curl" to run {
            val (pelvis, ang) = line(p(0, 8), Body.THIGH, 60)
            Demo(
                listOf(
                    Pose(p(0, 51), 90f, rh = p(14, 92), rf = p(-40, 12), point = 90f),
                    Pose(pelvis, ang, rh = p(106, 36), rf = p(-40, 12), point = 90f),
                ),
                props = listOf(Pad(at(-38, 21), 6f)), moveMs = 1600,
            )
        },
        "slider_leg_curl" to Demo(
            listOf(supine(p(25, 4), pelvis = p(10, 25), torso = 200, feet = p(90, 8), head = -20, straightArms = true), bridgeUp),
            props = listOf(Strap(RF.off(-7, -5), RF.off(9, -5))),
        ),
        "kb_rdl" to Demo(listOf(up, Pose(p(-22, 86), 20f, rh = p(30, 47), rf = p(0, 7))), props = listOf(Kettlebell(RH))),
        "good_morning" to Demo(
            listOf(
                Pose(p(0, 91), 85f, rh = p(-12, 142), rf = p(0, 7), elbows = 1),
                Pose(p(-22, 86), 15f, rh = p(25, 111), rf = p(0, 7), elbows = 1),
            ),
            props = listOf(Plate(RH, 20f)),
        ),
        // Heels on a chair: the hips lift until shoulders, hips and heels line up.
        "hamstring_bridge" to Demo(
            listOf(
                // Legs nearly straight (reach 0.985) on the floor; at the top the shoulders stay put and
                // the hips rise to an almost straight shoulder-hip-heel line (knees soften to reach 0.965).
                supine(p(20, 4), pelvis = p(20, 10), feet = p(93.5, 50), point = 35, straightArms = true),
                supine(p(20, 4), pelvis = p(12.7, 36), torso = 211.3, feet = p(93.5, 50), head = -31.3, point = 35, straightArms = true),
            ),
            props = bench(78, 110, 45),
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

        "side_leg_raise" to run {
            val lie = Pose(
                p(0, 20), 180f, rh = p(-2, 30), lh = p(-84, 16), rf = p(84, 28), lf = p(84, 10), straightLegs = true, elbows = 1,
            )
            Demo(listOf(lie, lie.copy(rf = p(76, 62))), View.FRONT)
        },
        "curtsy_lunge" to run {
            val top = Pose(p(0, 91), 90f, rh = p(5, 120), lh = p(-5, 120), rf = p(10, 7), lf = p(-10, 7), elbows = 1, straightLegs = true)
            val low = Pose(p(6, 58), 90f, rh = p(11, 87), lh = p(1, 87), rf = p(12, 7), lf = p(30, 14), elbows = 1, straightLegs = true)
            Demo(listOf(top, low, top, low.mirror()), View.FRONT)
        },
        "band_lateral_walk" to Demo(
            listOf(
                Pose(p(0, 80), 90f, rh = p(16, 84), lh = p(-16, 84), rf = p(14, 7), lf = p(-14, 7), elbows = 1),
                Pose(p(0, 80), 90f, rh = p(16, 84), lh = p(-16, 84), rf = p(36, 7), lf = p(-36, 7), elbows = 1),
            ),
            View.FRONT, props = listOf(Band(RK.off(0, -6), LK.off(0, -6))), moveMs = 500, holdMs = 150,
        ),
        "kb_sumo_deadlift" to Demo(
            listOf(
                Pose(p(0, 50), 90f, rh = p(3, 33), lh = p(-3, 33), rf = p(36, 7), lf = p(-36, 7), torsoLen = 38f),
                Pose(p(0, 87), 90f, rh = p(3, 82), lh = p(-3, 82), rf = p(36, 7), lf = p(-36, 7)),
            ),
            View.FRONT, props = listOf(Kettlebell(HANDS)), thumb = 0,
        ),
        "cable_pull_through" to Demo(
            listOf(Pose(p(-20, 82), 20f, rh = p(2, 48), rf = p(0, 7)), stand(hands = p(12, 84))),
            props = pulley(-95, 14, RH) + Handle(RH), thumb = 0,
        ),
        // ---------- CALVES ----------
        "calf_raise" to Demo(calf, props = listOf(step)),
        "db_calf_raise" to Demo(calf, props = listOf(step, Dumbbell(RH))),
        "machine_calf_raise" to Demo(
            calf.map { val h = it.pelvis + p(12, 56); it.copy(rh = h, lh = h) },
            props = listOf(step, Block(-32, 0, -24, 200), Pole(at(-28, 180), NECK.off(-6, 3), 4f), Pad(NECK.off(-6, 3), 7f)),
        ),

        "single_leg_calf_raise" to Demo(
            calf.map { it.copy(rh = p(47, 135), lf = it.pelvis + p(-22, -58), lPoint = 40f) },
            props = listOf(step, Block(50, 0, 60, 215)),
        ),
        "seated_calf_raise" to Demo(
            listOf(
                Pose(p(0, 52), 75f, rh = p(42.9, 56.9), rf = p(45, 7)),
                Pose(p(0, 52), 75f, rh = p(42.2, 68.3), rf = p(49.1, 18.9), point = 50f),
            ),
            props = bench(-40, 22) + Dumbbell(RK.off(0, 8)),
        ),
        "leg_press_calf_raise" to Demo(
            listOf(
                Pose(p(0, 40), 140f, rh = p(5, 38), rf = p(57, 94), point = -10f),
                Pose(p(0, 40), 140f, rh = p(5, 38), rf = p(57, 94), point = 45f),
            ),
            props = legPressSled() + Pole(RT.off(-12, 12.6), RT.off(12, -12.6), 6f, front = true),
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
        "butt_kicks" to Demo(
            listOf(
                Pose(p(0, 93), 90f, rh = p(20, 112), lh = p(-14, 105), rf = p(-30, 58), lf = p(0, 10), point = 40f),
                Pose(p(0, 93), 90f, rh = p(-14, 105), lh = p(20, 112), rf = p(0, 10), lf = p(-30, 58), point = 40f),
            ),
            moveMs = 300, holdMs = 60,
        ),
        "inchworm" to run {
            val fold = Pose(p(-8, 88), -75f, rh = p(30, 3), rf = p(0, 7))
            val out = plank(ankle = p(0, 14), shoulderY = 58) { s -> p(s.x + 2, 2) }
            // Legs stay straight the whole time, as they should in an inchworm.
            val frames = listOf(stand(), fold, out, fold).map { it.copy(straightLegs = true) }
            Demo(frames, moveMs = 750, holdMs = 150, thumb = 1)
        },
        "squat_jacks" to Demo(
            listOf(
                Pose(p(0, 91), 90f, rh = p(5, 120), lh = p(-5, 120), rf = p(8, 7), lf = p(-8, 7), elbows = 1),
                Pose(p(0, 56), 90f, rh = p(5, 86), lh = p(-5, 86), rf = p(38, 7), lf = p(-38, 7), elbows = 1),
            ),
            View.FRONT, moveMs = 380, holdMs = 80,
        ),
        "tuck_jump" to Demo(
            listOf(
                Pose(p(-22, 62), 70f, rh = p(-30, 75), rf = p(0, 7)),
                Pose(p(0, 120), 95f, rh = p(38, 140), rf = p(20, 105), point = 40f),
            ),
            moveMs = 420, holdMs = 100,
        ),
        "shadow_boxing" to run {
            val guard = Pose(p(0, 89), 88f, rh = p(14, 150), lh = p(18, 145), rf = p(22, 7), lf = p(-20, 7))
            Demo(listOf(guard, guard.copy(rh = p(58, 146)), guard, guard.copy(lh = p(58, 146))), moveMs = 220, holdMs = 140, thumb = 1)
        },
    )
}
