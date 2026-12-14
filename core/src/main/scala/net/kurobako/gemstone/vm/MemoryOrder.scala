package net.kurobako.gemstone.vm

/** What a source instruction says of memory order, as one `Int` recorded beside the instruction's source address:
  * whether an access is strong or may be a relaxed atomic, which edges an access or fence gives, and at which scope.
  * Zero names nothing, which an ordinary load or store, and any other instruction, leave it at.
  */
object MemoryOrder {
  inline val Strong             = 1
  inline val Acquire            = 2
  inline val Release            = 4
  inline val Sequential         = 8
  inline val Fence              = 16
  inline val Relaxed            = 32
  private inline val ScopeShift = 6
  private inline val ScopeMask  = 3
  inline val None               = 0

  def code(
      strong: Boolean = false,
      acquire: Boolean = false,
      release: Boolean = false,
      sequential: Boolean = false,
      fence: Boolean = false,
      relaxed: Boolean = false,
      scope: MemoryScope
  ): Int =
    (if (strong) Strong else 0) | (if (acquire) Acquire else 0) | (if (release) Release else 0) |
      (if (sequential) Sequential else 0) | (if (fence) Fence else 0) | (if (relaxed) Relaxed else 0) |
      (scope.ordinal << ScopeShift)

  def strong(scope: MemoryScope): Int  = code(strong = true, scope = scope)
  def relaxed(scope: MemoryScope): Int = code(relaxed = true, scope = scope)
  def acquire(scope: MemoryScope): Int = code(acquire = true, scope = scope)
  def release(scope: MemoryScope): Int = code(release = true, scope = scope)
  def fence(acquire: Boolean, release: Boolean, sequential: Boolean, scope: MemoryScope): Int =
    code(acquire = acquire, release = release, sequential = sequential, fence = true, scope = scope)

  def isStrong(order: Int): Boolean     = (order & Strong) != 0
  def isAcquire(order: Int): Boolean    = (order & Acquire) != 0
  def isRelease(order: Int): Boolean    = (order & Release) != 0
  def isSequential(order: Int): Boolean = (order & Sequential) != 0
  def isFence(order: Int): Boolean      = (order & Fence) != 0
  def isRelaxed(order: Int): Boolean    = (order & Relaxed) != 0

  def scope(order: Int): MemoryScope =
    if (order == None) MemoryScope.Workgroup
    else MemoryScope.fromOrdinal((order >>> ScopeShift) & ScopeMask)
}
