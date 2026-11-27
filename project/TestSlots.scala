import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore

// A test task owns its slot and its adapter together: the permit is taken before the project links and loads its
// frameworks, and returned only after the task, so one project's process cannot overlap another's.
object TestSlots {

  val native = new Semaphore(1)
  val js     = new Semaphore(1)

  private val held     = new ConcurrentHashMap[String, Semaphore]()
  private val adapters = new ConcurrentHashMap[String, () => Unit]()

  def acquire(owner: String, slots: Semaphore): Unit = if (!held.containsKey(owner)) {
    slots.acquire()
    held.put(owner, slots)
  }

  def adopt(owner: String, close: () => Unit): Unit = Option(adapters.put(owner, close)).foreach(_())

  def release(owner: String): Unit =
    try Option(adapters.remove(owner)).foreach(_())
    finally Option(held.remove(owner)).foreach(_.release())

  def releaseAll(): Unit =
    try adapters.keySet.forEach(owner => Option(adapters.remove(owner)).foreach(_()))
    finally held.keySet.forEach(owner => Option(held.remove(owner)).foreach(_.release()))
}
