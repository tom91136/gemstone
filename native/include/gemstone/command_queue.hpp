#pragma once

#include <algorithm>
#include <chrono>
#include <condition_variable>
#include <deque>
#include <functional>
#include <map>
#include <memory>
#include <mutex>
#include <optional>
#include <thread>
#include <utility>
#include <vector>

#include <stdint.h>
#ifdef __linux__
  #include <sys/prctl.h>
#endif

#include <aspartame/vector.hpp>

namespace gemstone {

/** Saturating steady-clock deadline `nanoseconds` from now. */
inline std::chrono::steady_clock::time_point deadlineAfter(uint64_t nanoseconds) {
  const auto now = std::chrono::steady_clock::now();
  const auto room = std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::steady_clock::time_point::max() - now).count();
  return std::cmp_greater_equal(nanoseconds, room) ? std::chrono::steady_clock::time_point::max()
                                                   : now + std::chrono::nanoseconds(nanoseconds);
}

/** Narrows the calling thread's timer slack for its lifetime; the 50 us default wakes timed waits well past their deadline. */
class TightTimerSlack {
public:
  TightTimerSlack() {
#ifdef __linux__
    if (previous > 1) prctl(PR_SET_TIMERSLACK, 1UL, 0UL, 0UL, 0UL);
#endif
  }
  ~TightTimerSlack() {
#ifdef __linux__
    if (previous > 1) prctl(PR_SET_TIMERSLACK, static_cast<unsigned long>(previous), 0UL, 0UL, 0UL);
#endif
  }
  TightTimerSlack(const TightTimerSlack &) = delete;
  TightTimerSlack &operator=(const TightTimerSlack &) = delete;

private:
#ifdef __linux__
  int previous = prctl(PR_GET_TIMERSLACK, 0UL, 0UL, 0UL, 0UL);
#endif
};

/** Waits for `ready` at most `nanoseconds`; false when the deadline passed first. */
template <class Ready>
bool waitWithin(std::condition_variable &changed, std::unique_lock<std::mutex> &lock, uint64_t nanoseconds, Ready &&ready) {
  const TightTimerSlack slack;
  return changed.wait_until(lock, deadlineAfter(nanoseconds), std::forward<Ready>(ready));
}

// A bounded pool executes independent streams. Completion handles retain event
// dependencies; legacy/default-stream ordering is explicit in the dependency graph.
// Workers start with the first submission.
class CommandQueue {
  struct Completion {
    bool done = false;
    bool join = false;
    int32_t status = 0;
    std::chrono::steady_clock::time_point finished;
    std::vector<std::shared_ptr<Completion>> dependencies;
  };

public:
  using Ticket = std::shared_ptr<Completion>;
  // Unordered work waits only for the last ordered submission; ordered work also waits for everything before it.
  enum class Order { Ordered, Unordered };

  explicit CommandQueue(int32_t exceptionStatus) : exceptionStatus(exceptionStatus) {}
  ~CommandQueue() { shutdown(); }

  /** Joins the workers and fails work whose dependencies remain pending. Later work runs on the thread that makes it
   * eligible.
   */
  void shutdown() {
    {
      std::scoped_lock const lock(mutex);
      stopping = true;
    }
    join();
    std::unique_lock lock(mutex);
    drainStopped(lock);
  }
  /** Joins the workers once no work is eligible; the next submission or completion starts them again. */
  void park() {
    {
      std::scoped_lock const lock(mutex);
      parking = true;
    }
    join();
  }
  CommandQueue(const CommandQueue &) = delete;
  CommandQueue &operator=(const CommandQueue &) = delete;

  void configure(const void *stream, bool nonblocking) {
    stream = streamKey(stream);
    std::scoped_lock const lock(mutex);
    streams[stream].nonblocking = nonblocking;
  }
  Ticket submit(const void *stream, std::function<int32_t()> work, std::vector<Ticket> dependencies = {}, Order order = Order::Ordered) {
    std::unique_lock lock(mutex);
    auto ticket = submitLocked(streamKey(stream), std::move(work), std::move(dependencies), order);
    drainStopped(lock);
    return ticket;
  }
  Ticket snapshot(const void *stream) {
    stream = streamKey(stream);
    std::scoped_lock const lock(mutex);
    if (!stream) {
      auto result = std::make_shared<Completion>();
      result->join = true;
      for (const auto &[_, value] : streams)
        if (!value.nonblocking) frontier(value, result->dependencies);
      return result;
    }
    const auto found = streams.find(stream);
    if (found == streams.end()) return {};
    if (found->second.outstanding.empty()) return found->second.tail;
    auto result = std::make_shared<Completion>();
    result->join = true;
    frontier(found->second, result->dependencies);
    return result;
  }
  Ticket snapshotAll() {
    std::scoped_lock const lock(mutex);
    auto result = std::make_shared<Completion>();
    result->join = true;
    for (const auto &[_, value] : streams)
      frontier(value, result->dependencies);
    return result;
  }
  bool ready(const Ticket &ticket) {
    std::scoped_lock const lock(mutex);
    return readyLocked(ticket);
  }
  int32_t query(const Ticket &ticket, int32_t notReady) {
    std::scoped_lock const lock(mutex);
    return readyLocked(ticket) ? statusLocked(ticket, false) : notReady;
  }
  void forget(const void *stream) {
    stream = streamKey(stream);
    std::scoped_lock const lock(mutex);
    streams.erase(stream);
  }
  int32_t wait(const Ticket &ticket) {
    if (onWorker()) return 0; // Queued copies reuse synchronous copy implementations.
    return await(ticket);
  }
  /** Waits at most `nanoseconds`; `UINT64_MAX` waits indefinitely. Empty when the ticket is still pending. */
  std::optional<int32_t> waitFor(const Ticket &ticket, uint64_t nanoseconds) {
    if (onWorker() || nanoseconds == UINT64_MAX) return wait(ticket);
    std::unique_lock lock(mutex);
    if (!waitWithin(changed, lock, nanoseconds, [&] { return readyLocked(ticket); })) return std::nullopt;
    return statusLocked(ticket, true);
  }
  int32_t waitAll() { return onWorker() ? 0 : wait(snapshotAll()); }
  [[nodiscard]] bool onWorker() const { return activeQueue == this; }
  static const void *perThreadStreamKey() { return &perThreadStream(); }

  /** A ticket completed by the host rather than by queued work. */
  static Ticket pending() { return std::make_shared<Completion>(); }
  void complete(const Ticket &ticket, int32_t status) {
    {
      std::unique_lock lock(mutex);
      ticket->status = status;
      ticket->done = true;
      if (!stopping && workers.empty() && eligibleLocked() != jobs.end()) startWorkers();
      drainStopped(lock);
    }
    changed.notify_all();
  }

  /** Runs a wait that may depend on later queued work; another worker covers for this one meanwhile. */
  template <class Wait> decltype(auto) blocking(Wait &&wait) {
    if (!onWorker()) return std::forward<Wait>(wait)();
    {
      std::scoped_lock const lock(mutex);
      if (!stopping && workers.size() - blocked <= Concurrency) workers.emplace_back(&CommandQueue::run, this);
      ++blocked;
    }
    struct Unblock {
      CommandQueue *queue;
      explicit Unblock(CommandQueue *queue) : queue(queue) {}
      Unblock(const Unblock &) = delete;
      Unblock &operator=(const Unblock &) = delete;
      ~Unblock() {
        std::scoped_lock const lock(queue->mutex);
        --queue->blocked;
      }
    } const unblock{this};
    return std::forward<Wait>(wait)();
  }
  /** Like `wait`, but a worker also waits while another covers for it. */
  int32_t waitCovered(const Ticket &ticket) {
    return blocking([&] { return await(ticket); });
  }

  void *createStream(bool nonblocking, const void *domain = nullptr) {
    Stream attributes;
    attributes.nonblocking = nonblocking;
    attributes.domain = domain;
    return create(std::move(attributes));
  }
  void *createLegacy() {
    Stream attributes;
    attributes.legacy = true;
    return create(std::move(attributes));
  }
  /** False for streams this queue did not create, including the special legacy and per-thread streams. A destroyed
   * stream rejects its handle at once, while synchronisation still covers its pending work.
   */
  bool destroyStream(const void *stream) {
    std::scoped_lock const lock(mutex);
    const auto found = streams.find(stream);
    if (found == streams.end() || !found->second.created) return false;
    found->second.created = false;
    found->second.destroyed = true;
    std::erase_if(streams, [](const auto &entry) { return drainedLocked(entry.second); });
    return true;
  }
  bool hasStream(const void *stream) {
    stream = streamKey(stream);
    if (!stream || stream == &perThreadStream()) return true;
    std::scoped_lock const lock(mutex);
    const auto found = streams.find(stream);
    return found != streams.end() && found->second.created;
  }
  bool isNonBlocking(const void *stream) {
    stream = streamKey(stream);
    std::scoped_lock const lock(mutex);
    const auto found = streams.find(stream);
    return found != streams.end() && found->second.nonblocking;
  }
  /** Ids are assigned on first query; empty for destroyed or unknown streams. */
  std::optional<uint64_t> streamId(const void *stream) {
    stream = streamKey(stream);
    std::scoped_lock const lock(mutex);
    if (stream != &perThreadStream()) {
      const auto found = streams.find(stream);
      if (found == streams.end() || !found->second.created) return std::nullopt;
    }
    auto &entry = streams[stream];
    if (!entry.id) entry.id = nextStreamId++;
    return entry.id;
  }

  enum class Elapsed { Measured, Unusable, Pending };
  struct Interval {
    Elapsed state;
    float milliseconds = 0;
  };

  /** Destroys every stream this queue created, keeping its events; queued work keeps its own references. */
  void destroyStreams() {
    std::scoped_lock const lock(mutex);
    std::erase_if(streams, [](const auto &entry) { return entry.second.created; });
  }
  /** Forgets completed work and the statuses it left, after the caller waited for every stream. */
  void forgetCompleted() {
    std::scoped_lock const lock(mutex);
    for (auto &[_, stream] : streams) {
      stream.outstanding.clear();
      stream.tail.reset();
    }
  }

  void *createEvent(bool timing = true) {
    std::scoped_lock const lock(mutex);
    auto *event = mintHandle();
    events.emplace(event, Event{.ticket = {}, .timing = timing});
    return event;
  }
  bool destroyEvent(const void *event) {
    std::scoped_lock const lock(mutex);
    return events.erase(event) == 1;
  }
  bool recordEvent(const void *event, const void *stream, std::function<int32_t()> work = [] { return 0; }) {
    std::unique_lock lock(mutex);
    const auto found = events.find(event);
    if (found == events.end()) return false;
    found->second.ticket = submitLocked(streamKey(stream), std::move(work), {}, Order::Ordered);
    drainStopped(lock);
    return true;
  }
  bool recordContextEvent(const void *event, const std::vector<const void *> &targets) {
    std::scoped_lock const lock(mutex);
    const auto found = events.find(event);
    if (found == events.end()) return false;
    auto joined = std::make_shared<Completion>();
    joined->join = true;
    joined->finished = std::chrono::steady_clock::now();
    for (const auto *target : targets)
      if (const auto stream = streams.find(streamKey(target)); stream != streams.end()) frontier(stream->second, joined->dependencies);
    found->second.ticket = std::move(joined);
    return true;
  }
  /** The completion of the event's latest record; empty when the event is unknown. */
  std::optional<Ticket> eventTicket(const void *event) {
    std::scoped_lock const lock(mutex);
    const auto found = events.find(event);
    if (found == events.end()) return std::nullopt;
    return found->second.ticket;
  }
  /** Time from the completion of `start` to the completion of `stop`; empty when either event is unknown. */
  std::optional<Interval> elapsed(const void *start, const void *stop) {
    std::scoped_lock const lock(mutex);
    const auto first = events.find(start);
    const auto last = events.find(stop);
    if (first == events.end() || last == events.end()) return std::nullopt;
    if (!first->second.timing || !last->second.timing || !first->second.ticket || !last->second.ticket)
      return Interval{.state = Elapsed::Unusable};
    if (!readyLocked(first->second.ticket) || !readyLocked(last->second.ticket)) return Interval{.state = Elapsed::Pending};
    const auto span = finishLocked(last->second.ticket) - finishLocked(first->second.ticket);
    return Interval{.state = Elapsed::Measured, .milliseconds = std::chrono::duration<float, std::milli>(span).count()};
  }
  bool waitEvent(const void *stream, const void *event) {
    std::unique_lock lock(mutex);
    const auto found = events.find(event);
    if (found == events.end()) return false;
    submitLocked(streamKey(stream), [] { return 0; }, {found->second.ticket}, Order::Ordered);
    drainStopped(lock);
    return true;
  }

  /** Workers started by the first submission; blocking waits add covering workers. */
  static constexpr unsigned Concurrency = 2;

private:
  struct Stream {
    Ticket tail;
    std::vector<Ticket> outstanding;
    uint64_t id = 0;
    bool nonblocking = false;
    bool created = false;
    bool destroyed = false;
    bool legacy = false;
    const void *domain = nullptr;
  };
  struct Event {
    Ticket ticket;
    bool timing = true;
  };
  struct Job {
    Ticket ticket;
    std::function<int32_t()> work;
  };
  static const unsigned char &perThreadStream() {
    static thread_local const unsigned char *const perThread = new unsigned char{0};
    return *perThread;
  }
  static const void *streamKey(const void *stream) {
    if (stream == reinterpret_cast<const void *>(uintptr_t{1})) return nullptr;
    if (stream == reinterpret_cast<const void *>(uintptr_t{2})) return &perThreadStream();
    return stream;
  }
  int32_t await(const Ticket &ticket) {
    std::unique_lock lock(mutex);
    changed.wait(lock, [&] { return readyLocked(ticket); });
    return statusLocked(ticket, true);
  }
  void *mintHandle() {
    auto *handle = reinterpret_cast<void *>(static_cast<uintptr_t>(nextHandle));
    nextHandle += 2;
    return handle;
  }
  void *create(Stream attributes) {
    std::scoped_lock const lock(mutex);
    auto *stream = mintHandle();
    attributes.created = true;
    streams.emplace(stream, std::move(attributes));
    return stream;
  }
  // a destroyed stream whose work has completed without a failure left to report
  static bool drainedLocked(const Stream &stream) {
    if (!stream.destroyed) return false;
    std::vector<Ticket> work;
    frontier(stream, work);
    using namespace aspartame;
    return work ^ forall([](const Ticket &ticket) { return readyLocked(ticket) && statusLocked(ticket, false) == 0; });
  }
  static void frontier(const Stream &stream, std::vector<Ticket> &into) {
    if (stream.tail) into.push_back(stream.tail);
    into.insert(into.end(), stream.outstanding.begin(), stream.outstanding.end());
  }
  Ticket submitLocked(const void *stream, std::function<int32_t()> work, std::vector<Ticket> dependencies, Order order) {
    auto &target = streams[stream];
    if (order == Order::Ordered) frontier(target, dependencies);
    else if (target.tail) dependencies.push_back(target.tail);
    if (!stream || target.legacy) {
      for (const auto &[key, value] : streams)
        if (key != stream && !value.nonblocking) frontier(value, dependencies);
    } else if (!target.nonblocking) {
      for (const auto &[key, value] : streams)
        if (target.domain ? key == target.domain : (!key || value.legacy)) frontier(value, dependencies);
    }
    auto ticket = std::make_shared<Completion>();
    ticket->dependencies = std::move(dependencies);
    if (!stopping && workers.empty()) startWorkers();
    jobs.push_back({.ticket = ticket, .work = std::move(work)});
    if (order == Order::Ordered) {
      target.tail = ticket;
      target.outstanding.clear();
    } else {
      std::erase_if(target.outstanding, [](const Ticket &value) { return value->done; });
      target.outstanding.push_back(ticket);
    }
    changed.notify_all();
    return ticket;
  }
  static bool readyLocked(const Ticket &ticket) { return !ticket || ticket->done || (ticket->join && dependenciesReady(ticket)); }
  static bool dependenciesReady(const Ticket &ticket) {
    using namespace aspartame;
    return ticket->dependencies ^ forall(readyLocked);
  }
  static std::chrono::steady_clock::time_point finishLocked(const Ticket &ticket) {
    auto latest = ticket->finished;
    for (const auto &dependency : ticket->dependencies)
      latest = std::max(latest, finishLocked(dependency));
    return latest;
  }
  static int32_t statusLocked(const Ticket &ticket, bool consume) {
    if (!ticket) return 0;
    auto status = ticket->status;
    for (const auto &dependency : ticket->dependencies) {
      const auto error = statusLocked(dependency, consume);
      if (status == 0) status = error;
    }
    if (consume) ticket->status = 0;
    return status;
  }
  std::deque<Job>::iterator eligibleLocked() {
    return std::find_if(jobs.begin(), jobs.end(), [](const Job &job) { return dependenciesReady(job.ticket); });
  }
  // Runs one taken job as a worker, releasing the lock meanwhile.
  void execute(Job job, std::unique_lock<std::mutex> &lock) {
    const int32_t inherited = statusLocked(job.ticket, false);
    lock.unlock();
    const auto *previous = std::exchange(activeQueue, this);
    int32_t status = 0;
    try {
      status = job.work();
    } catch (...) {
      status = exceptionStatus;
    }
    job.work = {};
    activeQueue = previous;
    lock.lock();
    job.ticket->status = status == 0 ? inherited : status;
    job.ticket->finished = std::chrono::steady_clock::now();
    job.ticket->done = true;
    job.ticket->dependencies.clear();
    lock.unlock();
    changed.notify_all();
    lock.lock();
  }
  // Without workers, eligible work runs on the calling thread and the rest can never start.
  void drainStopped(std::unique_lock<std::mutex> &lock) {
    if (!stopping || !workers.empty()) return;
    for (auto next = eligibleLocked(); next != jobs.end(); next = eligibleLocked()) {
      Job job = std::move(*next);
      jobs.erase(next);
      execute(std::move(job), lock);
    }
    auto abandoned = std::exchange(jobs, {});
    for (const auto &job : abandoned) {
      job.ticket->status = exceptionStatus;
      job.ticket->done = true;
      job.ticket->dependencies.clear();
    }
    lock.unlock();
    changed.notify_all();
    abandoned.clear();
    lock.lock();
  }
  void startWorkers() {
    for (unsigned i = 0; i < Concurrency; ++i)
      workers.emplace_back(&CommandQueue::run, this);
  }
  // Clears parking under the lock that finds no workers left, so no unjoined worker can outlive it.
  void join() {
    changed.notify_all();
    for (;;) {
      std::thread worker;
      {
        std::scoped_lock const lock(mutex);
        if (workers.empty()) {
          parking = false;
          return;
        }
        worker = std::move(workers.back());
        workers.pop_back();
      }
      worker.join();
    }
  }
  void run() {
    activeQueue = this;
    std::unique_lock lock(mutex);
    for (;;) {
      // Stopping abandons work that waits on host completions which never arrive.
      changed.wait(lock, [&] { return stopping || parking || eligibleLocked() != jobs.end(); });
      const auto next = eligibleLocked();
      if (next == jobs.end()) return;
      Job job = std::move(*next);
      jobs.erase(next);
      execute(std::move(job), lock);
    }
  }
  inline static thread_local const CommandQueue *activeQueue = nullptr;
  const int32_t exceptionStatus;
  std::mutex mutex;
  std::condition_variable changed;
  std::deque<Job> jobs;
  std::map<const void *, Stream> streams;
  std::map<const void *, Event> events;
  uint64_t nextHandle = 0x400000000;
  uint64_t nextStreamId = 13;
  unsigned blocked = 0;
  bool stopping = false;
  bool parking = false;
  std::vector<std::thread> workers;
};

} // namespace gemstone
