package net.kurobako.gemstone.profile

/** The packed records a [[ProfileRecorder]] writes and a [[ProfileStream]] replays. Each starts with a header whose low
  * four bits are its tag.
  */
private object ProfileRecords {
  inline val IssueTag: 1L        = 1L
  inline val AccessTag: 2L       = 2L
  inline val AsyncTag: 3L        = 3L
  inline val TransitionTag: 4L   = 4L
  inline val ScalarAccessTag: 5L = 5L
  inline val BranchTag: 6L       = 6L
  val BeginsBit: Long            = 1L << 28
  val StructuralBit: Long        = 1L << 29
  val TakenBit: Long             = 1L << 4

  /** How many longs the record that `header` starts takes. */
  def recordLength(header: Long): Int = (header & 0xfL) match {
    case IssueTag                                => 5 + ((header >>> 4) & 0xffL).toInt
    case AccessTag | ScalarAccessTag | BranchTag => 2
    case AsyncTag                                => 3
    case _                                       => 1
  }
}
