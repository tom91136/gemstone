# Pointer addresses

Status: design decided 2026-12-14.

## The mechanism

Every allocation a client creates is registered with its session at the address the client's own process uses
for it (`RegisterAllocationAddress`), and the session resolves that address to the allocation. The address the
kernel sees for such an allocation is therefore the client's address, unchanged, and nothing rewrites pointer
values in memory, arguments or descriptors: a pointer is an ordinary 64-bit native address from the moment the
client writes it to the moment the kernel reads it, and back.

Addresses that no client names keep their reserved guest-window address of the session's layout: graphics
descriptor and decoded-image memory, imported storage before it is mapped, and the synthetic window of an
allocation that has no client address. A kernel may hold such an address, but no client does.

A launch carries no list of pointer candidates, and a completion records none. The client does not scan its
allocations, and the VM does not consult a relocation table on the way to memory.

## What a kernel sees

- Print, compare, hash, store: the client's address for the allocation, stable while it lives. Two pointers into
  one allocation differ exactly as the client's own arithmetic says, because they share a base.
- Atomics on pointers: the 8-byte slot is ordinary data; exchange or compare-and-swap stores the native address.
- Pointers packed in structs, or stored unaligned: the bytes are never inspected, so no alignment or metadata is
  needed to recognise them.
- Pointers split into halves: two 32-bit stores reconstruct the native value, and no relocation has to be
  forgotten or reapplied.
- Pointers in arguments and images: a pointer argument is sent as the allocation and offset the client's own
  table resolves, and descriptor records hold the real address of the texel memory.
- A range freed and used again: a session maps an address to at most one live allocation, and release removes
  the entry, so a new allocation at the same address resolves to the new one.
- Several clients with different layouts: each session belongs to one client and takes that client's layout, so
  its addresses are that client's own. Memory shared through IPC is mapped at each client's address; a raw
  pointer written by one process is meaningful to another only when both mapped it at the same address, the
  same rule as on hardware without a shared UVA. A pointer is never rewritten for another process.
- Data that only looks like a pointer is never changed, because nothing scans memory.

## Uploads and retention

The client still scans its own argument bytes locally, never transmitted and never
rewriting them, to decide which allocations a launch can reach: for a direct kernel the
targets of pointer-bearing parameters, for an indirect kernel every allocation of its own
context. That set is uploaded before the launch and kept alive until it completes, as before.
A host-backed allocation needs no upload for correctness: each completion owns a fresh host
mirror, which fetches bytes from the client on demand, so a host write made before the launch
is what the kernel reads. The upload stays for allocations without host backing, such as
virtual-memory reservations, whose contents only exist in the client until uploaded.

## Cost

The SPIR-V VM no longer probes a relocation map on 8-byte loads, stores, copies or descriptor reads, and the
Level Zero, OpenCL, HSA and CUDA clients no longer scan allocations or argument blocks per launch.
