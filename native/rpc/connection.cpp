#include "connection.hpp"

#include <array>
#include <atomic>
#include <charconv>
#include <chrono>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <map>
#include <mutex>
#include <span>
#include <string>
#include <string_view>
#include <system_error>
#include <vector>

#include "gemstone/environment.hpp"
#include "gemstone/file_descriptor.hpp"
#include "gemstone/platform.hpp"
#include "gemstone/trace.hpp"
#include "gemstone_execution_rpc.hpp"

#include "guest_window.hpp"
#include <address_layout.hpp>
#include <environment_keys.hpp>

namespace gemstone::execution {
namespace {
struct OperationTiming {
  uint64_t calls = 0, requestBytes = 0, responseBytes = 0, nanoseconds = 0;
};

class TimingReport {
public:
  static TimingReport *instance() {
    static TimingReport *const report = traceEnabled("rpc", "timing") ? new TimingReport : nullptr;
    return report;
  }

  void record(std::string_view operation, size_t request, size_t response, std::chrono::nanoseconds elapsed) {
    const std::scoped_lock lock(mutex);
    auto &entry = operations[std::string(operation)];
    entry.calls++;
    entry.requestBytes += request;
    entry.responseBytes += response;
    entry.nanoseconds += static_cast<uint64_t>(elapsed.count());
  }

private:
  TimingReport() {
    std::atexit([] { instance()->print(); });
  }

  void print() {
    for (const auto &[name, entry] : operations)
      std::fprintf(stderr, "Gemstone RPC timing: %s calls=%llu request=%llu response=%llu ms=%.2f\n", name.c_str(),
                   static_cast<unsigned long long>(entry.calls), static_cast<unsigned long long>(entry.requestBytes),
                   static_cast<unsigned long long>(entry.responseBytes), static_cast<double>(entry.nanoseconds) / 1e6);
  }

  std::mutex mutex;
  std::map<std::string, OperationTiming> operations;
};

bool ready(platform::Socket socket, platform::SocketEvent event, int timeout) { return platform::waitSocket(socket, event, timeout); }
int socketTimeoutMillis() { return environment::rpcTimeoutSeconds() * 1000; }

platform::Socket openSocket(const platform::SocketAddress &address, int timeout) {
  SocketDescriptor socket(platform::createStreamSocket(address.family));
  if (socket.get() == platform::InvalidSocket) return platform::InvalidSocket;
  if (!platform::connectSocket(socket.get(), address, timeout)) return platform::InvalidSocket;
  if (address.family != platform::SocketFamily::Unix && !platform::setSocketNoDelay(socket.get())) return platform::InvalidSocket;
  return socket.release();
}
platform::Socket openEndpoint(std::string_view endpoint, int timeout, std::string &error) {
  if (endpoint.starts_with("unix:///")) {
    std::string path;
    const auto encoded = endpoint.substr(7);
    for (size_t index = 0; index < encoded.size(); ++index) {
      char byte = encoded[index];
      if (byte == '?' || byte == '#') {
        error = "Unix endpoint must not contain a query or fragment";
        return platform::InvalidSocket;
      }
      if (byte == '%') {
        unsigned value = 0;
        if (index + 2 >= encoded.size()) {
          error = "invalid escaped Unix endpoint";
          return platform::InvalidSocket;
        }
        const char *first = encoded.data() + index + 1;
        const auto parsed = std::from_chars(first, first + 2, value, 16);
        if (parsed.ec != std::errc{} || parsed.ptr != first + 2 || value == 0) {
          error = "invalid escaped Unix endpoint";
          return platform::InvalidSocket;
        }
        byte = static_cast<char>(value);
        index += 2;
      }
      path.push_back(byte);
    }
    const auto address = platform::unixAddress(platform::unixSocketPath(path));
    if (address.size == 0) {
      error = "Unix endpoint path is too long";
      return platform::InvalidSocket;
    }
    return openSocket(address, timeout);
  }
  if (endpoint.starts_with("tcp://")) {
    const auto authority = endpoint.substr(6);
    const auto colon = authority.rfind(':');
    if (colon == std::string_view::npos || authority.find_first_of("/@?#%") != std::string_view::npos) {
      error = "TCP endpoint requires a host and port";
      return platform::InvalidSocket;
    }
    auto host = authority.substr(0, colon);
    if (host.starts_with('[') && host.ends_with(']')) host = host.substr(1, host.size() - 2);
    const auto service = authority.substr(colon + 1);
    unsigned port = 0;
    const auto parsed = std::from_chars(service.data(), service.data() + service.size(), port);
    if (host.empty() || parsed.ec != std::errc{} || parsed.ptr != service.data() + service.size() || port == 0 || port > 65535) {
      error = "invalid TCP endpoint";
      return platform::InvalidSocket;
    }
    const auto addresses = platform::internetAddresses(host, service);
    if (addresses.empty()) {
      error = "cannot resolve Gemstone endpoint";
      return platform::InvalidSocket;
    }
    for (const auto &address : addresses) {
      const auto socket = openSocket(address, timeout);
      if (socket != platform::InvalidSocket) return socket;
    }
    return platform::InvalidSocket;
  }
  error = std::string(environment::RpcEndpoint) + " scheme must be tcp or unix";
  return platform::InvalidSocket;
}
void appendU32(std::vector<uint8_t> &out, uint32_t value) {
  for (int const shift : {24, 16, 8, 0})
    out.push_back(static_cast<uint8_t>(value >> shift));
}
void appendU64(std::vector<uint8_t> &out, uint64_t value) {
  appendU32(out, static_cast<uint32_t>(value >> 32));
  appendU32(out, static_cast<uint32_t>(value));
}
uint32_t readU32(const uint8_t *data) { return (uint32_t{data[0]} << 24) | (uint32_t{data[1]} << 16) | (uint32_t{data[2]} << 8) | data[3]; }
std::atomic<std::chrono::steady_clock::rep> heartbeatTicks{0};
void recordHeartbeat() { heartbeatTicks.store(std::chrono::steady_clock::now().time_since_epoch().count(), std::memory_order_relaxed); }
} // namespace

std::chrono::steady_clock::time_point lastHeartbeat() {
  return std::chrono::steady_clock::time_point(std::chrono::steady_clock::duration(heartbeatTicks.load(std::memory_order_relaxed)));
}

void Connection::poison() {
  socket = SocketDescriptor();
  if (established) poisoned = true;
}
bool Connection::connect() {
  const auto configured = environment::value(environment::RpcEndpoint);
  const std::string endpoint = configured ? *configured : sessionEndpoint;
  if (endpoint.empty()) {
    error = std::string(environment::RpcEndpoint) + " is not set";
    return false;
  }
  if (socket.get() != platform::InvalidSocket && sessionEndpoint == endpoint) return true;
  if (poisoned && sessionEndpoint == endpoint) {
    error = "execution session was lost; create a fresh client and rebuild its state";
    return false;
  }
  if (const auto &window = guest_window::reserveLayout(); !window) {
    error = window.error;
    return false;
  }
  timeoutMillis = socketTimeoutMillis();
  socket = SocketDescriptor(openEndpoint(endpoint, timeoutMillis, error));
  if (socket.get() == platform::InvalidSocket) {
    if (error.empty()) error = "cannot connect to the Gemstone RPC endpoint";
    return false;
  }
  established = true;
  poisoned = false;
  sessionEndpoint = endpoint;
  std::vector<uint8_t> hello;
  appendU32(hello, HelloMagic);
  appendU64(hello, gemstone::address::ReservedBase);
  appendU32(hello, static_cast<uint32_t>(Schema.size()));
  hello.insert(hello.end(), Schema.begin(), Schema.end());
  std::array<uint8_t, 8> reply{};
  if (Schema.size() > MaximumSchemaBytes || !send(hello) || !receive(reply) || readU32(reply.data()) != HelloResponseMagic) {
    poison();
    error = "execution RPC schema negotiation failed";
    return false;
  }
  std::array<uint8_t, 4> messageSize{};
  std::string message;
  if (!receive(messageSize)) {
    poison();
    error = "execution RPC schema negotiation failed";
    return false;
  }
  const auto size = readU32(messageSize.data());
  if (size > MaximumHelloMessageBytes) {
    poison();
    error = "execution RPC schema negotiation failed: hello message too long";
    return false;
  }
  message.resize(size);
  if (size && !receive(std::span(reinterpret_cast<uint8_t *>(message.data()), message.size()))) {
    poison();
    error = "execution RPC schema negotiation failed";
    return false;
  }
  const auto status = readU32(reply.data() + 4);
  if (status != 0) {
    poison();
    error = "execution RPC handshake refused: " + message;
    return false;
  }
  return true;
}
bool Connection::send(std::span<const uint8_t> bytes) {
  while (!bytes.empty()) {
    const auto count = platform::sendNoSignal(socket.get(), bytes.data(), bytes.size());
    const int error = platform::lastSocketError();
    if (count < 0 && platform::socketInterrupted(error)) continue;
    if (count < 0 && platform::socketWouldBlock(error)) {
      if (ready(socket.get(), platform::SocketEvent::Write, timeoutMillis)) continue;
      return false;
    }
    if (count <= 0) return false;
    bytes = bytes.subspan(static_cast<size_t>(count));
  }
  return true;
}
bool Connection::receive(std::span<uint8_t> bytes) {
  while (!bytes.empty()) {
    const auto count = platform::receiveSocket(socket.get(), bytes.data(), bytes.size());
    const int error = platform::lastSocketError();
    if (count < 0 && platform::socketInterrupted(error)) continue;
    if (count < 0 && platform::socketWouldBlock(error)) {
      if (ready(socket.get(), platform::SocketEvent::Read, timeoutMillis)) continue;
      return false;
    }
    if (count <= 0) return false;
    bytes = bytes.subspan(static_cast<size_t>(count));
  }
  return true;
}
bool Connection::exchange(std::string_view operation, std::string_view payload, uint32_t &status, std::vector<uint8_t> &response) {
  auto *const timing = TimingReport::instance();
  const auto begin = timing ? std::chrono::steady_clock::now() : std::chrono::steady_clock::time_point{};
  const bool succeeded = exchangeFrames(operation, payload, status, response);
  if (timing) timing->record(operation, payload.size(), response.size(), std::chrono::steady_clock::now() - begin);
  return succeeded;
}
bool Connection::exchangeFrames(std::string_view operation, std::string_view payload, uint32_t &status, std::vector<uint8_t> &response) {
  error.clear();
  if (operation.empty() || operation.size() > MaximumTagBytes || payload.size() > MaximumPayload) {
    error = "execution request exceeds frame bounds";
    return false;
  }
  if (!connect()) return false;
  std::vector<uint8_t> header;
  header.reserve(RequestHeaderBytes + operation.size());
  appendU32(header, RequestMagic);
  appendU64(header, client);
  appendU64(header, sessionHigh);
  appendU64(header, sessionLow);
  appendU32(header, static_cast<uint32_t>(operation.size()));
  appendU32(header, static_cast<uint32_t>(payload.size()));
  header.insert(header.end(), operation.begin(), operation.end());
  if (!send(header) || !send({reinterpret_cast<const uint8_t *>(payload.data()), payload.size()})) {
    poison();
    error = "execution request transport failed";
    return false;
  }
  std::array<uint8_t, ResponseHeaderBytes> bytes{};
  const std::span<uint8_t> magic(bytes.data(), sizeof(uint32_t));
  bool received = receive(magic);
  while (received && readU32(bytes.data()) == HeartbeatMagic) {
    recordHeartbeat();
    received = receive(magic);
  }
  if (!received || !receive(std::span<uint8_t>(bytes).subspan(sizeof(uint32_t)))) {
    poison();
    error = "execution response transport failed";
    return false;
  }
  status = readU32(bytes.data() + ResponseStatusOffset);
  const uint32_t size = readU32(bytes.data() + ResponsePayloadSizeOffset);
  if (readU32(bytes.data()) != ResponseMagic || status > 1 || size > MaximumPayload) {
    poison();
    error = "execution response header is invalid";
    return false;
  }
  response.resize(size);
  if (!receive(response)) {
    poison();
    error = "execution response body is truncated";
    return false;
  }
  return true;
}
} // namespace gemstone::execution
