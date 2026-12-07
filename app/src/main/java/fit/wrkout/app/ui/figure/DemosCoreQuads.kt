package fit.wrkout.app.ui.figure

internal fun coreQuads(): Map<String, Demo> {
    // Hips a little higher than a strict plank, so the driving knee clears the floor.
    val climb = Pose(p(10, 55), 5.7f, rh = p(60, 2), rf = p(15, 22), lf = p(-65, 18))
    val hang = Pose(p(0, 103), 90f, rh = p(4, 210), rf = p(-5, 19))
    val bar = listOf(Pole(at(4, 210), at(4, 228), 3f), Pad(at(4, 210), 4.5f, metal = true))
    val up = stand()
    val squat = Pose(p(-30, 50), 55f, rh = p(55, 95), rf = p(0, 7))
    val lungeNear = Pose(p(0, 50), 90f, rh = p(3, 45), rf = p(45, 7), lf = p(-45, 17))
    val lungeFar = lungeNear.copy(rf = p(-45, 17), lf = p(45, 7))
    val twist = Pose(
        p(0, 12), 90f, rh = p(-40, 34), lh = p(-40, 34), rf = p(16, 40), lf = p(-16, 40), torsoLen = 36f, straightLegs = true,
    )
    val sled = listOf(Block(-30, 0, 15, 26), Pole(at(-7.7, 30.8), at(-65.2, 79), 9f), Pole(at(30, 40), at(120, 130), 4f))

    return mapOf(
        // ---------- ABS ----------
        "crunch" to Demo(listOf(supine(p(-45, 18)), supine(p(-40, 50), torso = 150, head = -15))),
        "plank" to Demo(listOf(plank(ankle = p(-74, 15), shoulderY = 32) { s -> p(s.x + 30, 5) })),
        "side_plank" to Demo(
            listOf(
                Pose(
                    p(1.07, 33.56), 17.5f, rh = p(54, 3), lh = p(43.6, 121.8), rf = p(-80, 6), lf = p(-82, 15),
                    straightArms = true, straightLegs = true,
                ),
            ),
            View.FRONT,
        ),
        "bicycle_crunch" to Demo(
            listOf(
                supine(p(-40, 50), torso = 150, head = -15, feet = p(40, 40), lf = p(100, 25)),
                supine(p(-40, 50), torso = 150, head = -15, feet = p(100, 25), lf = p(40, 40)),
            ),
            moveMs = 600, holdMs = 100,
        ),
        "dead_bug" to run {
            val a = supine(p(-28, 66), feet = p(62, 52))
            val b = supine(p(-85, 14), lh = p(-28, 66), feet = p(62, 52), lf = p(100, 14))
            val c = supine(p(-28, 66), lh = p(-85, 14), feet = p(100, 14), lf = p(62, 52))
            Demo(listOf(a, b, a, c))
        },
        "leg_raise" to Demo(
            listOf(
                supine(p(25, 4), feet = p(104, 14), point = 40, straightArms = true),
                supine(p(25, 4), feet = p(22, 94), point = 40, straightArms = true),
            ),
        ),
        "russian_twist" to Demo(listOf(twist, twist.copy(rh = p(40, 34), lh = p(40, 34))), View.FRONT, moveMs = 600, holdMs = 120),
        "mountain_climber" to Demo(
            listOf(climb, climb.copy(rf = p(-65, 18), lf = p(15, 22))), moveMs = 380, holdMs = 60, thumb = 0,
        ),
        "flutter_kicks" to Demo(
            listOf(
                supine(p(25, 4), feet = p(102, 30), lf = p(104, 14), point = 30, straightArms = true),
                supine(p(25, 4), feet = p(104, 14), lf = p(102, 30), point = 30, straightArms = true),
            ),
            moveMs = 350, holdMs = 50,
        ),
        "hollow_hold" to Demo(listOf(supine(p(-85, 36), torso = 165, feet = p(103, 26), point = 30))),
        "v_up" to Demo(
            listOf(supine(p(-87, 12), feet = p(104, 10), point = 30), supine(p(35, 75), torso = 135, feet = p(80, 69), point = 30)),
        ),
        "hanging_knee_raise" to Demo(listOf(hang, hang.copy(rf = p(12, 88), lf = p(12, 88))), props = bar),
        "cable_crunch" to Demo(
            listOf(
                Pose(p(0, 48), 80f, rh = p(20, 112), rf = p(-40, 8), point = 90f),
                Pose(p(0, 48), 20f, rh = p(60, 78), rf = p(-40, 8), head = -10f, point = 90f),
            ),
            props = pulley(78, 200, RH) + Handle(RH),
        ),

        // ---------- QUADS ----------
        "bw_squat" to Demo(listOf(up, squat)),
        "lunge" to Demo(listOf(up, lungeNear, up, lungeFar)),
        "reverse_lunge" to Demo(listOf(up, Pose(p(-45, 50), 90f, rh = p(-42, 45), rf = p(0, 7), lf = p(-90, 17)))),
        "wall_sit" to Demo(listOf(Pose(p(-14, 50), 90f, rh = p(20, 58), rf = p(29, 7))), props = listOf(Block(-40, 0, -26, 190))),
        "jump_squat" to Demo(
            listOf(Pose(p(-30, 50), 55f, rh = p(-30, 60), rf = p(0, 7)), Pose(p(0, 115), 90f, rh = p(8, 205), rf = p(0, 30), point = 40f)),
            moveMs = 450, holdMs = 120,
        ),
        "bulgarian_split_squat" to Demo(
            listOf(
                Pose(p(0, 84), 85f, rh = p(6, 82), rf = p(30, 7), lf = p(-55, 55), lPoint = 60f),
                Pose(p(-5, 50), 80f, rh = p(6, 42), rf = p(30, 7), lf = p(-55, 55), lPoint = 60f),
            ),
            props = bench(-82, -38),
        ),
        "pistol_squat" to Demo(
            listOf(
                Pose(p(0, 91), 90f, rh = p(55, 120), rf = p(0, 7), lf = p(20, 20)),
                Pose(p(-25, 30), 60f, rh = p(55, 80), rf = p(0, 7), lf = p(55, 25)),
            ),
            props = listOf(Block(58, 0, 64, 200)),
        ),
        "goblet_squat" to Demo(
            listOf(stand(hands = p(18, 125)), Pose(p(-30, 50), 65f, rh = p(8, 82), rf = p(0, 7))), props = listOf(Dumbbell(RH)),
        ),
        "db_lunge" to Demo(listOf(up, lungeNear), props = listOf(Dumbbell(RH))),
        "db_step_up" to Demo(
            listOf(
                Pose(p(5, 88), 90f, rh = p(8, 82), rf = p(35, 52), lf = p(0, 7)),
                Pose(p(35, 136), 90f, rh = p(38, 130), rf = p(35, 52), lf = p(28, 62)),
            ),
            props = listOf(Block(15, 0, 72, 45), Dumbbell(RH)),
        ),
        "bb_back_squat" to Demo(
            listOf(
                Pose(p(0, 91), 85f, rh = p(-12, 142), rf = p(0, 7), elbows = 1),
                Pose(p(-30, 50), 50f, rh = p(-12, 92), rf = p(0, 7), elbows = 1),
            ),
            props = listOf(Plate(RH, 20f)),
        ),
        "bb_front_squat" to Demo(
            listOf(stand(hands = p(2, 150)), Pose(p(-30, 50), 70f, rh = p(-10.9, 106), rf = p(0, 7))), props = listOf(Plate(RH, 15f)),
        ),
        "leg_press" to Demo(
            listOf(Pose(p(0, 40), 140f, rh = p(5, 38), rf = p(60, 98)), Pose(p(0, 40), 140f, rh = p(5, 38), rf = p(32, 70))),
            props = sled + Pole(RF.off(-13, 21), RF.off(21, -13), 6f, front = true),
        ),
        "leg_extension" to Demo(
            listOf(Pose(p(0, 52), 95f, rh = p(10, 55), rf = p(40, 12)), Pose(p(0, 52), 95f, rh = p(10, 55), rf = p(84, 40))),
            props = listOf(
                Block(-14, 38, 26, 46), Block(-24, 50, -13, 125), Pole(at(6, 0), at(6, 38), 5f),
                Pole(at(43, 52), shinPad(9f), 4f, front = true), Pad(shinPad(9f), 7f),
            ),
            thumb = 0,
        ),
    )
}
