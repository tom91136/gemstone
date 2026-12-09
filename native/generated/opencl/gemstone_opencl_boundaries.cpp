/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <gemstone/boundary.hpp>

#include "gemstone_opencl_boundaries.h"

extern "C" {
cl_int gemstone_boundary_clBuildProgram(cl_program p0, cl_uint p1, const cl_device_id * p2, const char * p3, void (*p4)(cl_program, void *), void * p5) noexcept {
  try { return clBuildProgram(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_kernel gemstone_boundary_clCloneKernel(cl_kernel p0, cl_int * p1) noexcept {
  try { return clCloneKernel(p0, p1); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p1) *p1 = code;
    return {};
  }
}

cl_int gemstone_boundary_clCompileProgram(cl_program p0, cl_uint p1, const cl_device_id * p2, const char * p3, cl_uint p4, const cl_program * p5, const char ** p6, void (*p7)(cl_program, void *), void * p8) noexcept {
  try { return clCompileProgram(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_mem gemstone_boundary_clCreateBuffer(cl_context p0, cl_mem_flags p1, size_t p2, void * p3, cl_int * p4) noexcept {
  try { return clCreateBuffer(p0, p1, p2, p3, p4); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p4) *p4 = code;
    return {};
  }
}

cl_mem gemstone_boundary_clCreateBufferWithProperties(cl_context p0, const cl_mem_properties * p1, cl_mem_flags p2, size_t p3, void * p4, cl_int * p5) noexcept {
  try { return clCreateBufferWithProperties(p0, p1, p2, p3, p4, p5); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p5) *p5 = code;
    return {};
  }
}

cl_command_queue gemstone_boundary_clCreateCommandQueue(cl_context p0, cl_device_id p1, cl_command_queue_properties p2, cl_int * p3) noexcept {
  try { return clCreateCommandQueue(p0, p1, p2, p3); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p3) *p3 = code;
    return {};
  }
}

cl_command_queue gemstone_boundary_clCreateCommandQueueWithProperties(cl_context p0, cl_device_id p1, const cl_queue_properties * p2, cl_int * p3) noexcept {
  try { return clCreateCommandQueueWithProperties(p0, p1, p2, p3); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p3) *p3 = code;
    return {};
  }
}

cl_command_queue gemstone_boundary_clCreateCommandQueueWithPropertiesKHR(cl_context p0, cl_device_id p1, const cl_queue_properties_khr * p2, cl_int * p3) noexcept {
  try { return clCreateCommandQueueWithPropertiesKHR(p0, p1, p2, p3); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p3) *p3 = code;
    return {};
  }
}

cl_context gemstone_boundary_clCreateContext(const cl_context_properties * p0, cl_uint p1, const cl_device_id * p2, void (*p3)(const char *, const void *, size_t, void *), void * p4, cl_int * p5) noexcept {
  try { return clCreateContext(p0, p1, p2, p3, p4, p5); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p5) *p5 = code;
    return {};
  }
}

cl_context gemstone_boundary_clCreateContextFromType(const cl_context_properties * p0, cl_device_type p1, void (*p2)(const char *, const void *, size_t, void *), void * p3, cl_int * p4) noexcept {
  try { return clCreateContextFromType(p0, p1, p2, p3, p4); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p4) *p4 = code;
    return {};
  }
}

cl_mem gemstone_boundary_clCreateImage(cl_context p0, cl_mem_flags p1, const cl_image_format * p2, const cl_image_desc * p3, void * p4, cl_int * p5) noexcept {
  try { return clCreateImage(p0, p1, p2, p3, p4, p5); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p5) *p5 = code;
    return {};
  }
}

cl_mem gemstone_boundary_clCreateImage2D(cl_context p0, cl_mem_flags p1, const cl_image_format * p2, size_t p3, size_t p4, size_t p5, void * p6, cl_int * p7) noexcept {
  try { return clCreateImage2D(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p7) *p7 = code;
    return {};
  }
}

cl_mem gemstone_boundary_clCreateImage3D(cl_context p0, cl_mem_flags p1, const cl_image_format * p2, size_t p3, size_t p4, size_t p5, size_t p6, size_t p7, void * p8, cl_int * p9) noexcept {
  try { return clCreateImage3D(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p9) *p9 = code;
    return {};
  }
}

cl_mem gemstone_boundary_clCreateImageWithProperties(cl_context p0, const cl_mem_properties * p1, cl_mem_flags p2, const cl_image_format * p3, const cl_image_desc * p4, void * p5, cl_int * p6) noexcept {
  try { return clCreateImageWithProperties(p0, p1, p2, p3, p4, p5, p6); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p6) *p6 = code;
    return {};
  }
}

cl_kernel gemstone_boundary_clCreateKernel(cl_program p0, const char * p1, cl_int * p2) noexcept {
  try { return clCreateKernel(p0, p1, p2); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p2) *p2 = code;
    return {};
  }
}

cl_int gemstone_boundary_clCreateKernelsInProgram(cl_program p0, cl_uint p1, cl_kernel * p2, cl_uint * p3) noexcept {
  try { return clCreateKernelsInProgram(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_mem gemstone_boundary_clCreatePipe(cl_context p0, cl_mem_flags p1, cl_uint p2, cl_uint p3, const cl_pipe_properties * p4, cl_int * p5) noexcept {
  try { return clCreatePipe(p0, p1, p2, p3, p4, p5); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p5) *p5 = code;
    return {};
  }
}

cl_program gemstone_boundary_clCreateProgramWithBinary(cl_context p0, cl_uint p1, const cl_device_id * p2, const size_t * p3, const unsigned char ** p4, cl_int * p5, cl_int * p6) noexcept {
  try { return clCreateProgramWithBinary(p0, p1, p2, p3, p4, p5, p6); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p6) *p6 = code;
    return {};
  }
}

cl_program gemstone_boundary_clCreateProgramWithIL(cl_context p0, const void * p1, size_t p2, cl_int * p3) noexcept {
  try { return clCreateProgramWithIL(p0, p1, p2, p3); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p3) *p3 = code;
    return {};
  }
}

cl_program gemstone_boundary_clCreateProgramWithSource(cl_context p0, cl_uint p1, const char ** p2, const size_t * p3, cl_int * p4) noexcept {
  try { return clCreateProgramWithSource(p0, p1, p2, p3, p4); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p4) *p4 = code;
    return {};
  }
}

cl_sampler gemstone_boundary_clCreateSampler(cl_context p0, cl_bool p1, cl_addressing_mode p2, cl_filter_mode p3, cl_int * p4) noexcept {
  try { return clCreateSampler(p0, p1, p2, p3, p4); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p4) *p4 = code;
    return {};
  }
}

cl_sampler gemstone_boundary_clCreateSamplerWithProperties(cl_context p0, const cl_sampler_properties * p1, cl_int * p2) noexcept {
  try { return clCreateSamplerWithProperties(p0, p1, p2); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p2) *p2 = code;
    return {};
  }
}

cl_mem gemstone_boundary_clCreateSubBuffer(cl_mem p0, cl_mem_flags p1, cl_buffer_create_type p2, const void * p3, cl_int * p4) noexcept {
  try { return clCreateSubBuffer(p0, p1, p2, p3, p4); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p4) *p4 = code;
    return {};
  }
}

cl_int gemstone_boundary_clCreateSubDevices(cl_device_id p0, const cl_device_partition_property * p1, cl_uint p2, cl_device_id * p3, cl_uint * p4) noexcept {
  try { return clCreateSubDevices(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_event gemstone_boundary_clCreateUserEvent(cl_context p0, cl_int * p1) noexcept {
  try { return clCreateUserEvent(p0, p1); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p1) *p1 = code;
    return {};
  }
}

void *gemstone_boundary_clDeviceMemAllocINTEL(cl_context p0, cl_device_id p1, const cl_mem_properties_intel * p2, size_t p3, cl_uint p4, cl_int * p5) noexcept {
  try { return clDeviceMemAllocINTEL(p0, p1, p2, p3, p4, p5); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p5) *p5 = code;
    return {};
  }
}

cl_int gemstone_boundary_clEnqueueBarrierWithWaitList(cl_command_queue p0, cl_uint p1, const cl_event * p2, cl_event * p3) noexcept {
  try { return clEnqueueBarrierWithWaitList(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueCopyBuffer(cl_command_queue p0, cl_mem p1, cl_mem p2, size_t p3, size_t p4, size_t p5, cl_uint p6, const cl_event * p7, cl_event * p8) noexcept {
  try { return clEnqueueCopyBuffer(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueCopyBufferRect(cl_command_queue p0, cl_mem p1, cl_mem p2, const size_t * p3, const size_t * p4, const size_t * p5, size_t p6, size_t p7, size_t p8, size_t p9, cl_uint p10, const cl_event * p11, cl_event * p12) noexcept {
  try { return clEnqueueCopyBufferRect(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11, p12); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueCopyBufferToImage(cl_command_queue p0, cl_mem p1, cl_mem p2, size_t p3, const size_t * p4, const size_t * p5, cl_uint p6, const cl_event * p7, cl_event * p8) noexcept {
  try { return clEnqueueCopyBufferToImage(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueCopyImage(cl_command_queue p0, cl_mem p1, cl_mem p2, const size_t * p3, const size_t * p4, const size_t * p5, cl_uint p6, const cl_event * p7, cl_event * p8) noexcept {
  try { return clEnqueueCopyImage(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueCopyImageToBuffer(cl_command_queue p0, cl_mem p1, cl_mem p2, const size_t * p3, const size_t * p4, size_t p5, cl_uint p6, const cl_event * p7, cl_event * p8) noexcept {
  try { return clEnqueueCopyImageToBuffer(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueFillBuffer(cl_command_queue p0, cl_mem p1, const void * p2, size_t p3, size_t p4, size_t p5, cl_uint p6, const cl_event * p7, cl_event * p8) noexcept {
  try { return clEnqueueFillBuffer(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueFillImage(cl_command_queue p0, cl_mem p1, const void * p2, const size_t * p3, const size_t * p4, cl_uint p5, const cl_event * p6, cl_event * p7) noexcept {
  try { return clEnqueueFillImage(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

void *gemstone_boundary_clEnqueueMapBuffer(cl_command_queue p0, cl_mem p1, cl_bool p2, cl_map_flags p3, size_t p4, size_t p5, cl_uint p6, const cl_event * p7, cl_event * p8, cl_int * p9) noexcept {
  try { return clEnqueueMapBuffer(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p9) *p9 = code;
    return {};
  }
}

void *gemstone_boundary_clEnqueueMapImage(cl_command_queue p0, cl_mem p1, cl_bool p2, cl_map_flags p3, const size_t * p4, const size_t * p5, size_t * p6, size_t * p7, cl_uint p8, const cl_event * p9, cl_event * p10, cl_int * p11) noexcept {
  try { return clEnqueueMapImage(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p11) *p11 = code;
    return {};
  }
}

cl_int gemstone_boundary_clEnqueueMarkerWithWaitList(cl_command_queue p0, cl_uint p1, const cl_event * p2, cl_event * p3) noexcept {
  try { return clEnqueueMarkerWithWaitList(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueMemAdviseINTEL(cl_command_queue p0, const void * p1, size_t p2, cl_mem_advice_intel p3, cl_uint p4, const cl_event * p5, cl_event * p6) noexcept {
  try { return clEnqueueMemAdviseINTEL(p0, p1, p2, p3, p4, p5, p6); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueMemFillINTEL(cl_command_queue p0, void * p1, const void * p2, size_t p3, size_t p4, cl_uint p5, const cl_event * p6, cl_event * p7) noexcept {
  try { return clEnqueueMemFillINTEL(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueMemcpyINTEL(cl_command_queue p0, cl_bool p1, void * p2, const void * p3, size_t p4, cl_uint p5, const cl_event * p6, cl_event * p7) noexcept {
  try { return clEnqueueMemcpyINTEL(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueMigrateMemObjects(cl_command_queue p0, cl_uint p1, const cl_mem * p2, cl_mem_migration_flags p3, cl_uint p4, const cl_event * p5, cl_event * p6) noexcept {
  try { return clEnqueueMigrateMemObjects(p0, p1, p2, p3, p4, p5, p6); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueNDRangeKernel(cl_command_queue p0, cl_kernel p1, cl_uint p2, const size_t * p3, const size_t * p4, const size_t * p5, cl_uint p6, const cl_event * p7, cl_event * p8) noexcept {
  try { return clEnqueueNDRangeKernel(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueReadBuffer(cl_command_queue p0, cl_mem p1, cl_bool p2, size_t p3, size_t p4, void * p5, cl_uint p6, const cl_event * p7, cl_event * p8) noexcept {
  try { return clEnqueueReadBuffer(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueReadBufferRect(cl_command_queue p0, cl_mem p1, cl_bool p2, const size_t * p3, const size_t * p4, const size_t * p5, size_t p6, size_t p7, size_t p8, size_t p9, void * p10, cl_uint p11, const cl_event * p12, cl_event * p13) noexcept {
  try { return clEnqueueReadBufferRect(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11, p12, p13); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueReadImage(cl_command_queue p0, cl_mem p1, cl_bool p2, const size_t * p3, const size_t * p4, size_t p5, size_t p6, void * p7, cl_uint p8, const cl_event * p9, cl_event * p10) noexcept {
  try { return clEnqueueReadImage(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueSVMFree(cl_command_queue p0, cl_uint p1, void ** p2, void (*p3)(cl_command_queue, cl_uint, void **, void *), void * p4, cl_uint p5, const cl_event * p6, cl_event * p7) noexcept {
  try { return clEnqueueSVMFree(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueSVMMap(cl_command_queue p0, cl_bool p1, cl_map_flags p2, void * p3, size_t p4, cl_uint p5, const cl_event * p6, cl_event * p7) noexcept {
  try { return clEnqueueSVMMap(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueSVMMemFill(cl_command_queue p0, void * p1, const void * p2, size_t p3, size_t p4, cl_uint p5, const cl_event * p6, cl_event * p7) noexcept {
  try { return clEnqueueSVMMemFill(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueSVMMemcpy(cl_command_queue p0, cl_bool p1, void * p2, const void * p3, size_t p4, cl_uint p5, const cl_event * p6, cl_event * p7) noexcept {
  try { return clEnqueueSVMMemcpy(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueSVMMigrateMem(cl_command_queue p0, cl_uint p1, const void ** p2, const size_t * p3, cl_mem_migration_flags p4, cl_uint p5, const cl_event * p6, cl_event * p7) noexcept {
  try { return clEnqueueSVMMigrateMem(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueSVMUnmap(cl_command_queue p0, void * p1, cl_uint p2, const cl_event * p3, cl_event * p4) noexcept {
  try { return clEnqueueSVMUnmap(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueTask(cl_command_queue p0, cl_kernel p1, cl_uint p2, const cl_event * p3, cl_event * p4) noexcept {
  try { return clEnqueueTask(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueUnmapMemObject(cl_command_queue p0, cl_mem p1, void * p2, cl_uint p3, const cl_event * p4, cl_event * p5) noexcept {
  try { return clEnqueueUnmapMemObject(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueWriteBuffer(cl_command_queue p0, cl_mem p1, cl_bool p2, size_t p3, size_t p4, const void * p5, cl_uint p6, const cl_event * p7, cl_event * p8) noexcept {
  try { return clEnqueueWriteBuffer(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueWriteBufferRect(cl_command_queue p0, cl_mem p1, cl_bool p2, const size_t * p3, const size_t * p4, const size_t * p5, size_t p6, size_t p7, size_t p8, size_t p9, const void * p10, cl_uint p11, const cl_event * p12, cl_event * p13) noexcept {
  try { return clEnqueueWriteBufferRect(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11, p12, p13); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clEnqueueWriteImage(cl_command_queue p0, cl_mem p1, cl_bool p2, const size_t * p3, const size_t * p4, size_t p5, size_t p6, const void * p7, cl_uint p8, const cl_event * p9, cl_event * p10) noexcept {
  try { return clEnqueueWriteImage(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clFinish(cl_command_queue p0) noexcept {
  try { return clFinish(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clFlush(cl_command_queue p0) noexcept {
  try { return clFlush(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetCommandQueueInfo(cl_command_queue p0, cl_command_queue_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetCommandQueueInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetContextInfo(cl_context p0, cl_context_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetContextInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetDeviceAndHostTimer(cl_device_id p0, cl_ulong * p1, cl_ulong * p2) noexcept {
  try { return clGetDeviceAndHostTimer(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetDeviceIDs(cl_platform_id p0, cl_device_type p1, cl_uint p2, cl_device_id * p3, cl_uint * p4) noexcept {
  try { return clGetDeviceIDs(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetDeviceInfo(cl_device_id p0, cl_device_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetDeviceInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetEventInfo(cl_event p0, cl_event_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetEventInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetEventProfilingInfo(cl_event p0, cl_profiling_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetEventProfilingInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

void *gemstone_boundary_clGetExtensionFunctionAddress(const char * p0) noexcept {
  try { return clGetExtensionFunctionAddress(p0); } catch (...) { return {}; }
}

void *gemstone_boundary_clGetExtensionFunctionAddressForPlatform(cl_platform_id p0, const char * p1) noexcept {
  try { return clGetExtensionFunctionAddressForPlatform(p0, p1); } catch (...) { return {}; }
}

cl_int gemstone_boundary_clGetHostTimer(cl_device_id p0, cl_ulong * p1) noexcept {
  try { return clGetHostTimer(p0, p1); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetImageInfo(cl_mem p0, cl_image_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetImageInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetImageRequirementsInfoEXT(cl_context p0, const cl_mem_properties * p1, cl_mem_flags p2, const cl_image_format * p3, const cl_image_desc * p4, cl_image_requirements_info_ext p5, size_t p6, void * p7, size_t * p8) noexcept {
  try { return clGetImageRequirementsInfoEXT(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetKernelArgInfo(cl_kernel p0, cl_uint p1, cl_kernel_arg_info p2, size_t p3, void * p4, size_t * p5) noexcept {
  try { return clGetKernelArgInfo(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetKernelInfo(cl_kernel p0, cl_kernel_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetKernelInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetKernelSubGroupInfo(cl_kernel p0, cl_device_id p1, cl_kernel_sub_group_info p2, size_t p3, const void * p4, size_t p5, void * p6, size_t * p7) noexcept {
  try { return clGetKernelSubGroupInfo(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetKernelSubGroupInfoKHR(cl_kernel p0, cl_device_id p1, cl_kernel_sub_group_info p2, size_t p3, const void * p4, size_t p5, void * p6, size_t * p7) noexcept {
  try { return clGetKernelSubGroupInfoKHR(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetKernelSuggestedLocalWorkSizeKHR(cl_command_queue p0, cl_kernel p1, cl_uint p2, const size_t * p3, const size_t * p4, size_t * p5) noexcept {
  try { return clGetKernelSuggestedLocalWorkSizeKHR(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetKernelWorkGroupInfo(cl_kernel p0, cl_device_id p1, cl_kernel_work_group_info p2, size_t p3, void * p4, size_t * p5) noexcept {
  try { return clGetKernelWorkGroupInfo(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetMemAllocInfoINTEL(cl_context p0, const void * p1, cl_mem_info_intel p2, size_t p3, void * p4, size_t * p5) noexcept {
  try { return clGetMemAllocInfoINTEL(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetMemObjectInfo(cl_mem p0, cl_mem_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetMemObjectInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetPipeInfo(cl_mem p0, cl_pipe_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetPipeInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetPlatformIDs(cl_uint p0, cl_platform_id * p1, cl_uint * p2) noexcept {
  try { return clGetPlatformIDs(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetPlatformInfo(cl_platform_id p0, cl_platform_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetPlatformInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetProgramBuildInfo(cl_program p0, cl_device_id p1, cl_program_build_info p2, size_t p3, void * p4, size_t * p5) noexcept {
  try { return clGetProgramBuildInfo(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetProgramInfo(cl_program p0, cl_program_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetProgramInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetSamplerInfo(cl_sampler p0, cl_sampler_info p1, size_t p2, void * p3, size_t * p4) noexcept {
  try { return clGetSamplerInfo(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clGetSupportedImageFormats(cl_context p0, cl_mem_flags p1, cl_mem_object_type p2, cl_uint p3, cl_image_format * p4, cl_uint * p5) noexcept {
  try { return clGetSupportedImageFormats(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

void *gemstone_boundary_clHostMemAllocINTEL(cl_context p0, const cl_mem_properties_intel * p1, size_t p2, cl_uint p3, cl_int * p4) noexcept {
  try { return clHostMemAllocINTEL(p0, p1, p2, p3, p4); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p4) *p4 = code;
    return {};
  }
}

void *gemstone_boundary_clIcdGetFunctionAddressForPlatformKHR(cl_platform_id p0, const char * p1) noexcept {
  try { return clIcdGetFunctionAddressForPlatformKHR(p0, p1); } catch (...) { return {}; }
}

cl_int gemstone_boundary_clIcdGetPlatformIDsKHR(cl_uint p0, cl_platform_id * p1, cl_uint * p2) noexcept {
  try { return clIcdGetPlatformIDsKHR(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clIcdSetPlatformDispatchDataKHR(cl_platform_id p0, void * p1) noexcept {
  try { return clIcdSetPlatformDispatchDataKHR(p0, p1); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_program gemstone_boundary_clLinkProgram(cl_context p0, cl_uint p1, const cl_device_id * p2, const char * p3, cl_uint p4, const cl_program * p5, void (*p6)(cl_program, void *), void * p7, cl_int * p8) noexcept {
  try { return clLinkProgram(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p8) *p8 = code;
    return {};
  }
}

cl_int gemstone_boundary_clMemBlockingFreeINTEL(cl_context p0, void * p1) noexcept {
  try { return clMemBlockingFreeINTEL(p0, p1); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clMemFreeINTEL(cl_context p0, void * p1) noexcept {
  try { return clMemFreeINTEL(p0, p1); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clReleaseCommandQueue(cl_command_queue p0) noexcept {
  try { return clReleaseCommandQueue(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clReleaseContext(cl_context p0) noexcept {
  try { return clReleaseContext(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clReleaseDevice(cl_device_id p0) noexcept {
  try { return clReleaseDevice(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clReleaseEvent(cl_event p0) noexcept {
  try { return clReleaseEvent(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clReleaseKernel(cl_kernel p0) noexcept {
  try { return clReleaseKernel(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clReleaseMemObject(cl_mem p0) noexcept {
  try { return clReleaseMemObject(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clReleaseProgram(cl_program p0) noexcept {
  try { return clReleaseProgram(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clReleaseSampler(cl_sampler p0) noexcept {
  try { return clReleaseSampler(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clRetainCommandQueue(cl_command_queue p0) noexcept {
  try { return clRetainCommandQueue(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clRetainContext(cl_context p0) noexcept {
  try { return clRetainContext(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clRetainDevice(cl_device_id p0) noexcept {
  try { return clRetainDevice(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clRetainEvent(cl_event p0) noexcept {
  try { return clRetainEvent(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clRetainKernel(cl_kernel p0) noexcept {
  try { return clRetainKernel(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clRetainMemObject(cl_mem p0) noexcept {
  try { return clRetainMemObject(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clRetainProgram(cl_program p0) noexcept {
  try { return clRetainProgram(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clRetainSampler(cl_sampler p0) noexcept {
  try { return clRetainSampler(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

void *gemstone_boundary_clSVMAlloc(cl_context p0, cl_svm_mem_flags p1, size_t p2, cl_uint p3) noexcept {
  try { return clSVMAlloc(p0, p1, p2, p3); } catch (...) { return {}; }
}

void gemstone_boundary_clSVMFree(cl_context p0, void * p1) noexcept {
  try { clSVMFree(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

cl_int gemstone_boundary_clSetCommandQueueProperty(cl_command_queue p0, cl_command_queue_properties p1, cl_bool p2, cl_command_queue_properties * p3) noexcept {
  try { return clSetCommandQueueProperty(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetContextDestructorCallback(cl_context p0, void (*p1)(cl_context, void *), void * p2) noexcept {
  try { return clSetContextDestructorCallback(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetDefaultDeviceCommandQueue(cl_context p0, cl_device_id p1, cl_command_queue p2) noexcept {
  try { return clSetDefaultDeviceCommandQueue(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetEventCallback(cl_event p0, cl_int p1, void (*p2)(cl_event, cl_int, void *), void * p3) noexcept {
  try { return clSetEventCallback(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetKernelArg(cl_kernel p0, cl_uint p1, size_t p2, const void * p3) noexcept {
  try { return clSetKernelArg(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetKernelArgMemPointerINTEL(cl_kernel p0, cl_uint p1, const void * p2) noexcept {
  try { return clSetKernelArgMemPointerINTEL(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetKernelArgSVMPointer(cl_kernel p0, cl_uint p1, const void * p2) noexcept {
  try { return clSetKernelArgSVMPointer(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetKernelExecInfo(cl_kernel p0, cl_kernel_exec_info p1, size_t p2, const void * p3) noexcept {
  try { return clSetKernelExecInfo(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetMemObjectDestructorCallback(cl_mem p0, void (*p1)(cl_mem, void *), void * p2) noexcept {
  try { return clSetMemObjectDestructorCallback(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetProgramReleaseCallback(cl_program p0, void (*p1)(cl_program, void *), void * p2) noexcept {
  try { return clSetProgramReleaseCallback(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetProgramSpecializationConstant(cl_program p0, cl_uint p1, size_t p2, const void * p3) noexcept {
  try { return clSetProgramSpecializationConstant(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clSetUserEventStatus(cl_event p0, cl_int p1) noexcept {
  try { return clSetUserEventStatus(p0, p1); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

void *gemstone_boundary_clSharedMemAllocINTEL(cl_context p0, cl_device_id p1, const cl_mem_properties_intel * p2, size_t p3, cl_uint p4, cl_int * p5) noexcept {
  try { return clSharedMemAllocINTEL(p0, p1, p2, p3, p4, p5); } catch (...) {
    const auto code = gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES);
    if (p5) *p5 = code;
    return {};
  }
}

cl_int gemstone_boundary_clUnloadCompiler() noexcept {
  try { return clUnloadCompiler(); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clUnloadPlatformCompiler(cl_platform_id p0) noexcept {
  try { return clUnloadPlatformCompiler(p0); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}

cl_int gemstone_boundary_clWaitForEvents(cl_uint p0, const cl_event * p1) noexcept {
  try { return clWaitForEvents(p0, p1); } catch (...) { return gemstone::boundary::failure<cl_int>(CL_OUT_OF_HOST_MEMORY, CL_OUT_OF_RESOURCES); }
}




}
