package net.kurobako.gemstone.explorer

import net.kurobako.gemstone.environment
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.ConcurrencyChecks

class ChecksSuite extends Suite {
  test("GEMSTONE_CHECKS selects the explorer's checks") {
    assertEquals(Checks.from(Map.empty), ConcurrencyChecks.Off)
    assertEquals(Checks.from(Map(environment.Checks -> "strict")), ConcurrencyChecks.Off.copy(strict = true))
    assertEquals(
      Checks.from(Map(environment.Checks -> "races,fail")),
      ConcurrencyChecks(races = true, failOnRace = true)
    )
    assertEquals(Checks.from(Map(environment.Checks -> "garbage")), ConcurrencyChecks.Off)
  }
}
