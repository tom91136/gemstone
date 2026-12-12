import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import sbt.*
import sbt.internal.util.MessageOnlyException
import sbt.testing.Fingerprint
import sbt.testing.Framework
import sbt.testing.Runner
import sbt.testing.TaskDef

/** Fails a test run when a suite the build selected produces no result.
  *
  * The expected set is derived from the build's own test definitions, execution options and test filters.
  */
object SuiteWatch {

  final class Selection(initial: Seq[TestOption]) {
    private val filters                            = CopyOnWriteArrayList[Seq[String => Boolean]]()
    private val matched                            = ConcurrentHashMap.newKeySet[String]()
    @volatile private var options: Seq[TestOption] = initial
    @volatile private var matchedRecorded: Boolean = false

    def recordFilters(value: Seq[String => Boolean]): Unit = {
      filters.add(value)
      ()
    }

    def recordMatched(names: Iterable[String]): Unit = {
      matchedRecorded = true
      names.foreach { name =>
        matched.add(name)
        ()
      }
    }

    def expected(defined: Set[String]): Set[String] =
      if (matchedRecorded) matched.toArray(new Array[String](matched.size)).toSet
      else {
        val plain   = options.collect { case Tests.Filter(f) => f }
        val ordered = filters.toArray(new Array[Seq[String => Boolean]](filters.size)).toSeq.flatten ++
          options.collect { case Tests.Filters(fs) => fs }.flatten
        val excluded = options.collect { case Tests.Exclude(names) => names.toSet }.flatten.toSet
        val selected = defined.filter(name => !excluded(name) && plain.forall(f => f(name)))
        if (ordered.isEmpty) selected
        else ordered.flatMap(f => selected.filter(f)).toSet
      }
  }

  private val defined    = ConcurrentHashMap[String, Set[String]]()
  private val selections = ConcurrentHashMap[String, Selection]()

  def recordDefined(project: String, names: Set[String]): Unit = {
    defined.put(project, names)
    ()
  }

  def beginRun(project: String, options: Seq[TestOption]): Unit = {
    selections.put(project, new Selection(options))
    ()
  }

  private def current(project: String): Selection =
    selections.computeIfAbsent(project, _ => new Selection(Nil))

  def recordFilters(
      project: String,
      value: Seq[String] => Seq[String => Boolean]
  ): Seq[String] => Seq[String => Boolean] = args => {
    val filters = value(args)
    current(project).recordFilters(filters)
    filters
  }

  def wrapTasks(project: String, framework: Framework): Framework = new Framework {
    override def name(): String                     = framework.name()
    override def fingerprints(): Array[Fingerprint] = framework.fingerprints()
    override def runner(
        arguments: Array[String],
        remoteArguments: Array[String],
        loader: ClassLoader
    ): Runner = new Runner {
      private val delegate = framework.runner(arguments, remoteArguments, loader)
      override def tasks(taskDefs: Array[TaskDef]): Array[sbt.testing.Task] = {
        current(project).recordMatched(taskDefs.map(_.fullyQualifiedName))
        delegate.tasks(taskDefs)
      }
      override def done(): String              = delegate.done()
      override def args(): Array[String]       = delegate.args()
      override def remoteArgs(): Array[String] = delegate.remoteArgs()
    }
  }

  def checking(project: String, delegate: TestResultLogger): TestResultLogger = new TestResultLogger {
    override def run(log: Logger, results: Tests.Output, taskName: String): Unit = {
      val problem: Option[Throwable] =
        Option(selections.remove(project)) match {
          case None =>
            Some(
              new MessageOnlyException(
                s"the suite check was not set up for this run of $project: no test execution was recorded"
              )
            )
          case Some(selection) =>
            Option(defined.get(project)) match {
              case None =>
                Some(
                  new MessageOnlyException(
                    s"the suite check was not set up for this run of $project: no test universe was recorded"
                  )
                )
              case Some(universe) =>
                val missing = selection.expected(universe).diff(results.events.keySet)
                if (missing.isEmpty) None
                else
                  Some(
                    new MessageOnlyException(
                      s"test suite(s) did not report a result: ${missing.toSeq.sorted.mkString(", ")}. " +
                        "They were defined and selected, so this run cannot be a pass."
                    )
                  )
            }
        }
      val delegateFailure =
        try {
          delegate.run(log, results, taskName)
          None
        } catch {
          case failure: Throwable => Some(failure)
        }
      (problem, delegateFailure) match {
        case (Some(error), Some(failure)) =>
          error.addSuppressed(failure)
          throw error
        case (Some(error), None)   => throw error
        case (None, Some(failure)) => throw failure
        case (None, None)          => ()
      }
    }
  }
}
