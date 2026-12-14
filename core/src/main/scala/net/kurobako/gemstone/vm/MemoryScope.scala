package net.kurobako.gemstone.vm

/** How far a memory operation's ordering reaches. The race shadow only distinguishes the scopes that can order accesses
  * of different workgroups, so a system scope reaches as far as a device one and every scope below a workgroup reaches
  * no further than it.
  */
enum MemoryScope(val reach: Int) derives CanEqual {
  case Workgroup extends MemoryScope(GlobalRaceShadow.Workgroup)
  case Cluster   extends MemoryScope(GlobalRaceShadow.Cluster)
  case Device    extends MemoryScope(GlobalRaceShadow.Device)
  case System    extends MemoryScope(GlobalRaceShadow.Device)
}

object MemoryScope {
  def fromReach(reach: Int): MemoryScope = reach match {
    case GlobalRaceShadow.Cluster => Cluster
    case GlobalRaceShadow.Device  => Device
    case _                        => Workgroup
  }
}
