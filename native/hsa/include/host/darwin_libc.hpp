#pragma once

#define open darwin_open
#define openat darwin_openat
#include <fcntl.h>
#undef open
#undef openat

#ifndef O_TMPFILE
  #define O_TMPFILE 0x40000000
#endif
