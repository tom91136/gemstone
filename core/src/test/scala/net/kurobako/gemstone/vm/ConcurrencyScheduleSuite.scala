package net.kurobako.gemstone.vm

import net.kurobako.gemstone.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class ConcurrencyScheduleSuite extends Suite {

  private def seed(schedule: ConcurrencySchedule): Option[Long] = schedule match {
    case random: ConcurrencySchedule.Random => Some(random.seed)
    case _                                  => None
  }

  test("parses fixed schedules") {
    assertEquals(ConcurrencySchedule.parse(""), Right(ConcurrencySchedule.Fixed))
    assertEquals(ConcurrencySchedule.parse("fixed"), Right(ConcurrencySchedule.Fixed))
    assertEquals(ConcurrencySchedule.parse("  fixed  "), Right(ConcurrencySchedule.Fixed))
  }

  test("parses random schedules with 64-bit integer seeds") {
    assertEquals(ConcurrencySchedule.parse("random:0").toOption.flatMap(seed(_)), Some(0L))
    assertEquals(ConcurrencySchedule.parse("random:1234567890123").toOption.flatMap(seed(_)), Some(1234567890123L))
    assertEquals(ConcurrencySchedule.parse("random:-42").toOption.flatMap(seed(_)), Some(-42L))
    assert(ConcurrencySchedule.parse("random:not-a-number").isLeft)
    assert(ConcurrencySchedule.parse("random:").isLeft)
  }

  test("parses PCT schedules with a seed and a depth") {
    ConcurrencySchedule.parse("pct:123:5") match {
      case Right(pct: ConcurrencySchedule.Pct) =>
        assertEquals(pct.seed, 123L)
        assertEquals(pct.depth, 5)
        assert(pct.seeded)
      case other => fail(s"expected a PCT schedule, found $other")
    }
    assert(ConcurrencySchedule.parse("pct:-7:1").isRight)
  }

  test("rejects malformed PCT schedules") {
    assert(ConcurrencySchedule.parse("pct:123").isLeft)
    assert(ConcurrencySchedule.parse("pct:123:0").isLeft)
    assert(ConcurrencySchedule.parse("pct:x:2").isLeft)
    assert(ConcurrencySchedule.parse("pct:1:2:3").isLeft)
  }

  private def picks(schedule: ConcurrencySchedule, ids: Array[Int], steps: Int): Seq[Int] = (1 to steps).map(_ =>
    ids(schedule.pick(ids, ids.length))
  )

  test("PCT of depth one keeps running the highest priority thread") {
    for (seed <- 0L until 16L) {
      val sequence = picks(ConcurrencySchedule.Pct(seed, 1), Array(0, 1, 2, 3), 64)
      assertEquals(sequence.distinct.size, 1)
    }
  }

  test("PCT switches thread at most once per change point and repeats under one seed") {
    for (seed <- 0L until 64L) {
      val sequence = picks(ConcurrencySchedule.Pct(seed, 3), Array(0, 1, 2), 256)
      assert(sequence.zip(sequence.tail).count { case (a, b) => a != b } <= 2, s"seed $seed: $sequence")
      assertEquals(sequence, picks(ConcurrencySchedule.Pct(seed, 3), Array(0, 1, 2), 256))
    }
  }

  test("PCT demotes each thread below every thread demoted before it") {
    val seeds = (0L until 5000L).filter { seed =>
      val points = ConcurrencySchedule.Pct(seed, 3).changePoints
      points.length == 2 && points(0) < points(1) && points(1) <= 64
    }
    assert(seeds.nonEmpty)
    seeds.foreach { seed =>
      val second   = ConcurrencySchedule.Pct(seed, 3).changePoints(1).toInt
      val sequence = picks(ConcurrencySchedule.Pct(seed, 3), Array(0, 1), second + 1)
      assertNotEquals(sequence(second - 1), sequence.head, s"seed $seed: $sequence")
      assertEquals(sequence(second), sequence.head, s"seed $seed: $sequence")
    }
  }

  test("PCT change points are distinct") {
    for (seed <- 0L until 2000L) {
      val points = ConcurrencySchedule.Pct(seed, 8).changePoints
      assertEquals(points.length, 7)
      assertEquals(points.distinct.length, 7, s"seed $seed: ${points.toSeq}")
    }
  }

  test("PCT starts with different thread priorities under different seeds") {
    val firsts = (0L until 64L).map(seed => picks(ConcurrencySchedule.Pct(seed, 1), Array(0, 1, 2, 3), 1).head).toSet
    assertEquals(firsts, Set(0, 1, 2, 3))
  }

  test("PCT runs a yielding thread after the others") {
    val pct = ConcurrencySchedule.Pct(5L, 1)
    val ids = Array(0, 1, 2)
    val top = ids(pct.pick(ids, ids.length))
    pct.yielded(top)
    assertNotEquals(ids(pct.pick(ids, ids.length)), top)
  }

  test("PCT workgroup and launch schedules are fresh and deterministic") {
    val pct = ConcurrencySchedule.Pct(9L, 2)
    val ids = Array(0, 1, 2)
    assertEquals(
      picks(pct.forWorkgroup(Coordinates(1, 0, 0)), ids, 32),
      picks(pct.forWorkgroup(Coordinates(1, 0, 0)), ids, 32)
    )
    assertEquals(
      (1 to 8).map(_ => pct.forLaunch.choose(100)),
      (1 to 8).map(_ => pct.forLaunch.choose(100))
    )
  }

  test("rejects unknown schedules") {
    assert(ConcurrencySchedule.parse("round-robin").isLeft)
  }

  test("reads schedule from environment map") {
    assertEquals(ConcurrencySchedule.fromEnvironment(Map.empty), Right(ConcurrencySchedule.Fixed))
    assertEquals(
      ConcurrencySchedule.fromEnvironment(Map(environment.Schedule -> "random:777")).toOption.flatMap(seed(_)),
      Some(777L)
    )
    assert(ConcurrencySchedule.fromEnvironment(Map(environment.Schedule -> "garbage")).isLeft)
  }

  test("fixed schedule always chooses candidate zero") {
    for (candidates <- 1 to 10)
      assertEquals(ConcurrencySchedule.Fixed.choose(candidates), 0)
  }

  test("random schedule chooses within bounds and reproduces sequence for same seed") {
    val seed     = 42L
    val run1     = ConcurrencySchedule.Random(seed)
    val run2     = ConcurrencySchedule.Random(seed)
    val choices1 = (1 to 20).map(candidates => run1.choose(candidates))
    val choices2 = (1 to 20).map(candidates => run2.choose(candidates))
    assertEquals(choices1, choices2)
    choices1.zipWithIndex.foreach { case (choice, idx) =>
      val candidates = idx + 1
      assert(choice >= 0 && choice < candidates)
    }
  }

  test("workgroup schedules derive deterministic child seeds") {
    val base   = ConcurrencySchedule.Random(100L)
    val origin = base.forWorkgroup(Coordinates.origin)
    val groupA = base.forWorkgroup(Coordinates(1, 0, 0))
    val groupB = base.forWorkgroup(Coordinates(1, 0, 0))
    val groupC = base.forWorkgroup(Coordinates(0, 1, 0))
    assertEquals(seed(origin), seed(base.forWorkgroup(Coordinates.origin)))
    assertEquals(seed(groupA), seed(groupB))
    assertNotEquals(seed(groupA), seed(groupC))
  }

  test("workgroup schedules do not share generator state between launches") {
    val schedule            = ConcurrencySchedule.Random(100L)
    def choices(): Seq[Int] = {
      val origin = schedule.forWorkgroup(Coordinates.origin)
      (1 to 20).map(candidates => origin.choose(candidates))
    }
    assertEquals(choices(), choices())
  }

  test("launch schedules are fresh per launch and only random schedules seed workgroup order") {
    val random              = ConcurrencySchedule.Random(100L)
    def choices(): Seq[Int] = {
      val launch = random.forLaunch
      (1 to 20).map(candidates => launch.choose(candidates))
    }
    assertEquals(choices(), choices())
    assert(random.seeded)
    assert(!ConcurrencySchedule.Fixed.seeded)
  }
}
