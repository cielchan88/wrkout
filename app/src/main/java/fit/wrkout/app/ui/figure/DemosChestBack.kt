package fit.wrkout.app.ui.figure

internal fun chestBack(): Map<String, Demo> {
    val benchPress = listOf(supine(p(-23, 112), pelvis = p(25, 55), feet = p(72, 7)), supine(p(-10, 72), pelvis = p(25, 55), feet = p(72, 7)))
    val hangTop = Pose(p(1.4, 151.2), 95f, rh = p(4, 210), rf = p(-15, 70))
    val hangLow = Pose(p(0, 103), 90f, rh = p(4, 210), rf = p(-12, 20))
    val bar = listOf(Pole(at(4, 210), at(4, 228), 3f), Pad(at(4, 210), 4.5f, metal = true))
    val archerTop = Pose(p(0, 40), 90f, rh = p(44, 4), lh = p(-44, 4), rf = p(9, 30), torsoLen = 16f, legs = false)
    val archerLow = archerTop.copy(pelvis = p(20, 18))
    val incline = inclineBench()
    val inclinePress = listOf(Pose(p(0, 52), 130f, rh = p(-28, 145), rf = p(55, 7)), Pose(p(0, 52), 130f, rh = p(-14, 104), rf = p(55, 7)))

    return mapOf(
        // ---------- CHEST ----------
        "push_up" to pushUp(ankle = p(-68, 15)),
        "knee_push_up" to pushUp(knee = p(-14, 8), handDx = 4),
        "incline_push_up" to pushUp(ankle = p(-44, 12), handY = 47, handDx = 6, props = listOf(Block(48, 0, 112, 45))),
        "wide_push_up" to pushUp(ankle = p(-68, 15), handDx = 4),
        "decline_push_up" to pushUp(ankle = p(-75, 62), props = bench(-100, -50)),
        "archer_push_up" to Demo(listOf(archerTop, archerLow, archerTop, archerLow.mirror()), View.FRONT),
        "db_floor_press" to Demo(
            listOf(supine(p(-28, 66)), supine(p(-15, 30))), props = listOf(Dumbbell(RH)),
        ),
        "db_bench_press" to Demo(benchPress, props = bench(-62, 48) + Dumbbell(RH)),
        "incline_db_press" to Demo(inclinePress, props = incline + Dumbbell(RH)),
        "db_fly" to Demo(
            listOf(
                Pose(p(0, 50), 90f, rh = p(7, 118), lh = p(-7, 118), rf = p(9, 20), torsoLen = 14f, legs = false),
                Pose(p(0, 50), 90f, rh = p(72, 58), lh = p(-72, 58), rf = p(9, 20), torsoLen = 14f, legs = false),
            ),
            View.FRONT, props = listOf(Block(-16, 0, 16, 42), Dumbbell(RH), Dumbbell(LH)),
        ),
        "bb_bench_press" to Demo(benchPress, props = bench(-62, 48) + Plate(RH)),
        "machine_chest_press" to Demo(
            listOf(Pose(p(0, 52), 90f, rh = p(18, 110), rf = p(42, 7)), Pose(p(0, 52), 90f, rh = p(55, 108), rf = p(42, 7))),
            props = listOf(
                Block(-14, 38, 24, 46), Pole(at(5, 0), at(5, 38), 5f), Block(-25, 50, -14, 130),
                Block(86, 0, 94, 165), Pole(RH, at(90, 118), 4f), Handle(RH),
            ),
        ),
        "cable_fly" to Demo(
            listOf(
                Pose(p(0, 91), 90f, rh = p(72, 135), lh = p(-72, 135), rf = p(14, 7), lf = p(-14, 7), straightArms = true),
                Pose(p(0, 91), 90f, rh = p(6, 112), lh = p(-6, 112), rf = p(14, 7), lf = p(-14, 7), straightArms = true),
            ),
            View.FRONT,
            props = listOf(Block(96, 0, 104, 202), Block(-104, 0, -96, 202), Cable(at(100, 190), RH), Cable(at(-100, 190), LH)),
        ),
        "chest_dip" to Demo(
            listOf(Pose(p(-20, 121), 70f, rh = p(0, 110), rf = p(-45, 60)), Pose(p(-33, 92), 60f, rh = p(0, 110), rf = p(-55, 30))),
            props = listOf(Pole(at(-26, 0), at(-26, 110)), Pole(at(26, 0), at(26, 110)), Pole(at(-32, 110), at(32, 110), 5f)),
        ),

        "wall_push_up" to run {
            fun lean(shoulderY: Number): Pose {
                val (pelvis, ang) = line(p(0, 7), LEG, shoulderY)
                return Pose(pelvis, ang, rh = p(99, 128), rf = p(0, 7))
            }
            Demo(listOf(lean(133.9), lean(121.5)), props = listOf(Block(100, 0, 112, 215)), thumb = 0)
        },
        "plyo_push_up" to run {
            val air = plank(ankle = p(-68, 15), shoulderY = 78) { s -> p(s.x + 4, 22) }
            val low = plank(ankle = p(-68, 15), shoulderY = 22) { p(air.rh.x, 2) }
            Demo(listOf(low, air), moveMs = 420, holdMs = 120, thumb = 1)
        },
        "band_chest_press" to Demo(
            listOf(stand(hands = p(12, 128)), stand(hands = p(57, 134))),
            props = listOf(Block(-62, 0, -54, 160), Band(at(-58, 132), RH, front = false)),
        ),
        "kb_floor_press" to Demo(listOf(supine(p(-28, 66)), supine(p(-15, 30))), props = listOf(Kettlebell(RH))),
        "incline_bb_bench" to Demo(inclinePress, props = incline + Plate(RH, 18f)),
        "pec_deck" to run {
            fun seat(h: P) = Pose(
                p(0, 52), 90f, rh = h, lh = P(-h.x, h.y), rf = p(22, 7), lf = p(-22, 7), straightArms = true, straightLegs = true,
            )
            Demo(
                // Hands meet a little below the shoulders: level with them, the arms would point at the viewer.
                listOf(seat(p(68, 100)), seat(p(6, 76))), View.FRONT,
                props = listOf(Block(-14, 38, 14, 46), Pole(at(0, 0), at(0, 38), 5f), Block(-18, 46, 18, 132)),
            )
        },
        // ---------- BACK ----------
        "superman" to Demo(
            listOf(
                Pose(p(0, 9), 0f, rh = p(105, 10), rf = p(-85, 9), point = 90f, straightArms = true),
                Pose(p(0, 9), 12f, rh = p(100, 32), rf = p(-83, 24), point = 90f, head = 5f, straightArms = true),
            ),
        ),
        "reverse_snow_angel" to run {
            val base = Pose(p(0, 50), 0f, rh = p(0, 22), lh = p(0, 78), rf = p(-85, 44), lf = p(-85, 56), straightArms = true, straightLegs = true)
            val t = base.copy(rh = p(55, -22), lh = p(55, 122))
            val up = base.copy(rh = p(106, 26), lh = p(106, 74))
            Demo(listOf(base, t, up, t), View.FRONT, props = listOf(Block(-100, 12, 126, 88)), floor = false, thumb = 1)
        },
        "negative_pull_up" to Demo(listOf(hangTop, hangLow), props = bar, moveMs = 1700, thumb = 0),
        "pull_up" to Demo(listOf(hangLow, hangTop), props = bar),
        "chin_up" to Demo(listOf(hangLow, hangTop), props = bar),
        "band_row" to Demo(
            listOf(Pose(p(0, 89), 90f, rh = p(55, 118), rf = p(0, 7)), Pose(p(0, 89), 90f, rh = p(10, 112), rf = p(0, 7))),
            props = listOf(Block(118, 0, 126, 150), Band(at(120, 118), RH)),
        ),
        "band_pull_apart" to Demo(
            listOf(
                Pose(p(0, 91), 90f, rh = p(8, 134), lh = p(-8, 134), rf = p(12, 7), lf = p(-12, 7), straightArms = true),
                Pose(p(0, 91), 90f, rh = p(72, 136), lh = p(-72, 136), rf = p(12, 7), lf = p(-12, 7), straightArms = true),
            ),
            View.FRONT, props = listOf(Band(RH, LH)),
        ),
        "db_row" to Demo(
            listOf(
                Pose(p(0, 88), 8f, rh = p(50, 40), lh = p(60, 47), rf = p(-15, 7), lf = p(-35, 50)),
                Pose(p(0, 88), 8f, rh = p(20, 85), lh = p(60, 47), rf = p(-15, 7), lf = p(-35, 50)),
            ),
            props = bench(-25, 75) + Dumbbell(RH),
        ),
        "db_bent_row" to Demo(
            listOf(Pose(p(-10, 82), 35f, rh = p(34, 55), rf = p(0, 7)), Pose(p(-10, 82), 35f, rh = p(12, 85), rf = p(0, 7))),
            props = listOf(Dumbbell(RH)),
        ),
        "bb_row" to Demo(
            listOf(Pose(p(-10, 82), 30f, rh = p(36, 52), rf = p(0, 7)), Pose(p(-10, 82), 30f, rh = p(14, 82), rf = p(0, 7))),
            props = listOf(Plate(RH)),
        ),
        "deadlift" to Demo(
            listOf(Pose(p(-30, 62), 21f, rh = p(12, 22), rf = p(0, 7)), stand(hands = p(2, 84))),
            props = listOf(Plate(RH, 22f)), thumb = 0,
        ),
        "lat_pulldown" to Demo(
            listOf(Pose(p(0, 52), 100f, rh = p(0, 158), rf = p(45, 7)), Pose(p(0, 52), 100f, rh = p(8, 118), rf = p(45, 7))),
            props = listOf(
                Block(-18, 38, 22, 46), Pole(at(2, 0), at(2, 38), 5f), Pad(at(38, 63), 7f),
                Pole(at(2, 232), at(2, 250), 4f), Cable(at(2, 232), RH), Pad(RH, 3.5f, metal = true),
            ),
        ),
        "seated_cable_row" to Demo(
            listOf(Pose(p(0, 30), 75f, rh = p(62, 62), rf = p(75, 30)), Pose(p(0, 30), 95f, rh = p(18, 58), rf = p(75, 30))),
            props = listOf(Block(-35, 0, 40, 24), Pole(at(85, 5), at(85, 52), 5f)) + pulley(112, 40, RH) + Handle(RH),
        ),
        "doorway_row" to Demo(
            listOf(doorLean(133.86, p(50, 128)), doorLean(141.67, p(50, 128))), props = listOf(Block(54, 0, 62, 215)),
        ),
        "inverted_row" to run {
            fun row(shoulderY: Number, head: Float = 0f): Pose {
                val (pelvis, ang) = lineBack(p(113, 8), LEG, shoulderY)
                return Pose(pelvis, ang, rh = p(2.6, 68), rf = p(113, 8), head = head)
            }
            Demo(
                listOf(row(19.8), row(58, head = 20f)),
                props = listOf(Pole(at(-88, 0), at(-88, 70), 4f), Pole(at(0, 0), at(0, 70), 4f), Block(-95, 70, 8, 78)),
            )
        },
        "bird_dog" to run {
            val base = Pose(p(0, 50), 11.5f, rh = p(50, 3), rf = p(-40, 8), point = 90f)
            val a = base.copy(rh = p(106, 62), lf = p(-84, 56), lPoint = 60f)
            val b = base.copy(lh = p(106, 62), rf = p(-84, 56), point = 60f, lPoint = 90f)
            Demo(listOf(base, a, base, b), thumb = 1)
        },
        "kb_row" to Demo(
            listOf(Pose(p(-10, 82), 35f, rh = p(34, 55), rf = p(0, 7)), Pose(p(-10, 82), 35f, rh = p(12, 85), rf = p(0, 7))),
            props = listOf(Kettlebell(RH)),
        ),
        "band_lat_pulldown" to Demo(
            listOf(
                Pose(p(0, 91), 90f, rh = p(35, 195), lh = p(-35, 195), rf = p(12, 7), lf = p(-12, 7)),
                Pose(p(0, 91), 90f, rh = p(30, 140), lh = p(-30, 140), rf = p(12, 7), lf = p(-12, 7)),
            ),
            View.FRONT, props = listOf(Block(-6, 226, 6, 236), Band(at(0, 228), RH), Band(at(0, 228), LH)),
        ),
        "straight_arm_pulldown" to Demo(
            listOf(
                Pose(p(-6, 90), 80f, rh = p(48, 178), rf = p(0, 7), straightArms = true),
                Pose(p(-6, 90), 80f, rh = p(16, 85), rf = p(0, 7), straightArms = true),
            ),
            props = pulley(95, 205, RH) + Handle(RH),
        ),
        "machine_row" to Demo(
            listOf(Pose(p(0, 52), 90f, rh = p(56, 96), rf = p(42, 7)), Pose(p(0, 52), 90f, rh = p(6, 88), rf = p(42, 7))),
            props = listOf(
                Block(-14, 38, 24, 46), Pole(at(5, 0), at(5, 38), 5f), Block(13, 68, 24, 104),
                Block(78, 0, 86, 130), Pole(at(82, 60), RH, 4f), Handle(RH),
            ),
        ),
        "back_extension" to run {
            fun ext(torso: Float): Pose {
                val pelvis = p(0, 68); val d = dir(torso); val front = P(d.y, -d.x)
                return Pose(pelvis, torso, rh = pelvis + d * 32f + front * 7f, rf = p(-60, 8), point = -45f)
            }
            Demo(
                listOf(ext(-45f), ext(45f)),
                props = listOf(Pole(at(-74, 0), at(0, 50), 6f), Pad(at(3, 55), 8f), Pad(at(-66, 14), 6f)),
            )
        },
        "renegade_row" to run {
            val base = plank(ankle = p(-74, 15), shoulderY = 66) { s -> p(s.x + 2, 9) }
            val tuck = shoulderOf(base.pelvis, base.torso) + p(-22, -20)
            Demo(listOf(base, base.copy(rh = tuck), base, base.copy(lh = tuck)), props = listOf(Dumbbell(LH), Dumbbell(RH)), thumb = 1)
        },
        "db_pullover" to Demo(
            listOf(
                supine(p(-20, 113), pelvis = p(25, 55), feet = p(72, 7), straightArms = true),
                supine(p(-82, 62), pelvis = p(25, 55), feet = p(72, 7), straightArms = true),
            ),
            props = bench(-62, 48) + Dumbbell(RH),
        ),
    )
}
