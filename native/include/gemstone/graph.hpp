#pragma once

#include <algorithm>
#include <any>
#include <cstddef>
#include <cstdint>
#include <exception>
#include <functional>
#include <map>
#include <memory>
#include <mutex>
#include <optional>
#include <set>
#include <thread>
#include <vector>

namespace gemstone::graph {

enum class Kind { Kernel, Memcpy, Memset, Host, Empty, Work, MemAlloc, MemFree, EventRecord, Conditional };

enum class ConditionalType { If, While, Switch };

enum class Outcome {
  Ok,
  InvalidValue,
  InvalidHandle,
  Unsupported,
  Isolation,
  Unmatched,
  TopologyChanged,
  Invalidated,
  NotCapturing,
  Unjoined,
  CapturedEvent
};

using Work = std::function<int32_t()>;

struct Node {
  Kind kind;
  Work work;
  std::vector<Node *> dependencies;
  std::any parameters;
};

inline bool dependsOn(const Node *node, const Node *target) {
  return std::any_of(node->dependencies.begin(), node->dependencies.end(),
                     [&](const Node *parent) { return parent == target || dependsOn(parent, target); });
}

struct Graph {
  std::vector<std::unique_ptr<Node>> nodes;
  std::vector<std::function<void()>> cleanup;

  Graph() = default;
  Graph(const Graph &) = delete;
  Graph &operator=(const Graph &) = delete;
  Graph(Graph &&) noexcept = default;
  Graph &operator=(Graph &&) noexcept = default;
  ~Graph() noexcept {
    for (const auto &release : cleanup)
      if (release) {
        try {
          release();
        } catch (...) {
          std::terminate();
        }
      }
  }

  bool owns(const Node *node) const {
    return std::any_of(nodes.begin(), nodes.end(), [&](const auto &owned) { return owned.get() == node; });
  }

  [[nodiscard]] Graph clone() const {
    Graph copy;
    std::map<const Node *, Node *> copies;
    for (const auto &node : nodes) {
      copy.nodes.push_back(
          std::make_unique<Node>(Node{.kind = node->kind, .work = node->work, .dependencies = {}, .parameters = node->parameters}));
      copies.emplace(node.get(), copy.nodes.back().get());
    }
    for (const auto &node : nodes)
      for (const auto *parent : node->dependencies)
        copies[node.get()]->dependencies.push_back(copies[parent]);
    return copy;
  }
};

struct Conditional {
  ConditionalType type = ConditionalType::If;
  std::vector<std::unique_ptr<Graph>> bodies;
  std::function<int32_t(uint32_t &)> read;
  std::function<int32_t(uint32_t)> write;
  uint32_t defaultValue = 0;
  bool assignDefault = false;
  uint64_t handle = 0;
  std::any extension;
};

template <class Handle>
Outcome add(Graph *graph, Handle *node, Kind kind, const Handle *dependencies, size_t count, Work work, std::any parameters = {}) {
  if (!graph || !node || (count && !dependencies)) return Outcome::InvalidValue;
  std::vector<Node *> parents;
  for (size_t index = 0; index < count; ++index) {
    auto *parent = reinterpret_cast<Node *>(dependencies[index]);
    if (!graph->owns(parent)) return Outcome::InvalidHandle;
    parents.push_back(parent);
  }
  auto owned = std::make_unique<Node>(
      Node{.kind = kind, .work = std::move(work), .dependencies = std::move(parents), .parameters = std::move(parameters)});
  *node = reinterpret_cast<Handle>(owned.get());
  graph->nodes.push_back(std::move(owned));
  return Outcome::Ok;
}

template <class Handle> Outcome connect(Graph *graph, const Handle *from, const Handle *to, size_t count) {
  if (!graph || (count && (!from || !to))) return Outcome::InvalidValue;
  for (size_t index = 0; index < count; ++index) {
    auto *parent = reinterpret_cast<Node *>(from[index]);
    auto *child = reinterpret_cast<Node *>(to[index]);
    if (!graph->owns(parent) || !graph->owns(child)) return Outcome::InvalidHandle;
    if (parent == child || dependsOn(parent, child)) return Outcome::InvalidValue;
    if (std::find(child->dependencies.begin(), child->dependencies.end(), parent) == child->dependencies.end())
      child->dependencies.push_back(parent);
  }
  return Outcome::Ok;
}

/** Writes the nodes, or only the roots, with the query convention of the vendor APIs: a null array asks for the count. */
template <class Handle> Outcome list(const Graph &graph, Handle *nodes, size_t *count, bool roots) {
  if (!count) return Outcome::InvalidValue;
  std::vector<Handle> found;
  for (const auto &node : graph.nodes)
    if (!roots || node->dependencies.empty()) found.push_back(reinterpret_cast<Handle>(node.get()));
  if (!nodes) {
    *count = found.size();
    return Outcome::Ok;
  }
  const auto written = std::min(*count, found.size());
  std::copy_n(found.begin(), written, nodes);
  *count = written;
  return Outcome::Ok;
}

template <class Handle> void listDependencies(const Node &node, Handle *dependencies, size_t *count) {
  const auto total = node.dependencies.size();
  if (!dependencies) {
    *count = total;
    return;
  }
  for (size_t index = 0; index < *count; ++index)
    dependencies[index] = index < total ? reinterpret_cast<Handle>(node.dependencies[index]) : nullptr;
  *count = std::min(*count, total);
}

template <class Handle, class Destructor> class UserObjects {
  struct Object {
    void *data;
    Destructor destroy;
    uint64_t references;
  };

  std::mutex mutex;
  std::map<Handle, Object> live;
  std::map<const void *, std::map<Handle, uint64_t>> holders;
  uintptr_t next = 1;

  void releaseLocked(Handle object, uint64_t count, std::vector<Object> &dead) {
    const auto found = live.find(object);
    if (found == live.end() || count > found->second.references) return;
    found->second.references -= count;
    if (found->second.references != 0) return;
    dead.push_back(found->second);
    live.erase(found);
    for (auto &[_, held] : holders)
      held.erase(object);
  }

  static void destroy(const std::vector<Object> &dead) {
    for (const auto &object : dead)
      object.destroy(object.data);
  }

public:
  Handle create(void *data, Destructor destructor, unsigned references) {
    std::scoped_lock const guard(mutex);
    auto *const object = reinterpret_cast<Handle>(next++);
    live.emplace(object, Object{.data = data, .destroy = destructor, .references = references});
    return object;
  }

  void retain(Handle object, unsigned count) {
    std::scoped_lock const guard(mutex);
    if (const auto found = live.find(object); found != live.end()) found->second.references += count;
  }

  void release(Handle object, unsigned count) {
    std::vector<Object> dead;
    {
      std::scoped_lock const guard(mutex);
      releaseLocked(object, count, dead);
    }
    destroy(dead);
  }

  void hold(const void *holder, Handle object, unsigned count, bool owned) {
    std::scoped_lock const guard(mutex);
    const auto found = live.find(object);
    if (found == live.end()) return;
    if (!owned) found->second.references += count;
    holders[holder][object] += count;
  }

  void drop(const void *holder, Handle object, unsigned count) {
    std::vector<Object> dead;
    {
      std::scoped_lock const guard(mutex);
      const auto held = holders[holder].find(object);
      const auto found = live.find(object);
      if (held == holders[holder].end() || found == live.end() || count > found->second.references) return;
      held->second -= std::min<uint64_t>(held->second, count);
      if (held->second == 0) holders[holder].erase(held);
      releaseLocked(object, count, dead);
    }
    destroy(dead);
  }

  void releaseHolder(const void *holder) {
    std::vector<Object> dead;
    {
      std::scoped_lock const guard(mutex);
      const auto held = holders.extract(holder);
      if (held.empty()) return;
      for (const auto &[object, count] : held.mapped())
        releaseLocked(object, count, dead);
    }
    destroy(dead);
  }

  void shareHolder(const void *original, const void *copy) {
    std::scoped_lock const guard(mutex);
    const auto held = holders.find(original);
    if (held == holders.end()) return;
    for (const auto &[object, count] : held->second)
      if (const auto found = live.find(object); found != live.end()) {
        ++found->second.references;
        holders[copy][object] = 1;
      }
  }
};

struct Exec {
  struct Step {
    const Node *source;
    Kind kind;
    std::vector<size_t> dependencies;
    Work work;
    std::any parameters;
  };
  std::vector<Step> steps;
  std::vector<Work> resets;

  static Exec instantiate(const Graph &graph) {
    Exec exec;
    std::map<const Node *, size_t> emitted;
    for (const auto &node : graph.nodes)
      exec.emit(emitted, node.get(), exec.resets);
    return exec;
  }

  Outcome replaceKernel(const Node *node, Work work) {
    for (auto &step : steps) {
      if (step.source != node) continue;
      if (step.kind != Kind::Kernel) return Outcome::InvalidHandle;
      step.work = std::move(work);
      return Outcome::Ok;
    }
    return Outcome::InvalidHandle;
  }

  Outcome update(const Graph &graph) {
    auto updated = instantiate(graph);
    const auto compatible = steps.size() == updated.steps.size()
                            && std::equal(steps.begin(), steps.end(), updated.steps.begin(), [](const auto &lhs, const auto &rhs) {
                                 return lhs.kind == rhs.kind && lhs.dependencies == rhs.dependencies;
                               });
    if (!compatible) return Outcome::TopologyChanged;
    for (size_t index = 0; index < steps.size(); ++index) {
      steps[index].source = updated.steps[index].source;
      steps[index].work = std::move(updated.steps[index].work);
      steps[index].parameters = std::move(updated.steps[index].parameters);
    }
    resets = std::move(updated.resets);
    return Outcome::Ok;
  }

private:
  static Work conditionalWork(std::shared_ptr<Conditional> conditional, std::shared_ptr<std::vector<Exec>> bodies) {
    return [conditional = std::move(conditional), bodies = std::move(bodies)] -> int32_t {
      const auto read = [&conditional](uint32_t &value) -> int32_t {
        if (!conditional->read) {
          value = 0;
          return 0;
        }
        return conditional->read(value);
      };
      const auto run = [&bodies](size_t index) -> int32_t {
        if (index >= bodies->size()) return 0;
        for (const auto &step : (*bodies)[index].steps)
          if (step.work)
            if (const int32_t status = step.work(); status != 0) return status;
        return 0;
      };
      uint32_t value = 0;
      switch (conditional->type) {
        case ConditionalType::If:
          if (const int32_t status = read(value); status != 0) return status;
          return run(value != 0 ? 0 : 1);
        case ConditionalType::While:
          for (;;) {
            if (const int32_t status = read(value); status != 0) return status;
            if (value == 0) return 0;
            if (const int32_t status = run(0); status != 0) return status;
          }
        case ConditionalType::Switch:
          if (const int32_t status = read(value); status != 0) return status;
          return value < bodies->size() ? run(value) : 0;
      }
      return 0;
    };
  }

  size_t emit(std::map<const Node *, size_t> &emitted, const Node *node, std::vector<Work> &resets) {
    if (const auto found = emitted.find(node); found != emitted.end()) return found->second;
    std::vector<size_t> dependencies;
    dependencies.reserve(node->dependencies.size());
    for (const auto *parent : node->dependencies)
      dependencies.push_back(emit(emitted, parent, resets));
    Work work = node->work;
    if (node->kind == Kind::Conditional)
      if (const auto *conditional = std::any_cast<std::shared_ptr<Conditional>>(&node->parameters); conditional && *conditional) {
        if ((*conditional)->assignDefault && (*conditional)->write) {
          auto write = (*conditional)->write;
          const auto value = (*conditional)->defaultValue;
          resets.emplace_back([write = std::move(write), value] -> int32_t { return write(value); });
        }
        auto bodies = std::make_shared<std::vector<Exec>>();
        bodies->reserve((*conditional)->bodies.size());
        for (const auto &body : (*conditional)->bodies) {
          Exec bodyExec;
          std::map<const Node *, size_t> bodyEmitted;
          for (const auto &bodyNode : body->nodes)
            bodyExec.emit(bodyEmitted, bodyNode.get(), resets);
          bodies->push_back(std::move(bodyExec));
        }
        work = conditionalWork(*conditional, std::move(bodies));
      }
    steps.push_back({.source = node,
                     .kind = node->kind,
                     .dependencies = std::move(dependencies),
                     .work = std::move(work),
                     .parameters = node->parameters});
    return emitted[node] = steps.size() - 1;
  }
};

inline thread_local Work *recordSink = nullptr;

struct Recording {
  explicit Recording(Work &target) { recordSink = &target; }
  ~Recording() { recordSink = nullptr; }
  Recording(const Recording &) = delete;
  Recording &operator=(const Recording &) = delete;
};

inline bool divert(Work &work) {
  if (!recordSink) return false;
  *recordSink = std::move(work);
  return true;
}

enum class CaptureMode { Global, ThreadLocal, Relaxed };

template <class Stream, class Event> class Captures {
public:
  struct Info {
    uint64_t id{};
    Graph *graph{};
    std::vector<Node *> frontier;
    bool invalidated{};
  };

  bool record(Stream stream, Kind kind, Work &work, std::any parameters = {}) {
    std::scoped_lock const lock(mutex);
    const auto capture = captures.find(stream);
    if (capture == captures.end()) return false;
    append(*capture->second, stream, kind, std::move(work), std::move(parameters));
    return true;
  }

  Outcome begin(Stream stream, CaptureMode mode, bool blocking) { return begin(stream, mode, blocking, nullptr, nullptr, 0); }

  Outcome begin(Stream stream, CaptureMode mode, bool blocking, Graph *target, Node *const *dependencies, size_t count) {
    std::scoped_lock const lock(mutex);
    if (captures.contains(stream)) return Outcome::Unsupported;
    auto session = std::make_shared<Session>();
    session->origin = stream;
    session->mode = mode;
    session->blocking = blocking;
    session->owner = std::this_thread::get_id();
    if (target) {
      for (size_t index = 0; index < count; ++index)
        if (!target->owns(dependencies[index])) return Outcome::InvalidHandle;
      session->graph = target;
      for (size_t index = 0; index < count; ++index)
        session->frontier[stream].push_back(dependencies[index]);
    } else {
      session->ownedGraph = std::make_unique<Graph>();
      session->graph = session->ownedGraph.get();
    }
    captures.emplace(stream, std::move(session));
    return Outcome::Ok;
  }

  Outcome end(Stream stream, Graph *&result) {
    std::scoped_lock const lock(mutex);
    const auto capture = captures.find(stream);
    if (capture == captures.end()) return Outcome::NotCapturing;
    const auto session = capture->second;
    if (session->origin != stream) {
      session->invalidated = true;
      return Outcome::Unmatched;
    }
    std::erase_if(captures, [&](const auto &entry) { return entry.second == session; });
    std::erase_if(events, [&](const auto &entry) { return entry.second.session == session; });
    if (session->invalidated) return Outcome::Invalidated;
    if (joinedWorkPending(*session)) return Outcome::Unjoined;
    result = session->graph;
    session->ownedGraph.release();
    return Outcome::Ok;
  }

  /** Nothing if the stream is not capturing, in which case the event no longer carries a capture. */
  std::optional<Outcome> recordEvent(Event event, Stream stream, bool external = false) {
    std::scoped_lock const lock(mutex);
    const auto capture = captures.find(stream);
    if (capture == captures.end()) {
      events.erase(event);
      return std::nullopt;
    }
    if (external) append(*capture->second, stream, Kind::EventRecord, {}, std::any(event));
    events.insert_or_assign(event, Recorded{capture->second, stream, capture->second->frontier[stream], external});
    return Outcome::Ok;
  }

  /** Nothing if neither the stream nor the event belongs to a capture; otherwise the stream joins the event's session. */
  std::optional<Outcome> waitEvent(Stream stream, Event event) {
    std::scoped_lock const lock(mutex);
    const auto recorded = events.find(event);
    const auto capture = captures.find(stream);
    if (recorded == events.end() && capture == captures.end()) return std::nullopt;
    if (recorded == events.end()) return Outcome::Unsupported;
    if (capture != captures.end() && capture->second != recorded->second.session) return Outcome::Isolation;
    auto &session = recorded->second.session;
    auto &frontier = session->frontier[stream];
    frontier.insert(frontier.end(), recorded->second.frontier.begin(), recorded->second.frontier.end());
    captures.emplace(stream, session);
    return Outcome::Ok;
  }

  bool invalidate(const std::vector<Stream> &streams, Event event = {}) {
    std::scoped_lock const lock(mutex);
    bool conflict = false;
    for (const auto &stream : streams)
      if (const auto capture = captures.find(stream); capture != captures.end()) {
        capture->second->invalidated = true;
        conflict = true;
      }
    if (const auto recorded = events.find(event); recorded != events.end()) {
      recorded->second.session->invalidated = true;
      conflict = true;
    }
    return conflict;
  }

  /** Invalidates the capture that recorded the event, including relaxed captures. */
  std::optional<Outcome> invalidateEvent(Event event) {
    std::scoped_lock const lock(mutex);
    const auto recorded = events.find(event);
    if (recorded == events.end()) return std::nullopt;
    recorded->second.session->invalidated = true;
    return recorded->second.external ? Outcome::Unsupported : Outcome::CapturedEvent;
  }

  /** Invalidates the captures that a capture-unsafe call from this thread, in the given thread mode, would corrupt. */
  bool prohibit(CaptureMode threadMode) {
    std::scoped_lock const lock(mutex);
    if (threadMode == CaptureMode::Relaxed) return false;
    const auto self = std::this_thread::get_id();
    bool conflict = false;
    for (const auto &entry : captures) {
      const auto &session = entry.second;
      if (session->mode == CaptureMode::Relaxed) continue;
      if (session->owner != self && !(session->mode == CaptureMode::Global && threadMode == CaptureMode::Global)) continue;
      session->invalidated = true;
      conflict = true;
    }
    return conflict;
  }

  void forget(Event event) {
    std::scoped_lock const lock(mutex);
    events.erase(event);
  }

  bool capturing(Stream stream) {
    std::scoped_lock const lock(mutex);
    return captures.contains(stream);
  }

  bool implicitlyCapturing() {
    std::scoped_lock const lock(mutex);
    return std::any_of(captures.begin(), captures.end(), [](const auto &entry) { return entry.second->blocking; });
  }

  bool active() {
    std::scoped_lock const lock(mutex);
    return std::any_of(captures.begin(), captures.end(), [self = std::this_thread::get_id()](const auto &entry) {
      return entry.second->mode == CaptureMode::Global || entry.second->owner == self;
    });
  }

  bool owns(const Node *node) {
    std::scoped_lock const lock(mutex);
    return std::any_of(captures.begin(), captures.end(), [&](const auto &entry) { return entry.second->graph->owns(node); });
  }

  std::optional<Outcome> updateDependencies(Stream stream, Node *const *dependencies, size_t count, bool replace) {
    std::scoped_lock const lock(mutex);
    const auto capture = captures.find(stream);
    if (capture == captures.end()) return std::nullopt;
    const auto &graph = *capture->second->graph;
    if (count > graph.nodes.size() || (count && !dependencies)) return Outcome::InvalidValue;
    if (!std::all_of(dependencies, dependencies + count, [&](const Node *node) { return graph.owns(node); })) return Outcome::InvalidValue;
    auto &frontier = capture->second->frontier[stream];
    if (replace) frontier.clear();
    for (size_t index = 0; index < count; ++index)
      if (std::find(frontier.begin(), frontier.end(), dependencies[index]) == frontier.end()) frontier.push_back(dependencies[index]);
    return Outcome::Ok;
  }

  std::optional<Info> info(Stream stream) {
    std::scoped_lock const lock(mutex);
    const auto capture = captures.find(stream);
    if (capture == captures.end()) return std::nullopt;
    return Info{static_cast<uint64_t>(reinterpret_cast<uintptr_t>(capture->second.get())), capture->second->graph,
                capture->second->frontier[stream], capture->second->invalidated};
  }

private:
  struct Session {
    Graph *graph{};
    std::unique_ptr<Graph> ownedGraph;
    Stream origin{};
    CaptureMode mode = CaptureMode::Global;
    bool blocking = false;
    std::thread::id owner;
    std::map<Stream, std::vector<Node *>> frontier;
    bool invalidated = false;
  };

  struct Recorded {
    std::shared_ptr<Session> session;
    Stream source;
    std::vector<Node *> frontier;
    bool external = false;
  };

  static void append(Session &session, Stream stream, Kind kind, Work work, std::any parameters) {
    auto &frontier = session.frontier[stream];
    auto node = std::make_unique<Node>(Node{kind, std::move(work), frontier, std::move(parameters)});
    frontier = {node.get()};
    session.graph->nodes.push_back(std::move(node));
  }

  static bool joinedWorkPending(Session &session) {
    std::set<const Node *> reached;
    std::vector<Node *> pending = session.frontier[session.origin];
    while (!pending.empty()) {
      auto *node = pending.back();
      pending.pop_back();
      if (!reached.insert(node).second) continue;
      pending.insert(pending.end(), node->dependencies.begin(), node->dependencies.end());
    }
    return std::any_of(session.frontier.begin(), session.frontier.end(), [&](const auto &entry) {
      if (entry.first == session.origin) return false;
      return std::any_of(entry.second.begin(), entry.second.end(), [&](const Node *node) { return !reached.contains(node); });
    });
  }

  std::mutex mutex;
  std::map<Stream, std::shared_ptr<Session>> captures;
  std::map<Event, Recorded> events;
};

} // namespace gemstone::graph
