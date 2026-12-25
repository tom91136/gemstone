#define _GNU_SOURCE
#include <errno.h>
#include <netdb.h>
#include <stddef.h>
#include <stdint.h>
#include <string.h>
#include <unistd.h>

#include "gemstone_socket.h"

#include <netinet/in.h>
#include <netinet/tcp.h>
#include <sys/socket.h>

#ifdef TCP_KEEPIDLE
  #define GEMSTONE_TCP_KEEPIDLE TCP_KEEPIDLE
#else
  #define GEMSTONE_TCP_KEEPIDLE TCP_KEEPALIVE
#endif

extern int gemstone_tcp_listen(const char *host, int port, const char **error);
extern int gemstone_tcp_port(int fd);
extern int gemstone_tcp_accept(int fd, int idle, int interval, int count);
extern int gemstone_tcp_keepidle(void);
extern int gemstone_tcp_keepintvl(void);
extern int gemstone_tcp_keepcnt(void);

static void setOption(int fd, int level, int option, int value) { setsockopt(fd, level, option, &value, sizeof(value)); }
static void tune(int fd, int idle, int interval, int count) {
  setOption(fd, SOL_SOCKET, SO_KEEPALIVE, 1);
  setOption(fd, IPPROTO_TCP, GEMSTONE_TCP_KEEPIDLE, idle);
  setOption(fd, IPPROTO_TCP, TCP_KEEPINTVL, interval);
  setOption(fd, IPPROTO_TCP, TCP_KEEPCNT, count);
  setOption(fd, IPPROTO_TCP, TCP_NODELAY, 1);
}
static int listening(const struct sockaddr *address, socklen_t size) {
  int fd = gemstone_unix_configured(socket(address->sa_family, SOCK_STREAM, 0));
  if (fd < 0) return fd;
  if (address->sa_family == AF_INET6) {
    int only = 0;
    setsockopt(fd, IPPROTO_IPV6, IPV6_V6ONLY, &only, sizeof(only));
  }
  setOption(fd, SOL_SOCKET, SO_REUSEADDR, 1);
  if (bind(fd, address, size) < 0 || listen(fd, 50) < 0) {
    int error = errno;
    close(fd);
    return -error;
  }
  return fd;
}
static int hasIpv6(void) {
  int fd = socket(AF_INET6, SOCK_STREAM, 0);
  if (fd < 0) return 0;
  close(fd);
  return 1;
}
static struct addrinfo *preferred(struct addrinfo *list) {
  for (struct addrinfo *entry = list; entry; entry = entry->ai_next)
    if (entry->ai_family == AF_INET) return entry;
  return list;
}
int gemstone_tcp_listen(const char *host, int port, const char **error) {
  struct addrinfo hints = {.ai_socktype = SOCK_STREAM};
  struct addrinfo *list = NULL;
  int status = getaddrinfo(host, NULL, &hints, &list);
  if (status != 0) {
    *error = gai_strerror(status);
    return -1;
  }
  struct addrinfo *chosen = preferred(list);
  int any = 0;
  if (chosen->ai_family == AF_INET6) {
    ((struct sockaddr_in6 *)chosen->ai_addr)->sin6_port = htons((uint16_t)port);
  } else {
    struct sockaddr_in *address = (struct sockaddr_in *)chosen->ai_addr;
    address->sin_port = htons((uint16_t)port);
    any = address->sin_addr.s_addr == htonl(INADDR_ANY);
  }
  struct sockaddr_in6 dual = {.sin6_family = AF_INET6, .sin6_port = htons((uint16_t)port), .sin6_addr = IN6ADDR_ANY_INIT};
  int fd = any && hasIpv6() ? listening((const struct sockaddr *)&dual, sizeof(dual)) : listening(chosen->ai_addr, chosen->ai_addrlen);
  freeaddrinfo(list);
  if (fd < 0) *error = strerror(-fd);
  return fd;
}
int gemstone_tcp_port(int fd) {
  struct sockaddr_storage address;
  socklen_t size = sizeof(address);
  if (getsockname(fd, (struct sockaddr *)&address, &size) < 0) return -errno;
  if (address.ss_family == AF_INET6) return ntohs(((const struct sockaddr_in6 *)&address)->sin6_port);
  return ntohs(((const struct sockaddr_in *)&address)->sin_port);
}
int gemstone_tcp_accept(int fd, int idle, int interval, int count) {
  int accepted = gemstone_unix_accept(fd);
  if (accepted >= 0) tune(accepted, idle, interval, count);
  return accepted;
}
int gemstone_tcp_keepidle(void) { return GEMSTONE_TCP_KEEPIDLE; }
int gemstone_tcp_keepintvl(void) { return TCP_KEEPINTVL; }
int gemstone_tcp_keepcnt(void) { return TCP_KEEPCNT; }
