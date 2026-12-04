package net.kurobako.gemstone.isa.nvidia

import net.kurobako.gemstone.vm.GlobalRaceShadow

/** What a source instruction says of memory order, as one `Int` the lowering records beside the instruction's source
  * address: whether an access is strong, which edges an access or fence gives, and at which scope. Zero names nothing,
  * which an ordinary load or store, and any other instruction, leave it at.
  */
private[isa] object MemoryOrder {
  inline val Strong             = 1
  inline val Acquire            = 2
  inline val Release            = 4
  inline val Sequential         = 8
  inline val Fence              = 16
  private inline val ScopeShift = 5

  def code(
      strong: Boolean = false,
      acquire: Boolean = false,
      release: Boolean = false,
      sequential: Boolean = false,
      fence: Boolean = false,
      scope: Int = GlobalRaceShadow.Device
  ): Int =
    (if (strong) Strong else 0) | (if (acquire) Acquire else 0) | (if (release) Release else 0) |
      (if (sequential) Sequential else 0) | (if (fence) Fence else 0) | (scope << ScopeShift)

  inline def scope(code: Int): Int = (code >> ScopeShift) & 3
}
