#pragma once

#include <hsa.h>
#include <stdint.h>

// Gemstone extension used by the HIP facade to revoke peer access: clears the named device ordinals from the set of
// devices that may access a gemstone-managed allocation. Returns INVALID_ALLOCATION when the pointer is not managed by
// the HSA facade.
extern "C" hsa_status_t gemstone_hsa_revoke_allocation_access(void *pointer, uint32_t devices);
