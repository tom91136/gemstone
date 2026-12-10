#pragma once

#include <hsa.h>
#include <stdint.h>

extern "C" hsa_status_t gemstone_hsa_revoke_allocation_access(void *pointer, uint32_t devices);
