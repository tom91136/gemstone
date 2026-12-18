package net.kurobako.gemstone.vm

enum MemoryScope(val reach: Int) derives CanEqual {
  case Workgroup extends MemoryScope(GlobalRaceShadow.Workgroup)
  case Cluster   extends MemoryScope(GlobalRaceShadow.Cluster)
  case Device    extends MemoryScope(GlobalRaceShadow.Device)
  case System    extends MemoryScope(GlobalRaceShadow.Device)
}
