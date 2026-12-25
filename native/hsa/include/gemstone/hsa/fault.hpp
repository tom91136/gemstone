#pragma once

#include <hsa.h>

namespace gemstone::hsa {

using QueueErrorCallback = void (*)(hsa_status_t, hsa_queue_t *, void *);

// both are valid only inside a queue error or system event callback
const char *faultDetail();
// the faulting queue's data when `callback` is its error callback, otherwise null
void *faultData(QueueErrorCallback callback);

} // namespace gemstone::hsa
