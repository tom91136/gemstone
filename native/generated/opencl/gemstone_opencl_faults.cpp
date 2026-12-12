/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <boundary_faults.hpp>

#define CL_TARGET_OPENCL_VERSION 300
#define CL_USE_DEPRECATED_OPENCL_1_0_APIS 1
#define CL_USE_DEPRECATED_OPENCL_1_1_APIS 1
#define CL_USE_DEPRECATED_OPENCL_1_2_APIS 1
#define CL_USE_DEPRECATED_OPENCL_2_0_APIS 1
#define CL_USE_DEPRECATED_OPENCL_2_1_APIS 1
#define CL_USE_DEPRECATED_OPENCL_2_2_APIS 1
#include <CL/cl_ext.h>
#include <CL/cl_gl.h>
#include <CL/cl_icd.h>

#ifndef GEMSTONE_FAULT_LABEL
  #error "GEMSTONE_FAULT_LABEL selects the symbol prefix the faulting functions take"
#endif

extern "C" {
cl_int gemstone_fault_clBuildProgram(cl_program, cl_uint, const cl_device_id *, const char *, void (*)(cl_program, void *),
                                     void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clBuildProgram"));
cl_int gemstone_fault_clBuildProgram(cl_program, cl_uint, const cl_device_id *, const char *, void (*)(cl_program, void *), void *) {
  gemstone::fault::raise();
}
cl_kernel gemstone_fault_clCloneKernel(cl_kernel, cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCloneKernel"));
cl_kernel gemstone_fault_clCloneKernel(cl_kernel, cl_int *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clCompileProgram(cl_program, cl_uint, const cl_device_id *, const char *, cl_uint, const cl_program *, const char **,
                                       void (*)(cl_program, void *),
                                       void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCompileProgram"));
cl_int gemstone_fault_clCompileProgram(cl_program, cl_uint, const cl_device_id *, const char *, cl_uint, const cl_program *, const char **,
                                       void (*)(cl_program, void *), void *) {
  gemstone::fault::raise();
}
cl_mem gemstone_fault_clCreateBuffer(cl_context, cl_mem_flags, size_t, void *,
                                     cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateBuffer"));
cl_mem gemstone_fault_clCreateBuffer(cl_context, cl_mem_flags, size_t, void *, cl_int *) { gemstone::fault::raise(); }
cl_mem gemstone_fault_clCreateBufferWithProperties(cl_context, const cl_mem_properties *, cl_mem_flags, size_t, void *,
                                                   cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                        "clCreateBufferWithProperties"));
cl_mem gemstone_fault_clCreateBufferWithProperties(cl_context, const cl_mem_properties *, cl_mem_flags, size_t, void *, cl_int *) {
  gemstone::fault::raise();
}
cl_command_queue gemstone_fault_clCreateCommandQueue(cl_context, cl_device_id, cl_command_queue_properties,
                                                     cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateCommandQueue"));
cl_command_queue gemstone_fault_clCreateCommandQueue(cl_context, cl_device_id, cl_command_queue_properties, cl_int *) {
  gemstone::fault::raise();
}
cl_command_queue gemstone_fault_clCreateCommandQueueWithProperties(cl_context, cl_device_id, const cl_queue_properties *, cl_int *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateCommandQueueWithProperties"));
cl_command_queue gemstone_fault_clCreateCommandQueueWithProperties(cl_context, cl_device_id, const cl_queue_properties *, cl_int *) {
  gemstone::fault::raise();
}
cl_command_queue gemstone_fault_clCreateCommandQueueWithPropertiesKHR(
    cl_context, cl_device_id, const cl_queue_properties_khr *,
    cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateCommandQueueWithPropertiesKHR"));
cl_command_queue gemstone_fault_clCreateCommandQueueWithPropertiesKHR(cl_context, cl_device_id, const cl_queue_properties_khr *, cl_int *) {
  gemstone::fault::raise();
}
cl_context gemstone_fault_clCreateContext(const cl_context_properties *, cl_uint, const cl_device_id *,
                                          void (*)(const char *, const void *, size_t, void *), void *,
                                          cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateContext"));
cl_context gemstone_fault_clCreateContext(const cl_context_properties *, cl_uint, const cl_device_id *,
                                          void (*)(const char *, const void *, size_t, void *), void *, cl_int *) {
  gemstone::fault::raise();
}
cl_context gemstone_fault_clCreateContextFromType(const cl_context_properties *, cl_device_type,
                                                  void (*)(const char *, const void *, size_t, void *), void *,
                                                  cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateContextFromType"));
cl_context gemstone_fault_clCreateContextFromType(const cl_context_properties *, cl_device_type,
                                                  void (*)(const char *, const void *, size_t, void *), void *, cl_int *) {
  gemstone::fault::raise();
}
cl_mem gemstone_fault_clCreateImage(cl_context, cl_mem_flags, const cl_image_format *, const cl_image_desc *, void *,
                                    cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateImage"));
cl_mem gemstone_fault_clCreateImage(cl_context, cl_mem_flags, const cl_image_format *, const cl_image_desc *, void *, cl_int *) {
  gemstone::fault::raise();
}
cl_mem gemstone_fault_clCreateImage2D(cl_context, cl_mem_flags, const cl_image_format *, size_t, size_t, size_t, void *,
                                      cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateImage2D"));
cl_mem gemstone_fault_clCreateImage2D(cl_context, cl_mem_flags, const cl_image_format *, size_t, size_t, size_t, void *, cl_int *) {
  gemstone::fault::raise();
}
cl_mem gemstone_fault_clCreateImage3D(cl_context, cl_mem_flags, const cl_image_format *, size_t, size_t, size_t, size_t, size_t, void *,
                                      cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateImage3D"));
cl_mem gemstone_fault_clCreateImage3D(cl_context, cl_mem_flags, const cl_image_format *, size_t, size_t, size_t, size_t, size_t, void *,
                                      cl_int *) {
  gemstone::fault::raise();
}
cl_mem gemstone_fault_clCreateImageWithProperties(cl_context, const cl_mem_properties *, cl_mem_flags, const cl_image_format *,
                                                  const cl_image_desc *, void *,
                                                  cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateImageWithProperties"));
cl_mem gemstone_fault_clCreateImageWithProperties(cl_context, const cl_mem_properties *, cl_mem_flags, const cl_image_format *,
                                                  const cl_image_desc *, void *, cl_int *) {
  gemstone::fault::raise();
}
cl_kernel gemstone_fault_clCreateKernel(cl_program, const char *,
                                        cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateKernel"));
cl_kernel gemstone_fault_clCreateKernel(cl_program, const char *, cl_int *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clCreateKernelsInProgram(cl_program, cl_uint, cl_kernel *,
                                               cl_uint *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateKernelsInProgram"));
cl_int gemstone_fault_clCreateKernelsInProgram(cl_program, cl_uint, cl_kernel *, cl_uint *) { gemstone::fault::raise(); }
cl_mem gemstone_fault_clCreatePipe(cl_context, cl_mem_flags, cl_uint, cl_uint, const cl_pipe_properties *,
                                   cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreatePipe"));
cl_mem gemstone_fault_clCreatePipe(cl_context, cl_mem_flags, cl_uint, cl_uint, const cl_pipe_properties *, cl_int *) {
  gemstone::fault::raise();
}
cl_program gemstone_fault_clCreateProgramWithBinary(cl_context, cl_uint, const cl_device_id *, const size_t *, const unsigned char **,
                                                    cl_int *,
                                                    cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateProgramWithBinary"));
cl_program gemstone_fault_clCreateProgramWithBinary(cl_context, cl_uint, const cl_device_id *, const size_t *, const unsigned char **,
                                                    cl_int *, cl_int *) {
  gemstone::fault::raise();
}
cl_program gemstone_fault_clCreateProgramWithIL(cl_context, const void *, size_t,
                                                cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateProgramWithIL"));
cl_program gemstone_fault_clCreateProgramWithIL(cl_context, const void *, size_t, cl_int *) { gemstone::fault::raise(); }
cl_program gemstone_fault_clCreateProgramWithSource(cl_context, cl_uint, const char **, const size_t *,
                                                    cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateProgramWithSource"));
cl_program gemstone_fault_clCreateProgramWithSource(cl_context, cl_uint, const char **, const size_t *, cl_int *) {
  gemstone::fault::raise();
}
cl_sampler gemstone_fault_clCreateSampler(cl_context, cl_bool, cl_addressing_mode, cl_filter_mode,
                                          cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateSampler"));
cl_sampler gemstone_fault_clCreateSampler(cl_context, cl_bool, cl_addressing_mode, cl_filter_mode, cl_int *) { gemstone::fault::raise(); }
cl_sampler gemstone_fault_clCreateSamplerWithProperties(cl_context, const cl_sampler_properties *,
                                                        cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                             "clCreateSamplerWithProperties"));
cl_sampler gemstone_fault_clCreateSamplerWithProperties(cl_context, const cl_sampler_properties *, cl_int *) { gemstone::fault::raise(); }
cl_mem gemstone_fault_clCreateSubBuffer(cl_mem, cl_mem_flags, cl_buffer_create_type, const void *,
                                        cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateSubBuffer"));
cl_mem gemstone_fault_clCreateSubBuffer(cl_mem, cl_mem_flags, cl_buffer_create_type, const void *, cl_int *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clCreateSubDevices(cl_device_id, const cl_device_partition_property *, cl_uint, cl_device_id *,
                                         cl_uint *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateSubDevices"));
cl_int gemstone_fault_clCreateSubDevices(cl_device_id, const cl_device_partition_property *, cl_uint, cl_device_id *, cl_uint *) {
  gemstone::fault::raise();
}
cl_event gemstone_fault_clCreateUserEvent(cl_context, cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clCreateUserEvent"));
cl_event gemstone_fault_clCreateUserEvent(cl_context, cl_int *) { gemstone::fault::raise(); }
void *gemstone_fault_clDeviceMemAllocINTEL(cl_context, cl_device_id, const cl_mem_properties_intel *, size_t, cl_uint,
                                           cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clDeviceMemAllocINTEL"));
void *gemstone_fault_clDeviceMemAllocINTEL(cl_context, cl_device_id, const cl_mem_properties_intel *, size_t, cl_uint, cl_int *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueBarrierWithWaitList(cl_command_queue, cl_uint, const cl_event *,
                                                   cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                          "clEnqueueBarrierWithWaitList"));
cl_int gemstone_fault_clEnqueueBarrierWithWaitList(cl_command_queue, cl_uint, const cl_event *, cl_event *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clEnqueueCopyBuffer(cl_command_queue, cl_mem, cl_mem, size_t, size_t, size_t, cl_uint, const cl_event *,
                                          cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueCopyBuffer"));
cl_int gemstone_fault_clEnqueueCopyBuffer(cl_command_queue, cl_mem, cl_mem, size_t, size_t, size_t, cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueCopyBufferRect(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, const size_t *, size_t,
                                              size_t, size_t, size_t, cl_uint, const cl_event *,
                                              cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueCopyBufferRect"));
cl_int gemstone_fault_clEnqueueCopyBufferRect(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, const size_t *, size_t,
                                              size_t, size_t, size_t, cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueCopyBufferToImage(cl_command_queue, cl_mem, cl_mem, size_t, const size_t *, const size_t *, cl_uint,
                                                 const cl_event *,
                                                 cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueCopyBufferToImage"));
cl_int gemstone_fault_clEnqueueCopyBufferToImage(cl_command_queue, cl_mem, cl_mem, size_t, const size_t *, const size_t *, cl_uint,
                                                 const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueCopyImage(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, const size_t *, cl_uint,
                                         const cl_event *,
                                         cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueCopyImage"));
cl_int gemstone_fault_clEnqueueCopyImage(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, const size_t *, cl_uint,
                                         const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueCopyImageToBuffer(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, size_t, cl_uint,
                                                 const cl_event *,
                                                 cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueCopyImageToBuffer"));
cl_int gemstone_fault_clEnqueueCopyImageToBuffer(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, size_t, cl_uint,
                                                 const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueFillBuffer(cl_command_queue, cl_mem, const void *, size_t, size_t, size_t, cl_uint, const cl_event *,
                                          cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueFillBuffer"));
cl_int gemstone_fault_clEnqueueFillBuffer(cl_command_queue, cl_mem, const void *, size_t, size_t, size_t, cl_uint, const cl_event *,
                                          cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueFillImage(cl_command_queue, cl_mem, const void *, const size_t *, const size_t *, cl_uint, const cl_event *,
                                         cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueFillImage"));
cl_int gemstone_fault_clEnqueueFillImage(cl_command_queue, cl_mem, const void *, const size_t *, const size_t *, cl_uint, const cl_event *,
                                         cl_event *) {
  gemstone::fault::raise();
}
void *gemstone_fault_clEnqueueMapBuffer(cl_command_queue, cl_mem, cl_bool, cl_map_flags, size_t, size_t, cl_uint, const cl_event *,
                                        cl_event *, cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueMapBuffer"));
void *gemstone_fault_clEnqueueMapBuffer(cl_command_queue, cl_mem, cl_bool, cl_map_flags, size_t, size_t, cl_uint, const cl_event *,
                                        cl_event *, cl_int *) {
  gemstone::fault::raise();
}
void *gemstone_fault_clEnqueueMapImage(cl_command_queue, cl_mem, cl_bool, cl_map_flags, const size_t *, const size_t *, size_t *, size_t *,
                                       cl_uint, const cl_event *, cl_event *,
                                       cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueMapImage"));
void *gemstone_fault_clEnqueueMapImage(cl_command_queue, cl_mem, cl_bool, cl_map_flags, const size_t *, const size_t *, size_t *, size_t *,
                                       cl_uint, const cl_event *, cl_event *, cl_int *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueMarkerWithWaitList(cl_command_queue, cl_uint, const cl_event *,
                                                  cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                         "clEnqueueMarkerWithWaitList"));
cl_int gemstone_fault_clEnqueueMarkerWithWaitList(cl_command_queue, cl_uint, const cl_event *, cl_event *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clEnqueueMemAdviseINTEL(cl_command_queue, const void *, size_t, cl_mem_advice_intel, cl_uint, const cl_event *,
                                              cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueMemAdviseINTEL"));
cl_int gemstone_fault_clEnqueueMemAdviseINTEL(cl_command_queue, const void *, size_t, cl_mem_advice_intel, cl_uint, const cl_event *,
                                              cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueMemFillINTEL(cl_command_queue, void *, const void *, size_t, size_t, cl_uint, const cl_event *,
                                            cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueMemFillINTEL"));
cl_int gemstone_fault_clEnqueueMemFillINTEL(cl_command_queue, void *, const void *, size_t, size_t, cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueMemcpyINTEL(cl_command_queue, cl_bool, void *, const void *, size_t, cl_uint, const cl_event *,
                                           cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueMemcpyINTEL"));
cl_int gemstone_fault_clEnqueueMemcpyINTEL(cl_command_queue, cl_bool, void *, const void *, size_t, cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueMigrateMemObjects(cl_command_queue, cl_uint, const cl_mem *, cl_mem_migration_flags, cl_uint,
                                                 const cl_event *,
                                                 cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueMigrateMemObjects"));
cl_int gemstone_fault_clEnqueueMigrateMemObjects(cl_command_queue, cl_uint, const cl_mem *, cl_mem_migration_flags, cl_uint,
                                                 const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueNDRangeKernel(cl_command_queue, cl_kernel, cl_uint, const size_t *, const size_t *, const size_t *, cl_uint,
                                             const cl_event *,
                                             cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueNDRangeKernel"));
cl_int gemstone_fault_clEnqueueNDRangeKernel(cl_command_queue, cl_kernel, cl_uint, const size_t *, const size_t *, const size_t *, cl_uint,
                                             const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueReadBuffer(cl_command_queue, cl_mem, cl_bool, size_t, size_t, void *, cl_uint, const cl_event *,
                                          cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueReadBuffer"));
cl_int gemstone_fault_clEnqueueReadBuffer(cl_command_queue, cl_mem, cl_bool, size_t, size_t, void *, cl_uint, const cl_event *,
                                          cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueReadBufferRect(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, const size_t *, size_t,
                                              size_t, size_t, size_t, void *, cl_uint, const cl_event *,
                                              cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueReadBufferRect"));
cl_int gemstone_fault_clEnqueueReadBufferRect(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, const size_t *, size_t,
                                              size_t, size_t, size_t, void *, cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueReadImage(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, size_t, size_t, void *, cl_uint,
                                         const cl_event *,
                                         cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueReadImage"));
cl_int gemstone_fault_clEnqueueReadImage(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, size_t, size_t, void *, cl_uint,
                                         const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueSVMFree(cl_command_queue, cl_uint, void **, void (*)(cl_command_queue, cl_uint, void **, void *), void *,
                                       cl_uint, const cl_event *,
                                       cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueSVMFree"));
cl_int gemstone_fault_clEnqueueSVMFree(cl_command_queue, cl_uint, void **, void (*)(cl_command_queue, cl_uint, void **, void *), void *,
                                       cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueSVMMap(cl_command_queue, cl_bool, cl_map_flags, void *, size_t, cl_uint, const cl_event *,
                                      cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueSVMMap"));
cl_int gemstone_fault_clEnqueueSVMMap(cl_command_queue, cl_bool, cl_map_flags, void *, size_t, cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueSVMMemFill(cl_command_queue, void *, const void *, size_t, size_t, cl_uint, const cl_event *,
                                          cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueSVMMemFill"));
cl_int gemstone_fault_clEnqueueSVMMemFill(cl_command_queue, void *, const void *, size_t, size_t, cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueSVMMemcpy(cl_command_queue, cl_bool, void *, const void *, size_t, cl_uint, const cl_event *,
                                         cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueSVMMemcpy"));
cl_int gemstone_fault_clEnqueueSVMMemcpy(cl_command_queue, cl_bool, void *, const void *, size_t, cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueSVMMigrateMem(cl_command_queue, cl_uint, const void **, const size_t *, cl_mem_migration_flags, cl_uint,
                                             const cl_event *,
                                             cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueSVMMigrateMem"));
cl_int gemstone_fault_clEnqueueSVMMigrateMem(cl_command_queue, cl_uint, const void **, const size_t *, cl_mem_migration_flags, cl_uint,
                                             const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueSVMUnmap(cl_command_queue, void *, cl_uint, const cl_event *,
                                        cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueSVMUnmap"));
cl_int gemstone_fault_clEnqueueSVMUnmap(cl_command_queue, void *, cl_uint, const cl_event *, cl_event *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clEnqueueTask(cl_command_queue, cl_kernel, cl_uint, const cl_event *,
                                    cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueTask"));
cl_int gemstone_fault_clEnqueueTask(cl_command_queue, cl_kernel, cl_uint, const cl_event *, cl_event *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clEnqueueUnmapMemObject(cl_command_queue, cl_mem, void *, cl_uint, const cl_event *,
                                              cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueUnmapMemObject"));
cl_int gemstone_fault_clEnqueueUnmapMemObject(cl_command_queue, cl_mem, void *, cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueWriteBuffer(cl_command_queue, cl_mem, cl_bool, size_t, size_t, const void *, cl_uint, const cl_event *,
                                           cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueWriteBuffer"));
cl_int gemstone_fault_clEnqueueWriteBuffer(cl_command_queue, cl_mem, cl_bool, size_t, size_t, const void *, cl_uint, const cl_event *,
                                           cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueWriteBufferRect(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, const size_t *, size_t,
                                               size_t, size_t, size_t, const void *, cl_uint, const cl_event *,
                                               cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueWriteBufferRect"));
cl_int gemstone_fault_clEnqueueWriteBufferRect(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, const size_t *, size_t,
                                               size_t, size_t, size_t, const void *, cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clEnqueueWriteImage(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, size_t, size_t, const void *,
                                          cl_uint, const cl_event *,
                                          cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clEnqueueWriteImage"));
cl_int gemstone_fault_clEnqueueWriteImage(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, size_t, size_t, const void *,
                                          cl_uint, const cl_event *, cl_event *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clFinish(cl_command_queue) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clFinish"));
cl_int gemstone_fault_clFinish(cl_command_queue) { gemstone::fault::raise(); }
cl_int gemstone_fault_clFlush(cl_command_queue) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clFlush"));
cl_int gemstone_fault_clFlush(cl_command_queue) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetCommandQueueInfo(cl_command_queue, cl_command_queue_info, size_t, void *,
                                            size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetCommandQueueInfo"));
cl_int gemstone_fault_clGetCommandQueueInfo(cl_command_queue, cl_command_queue_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetContextInfo(cl_context, cl_context_info, size_t, void *,
                                       size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetContextInfo"));
cl_int gemstone_fault_clGetContextInfo(cl_context, cl_context_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetDeviceAndHostTimer(cl_device_id, cl_ulong *,
                                              cl_ulong *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetDeviceAndHostTimer"));
cl_int gemstone_fault_clGetDeviceAndHostTimer(cl_device_id, cl_ulong *, cl_ulong *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetDeviceIDs(cl_platform_id, cl_device_type, cl_uint, cl_device_id *,
                                     cl_uint *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetDeviceIDs"));
cl_int gemstone_fault_clGetDeviceIDs(cl_platform_id, cl_device_type, cl_uint, cl_device_id *, cl_uint *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetDeviceInfo(cl_device_id, cl_device_info, size_t, void *,
                                      size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetDeviceInfo"));
cl_int gemstone_fault_clGetDeviceInfo(cl_device_id, cl_device_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetEventInfo(cl_event, cl_event_info, size_t, void *,
                                     size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetEventInfo"));
cl_int gemstone_fault_clGetEventInfo(cl_event, cl_event_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetEventProfilingInfo(cl_event, cl_profiling_info, size_t, void *,
                                              size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetEventProfilingInfo"));
cl_int gemstone_fault_clGetEventProfilingInfo(cl_event, cl_profiling_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
void *gemstone_fault_clGetExtensionFunctionAddress(const char *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                            "clGetExtensionFunctionAddress"));
void *gemstone_fault_clGetExtensionFunctionAddress(const char *) { gemstone::fault::raise(); }
void *gemstone_fault_clGetExtensionFunctionAddressForPlatform(cl_platform_id, const char *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetExtensionFunctionAddressForPlatform"));
void *gemstone_fault_clGetExtensionFunctionAddressForPlatform(cl_platform_id, const char *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetHostTimer(cl_device_id, cl_ulong *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetHostTimer"));
cl_int gemstone_fault_clGetHostTimer(cl_device_id, cl_ulong *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetImageInfo(cl_mem, cl_image_info, size_t, void *,
                                     size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetImageInfo"));
cl_int gemstone_fault_clGetImageInfo(cl_mem, cl_image_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetImageRequirementsInfoEXT(cl_context, const cl_mem_properties *, cl_mem_flags, const cl_image_format *,
                                                    const cl_image_desc *, cl_image_requirements_info_ext, size_t, void *,
                                                    size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                         "clGetImageRequirementsInfoEXT"));
cl_int gemstone_fault_clGetImageRequirementsInfoEXT(cl_context, const cl_mem_properties *, cl_mem_flags, const cl_image_format *,
                                                    const cl_image_desc *, cl_image_requirements_info_ext, size_t, void *, size_t *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clGetKernelArgInfo(cl_kernel, cl_uint, cl_kernel_arg_info, size_t, void *,
                                         size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetKernelArgInfo"));
cl_int gemstone_fault_clGetKernelArgInfo(cl_kernel, cl_uint, cl_kernel_arg_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetKernelInfo(cl_kernel, cl_kernel_info, size_t, void *,
                                      size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetKernelInfo"));
cl_int gemstone_fault_clGetKernelInfo(cl_kernel, cl_kernel_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetKernelSubGroupInfo(cl_kernel, cl_device_id, cl_kernel_sub_group_info, size_t, const void *, size_t, void *,
                                              size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetKernelSubGroupInfo"));
cl_int gemstone_fault_clGetKernelSubGroupInfo(cl_kernel, cl_device_id, cl_kernel_sub_group_info, size_t, const void *, size_t, void *,
                                              size_t *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clGetKernelSubGroupInfoKHR(cl_kernel, cl_device_id, cl_kernel_sub_group_info, size_t, const void *, size_t, void *,
                                                 size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetKernelSubGroupInfoKHR"));
cl_int gemstone_fault_clGetKernelSubGroupInfoKHR(cl_kernel, cl_device_id, cl_kernel_sub_group_info, size_t, const void *, size_t, void *,
                                                 size_t *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clGetKernelSuggestedLocalWorkSizeKHR(cl_command_queue, cl_kernel, cl_uint, const size_t *, const size_t *,
                                                           size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                "clGetKernelSuggestedLocalWorkSizeKHR"));
cl_int gemstone_fault_clGetKernelSuggestedLocalWorkSizeKHR(cl_command_queue, cl_kernel, cl_uint, const size_t *, const size_t *, size_t *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clGetKernelWorkGroupInfo(cl_kernel, cl_device_id, cl_kernel_work_group_info, size_t, void *,
                                               size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetKernelWorkGroupInfo"));
cl_int gemstone_fault_clGetKernelWorkGroupInfo(cl_kernel, cl_device_id, cl_kernel_work_group_info, size_t, void *, size_t *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clGetMemAllocInfoINTEL(cl_context, const void *, cl_mem_info_intel, size_t, void *,
                                             size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetMemAllocInfoINTEL"));
cl_int gemstone_fault_clGetMemAllocInfoINTEL(cl_context, const void *, cl_mem_info_intel, size_t, void *, size_t *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clGetMemObjectInfo(cl_mem, cl_mem_info, size_t, void *,
                                         size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetMemObjectInfo"));
cl_int gemstone_fault_clGetMemObjectInfo(cl_mem, cl_mem_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetPipeInfo(cl_mem, cl_pipe_info, size_t, void *,
                                    size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetPipeInfo"));
cl_int gemstone_fault_clGetPipeInfo(cl_mem, cl_pipe_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetPlatformIDs(cl_uint, cl_platform_id *,
                                       cl_uint *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetPlatformIDs"));
cl_int gemstone_fault_clGetPlatformIDs(cl_uint, cl_platform_id *, cl_uint *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetPlatformInfo(cl_platform_id, cl_platform_info, size_t, void *,
                                        size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetPlatformInfo"));
cl_int gemstone_fault_clGetPlatformInfo(cl_platform_id, cl_platform_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetProgramBuildInfo(cl_program, cl_device_id, cl_program_build_info, size_t, void *,
                                            size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetProgramBuildInfo"));
cl_int gemstone_fault_clGetProgramBuildInfo(cl_program, cl_device_id, cl_program_build_info, size_t, void *, size_t *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clGetProgramInfo(cl_program, cl_program_info, size_t, void *,
                                       size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetProgramInfo"));
cl_int gemstone_fault_clGetProgramInfo(cl_program, cl_program_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetSamplerInfo(cl_sampler, cl_sampler_info, size_t, void *,
                                       size_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetSamplerInfo"));
cl_int gemstone_fault_clGetSamplerInfo(cl_sampler, cl_sampler_info, size_t, void *, size_t *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clGetSupportedImageFormats(cl_context, cl_mem_flags, cl_mem_object_type, cl_uint, cl_image_format *,
                                                 cl_uint *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clGetSupportedImageFormats"));
cl_int gemstone_fault_clGetSupportedImageFormats(cl_context, cl_mem_flags, cl_mem_object_type, cl_uint, cl_image_format *, cl_uint *) {
  gemstone::fault::raise();
}
void *gemstone_fault_clHostMemAllocINTEL(cl_context, const cl_mem_properties_intel *, size_t, cl_uint,
                                         cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clHostMemAllocINTEL"));
void *gemstone_fault_clHostMemAllocINTEL(cl_context, const cl_mem_properties_intel *, size_t, cl_uint, cl_int *) {
  gemstone::fault::raise();
}
void *gemstone_fault_clIcdGetFunctionAddressForPlatformKHR(cl_platform_id, const char *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clIcdGetFunctionAddressForPlatformKHR"));
void *gemstone_fault_clIcdGetFunctionAddressForPlatformKHR(cl_platform_id, const char *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clIcdGetPlatformIDsKHR(cl_uint, cl_platform_id *,
                                             cl_uint *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clIcdGetPlatformIDsKHR"));
cl_int gemstone_fault_clIcdGetPlatformIDsKHR(cl_uint, cl_platform_id *, cl_uint *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clIcdSetPlatformDispatchDataKHR(cl_platform_id,
                                                      void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                         "clIcdSetPlatformDispatchDataKHR"));
cl_int gemstone_fault_clIcdSetPlatformDispatchDataKHR(cl_platform_id, void *) { gemstone::fault::raise(); }
cl_program gemstone_fault_clLinkProgram(cl_context, cl_uint, const cl_device_id *, const char *, cl_uint, const cl_program *,
                                        void (*)(cl_program, void *), void *,
                                        cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clLinkProgram"));
cl_program gemstone_fault_clLinkProgram(cl_context, cl_uint, const cl_device_id *, const char *, cl_uint, const cl_program *,
                                        void (*)(cl_program, void *), void *, cl_int *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clMemBlockingFreeINTEL(cl_context, void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clMemBlockingFreeINTEL"));
cl_int gemstone_fault_clMemBlockingFreeINTEL(cl_context, void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clMemFreeINTEL(cl_context, void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clMemFreeINTEL"));
cl_int gemstone_fault_clMemFreeINTEL(cl_context, void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clReleaseCommandQueue(cl_command_queue) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clReleaseCommandQueue"));
cl_int gemstone_fault_clReleaseCommandQueue(cl_command_queue) { gemstone::fault::raise(); }
cl_int gemstone_fault_clReleaseContext(cl_context) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clReleaseContext"));
cl_int gemstone_fault_clReleaseContext(cl_context) { gemstone::fault::raise(); }
cl_int gemstone_fault_clReleaseDevice(cl_device_id) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clReleaseDevice"));
cl_int gemstone_fault_clReleaseDevice(cl_device_id) { gemstone::fault::raise(); }
cl_int gemstone_fault_clReleaseEvent(cl_event) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clReleaseEvent"));
cl_int gemstone_fault_clReleaseEvent(cl_event) { gemstone::fault::raise(); }
cl_int gemstone_fault_clReleaseKernel(cl_kernel) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clReleaseKernel"));
cl_int gemstone_fault_clReleaseKernel(cl_kernel) { gemstone::fault::raise(); }
cl_int gemstone_fault_clReleaseMemObject(cl_mem) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clReleaseMemObject"));
cl_int gemstone_fault_clReleaseMemObject(cl_mem) { gemstone::fault::raise(); }
cl_int gemstone_fault_clReleaseProgram(cl_program) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clReleaseProgram"));
cl_int gemstone_fault_clReleaseProgram(cl_program) { gemstone::fault::raise(); }
cl_int gemstone_fault_clReleaseSampler(cl_sampler) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clReleaseSampler"));
cl_int gemstone_fault_clReleaseSampler(cl_sampler) { gemstone::fault::raise(); }
cl_int gemstone_fault_clRetainCommandQueue(cl_command_queue) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clRetainCommandQueue"));
cl_int gemstone_fault_clRetainCommandQueue(cl_command_queue) { gemstone::fault::raise(); }
cl_int gemstone_fault_clRetainContext(cl_context) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clRetainContext"));
cl_int gemstone_fault_clRetainContext(cl_context) { gemstone::fault::raise(); }
cl_int gemstone_fault_clRetainDevice(cl_device_id) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clRetainDevice"));
cl_int gemstone_fault_clRetainDevice(cl_device_id) { gemstone::fault::raise(); }
cl_int gemstone_fault_clRetainEvent(cl_event) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clRetainEvent"));
cl_int gemstone_fault_clRetainEvent(cl_event) { gemstone::fault::raise(); }
cl_int gemstone_fault_clRetainKernel(cl_kernel) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clRetainKernel"));
cl_int gemstone_fault_clRetainKernel(cl_kernel) { gemstone::fault::raise(); }
cl_int gemstone_fault_clRetainMemObject(cl_mem) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clRetainMemObject"));
cl_int gemstone_fault_clRetainMemObject(cl_mem) { gemstone::fault::raise(); }
cl_int gemstone_fault_clRetainProgram(cl_program) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clRetainProgram"));
cl_int gemstone_fault_clRetainProgram(cl_program) { gemstone::fault::raise(); }
cl_int gemstone_fault_clRetainSampler(cl_sampler) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clRetainSampler"));
cl_int gemstone_fault_clRetainSampler(cl_sampler) { gemstone::fault::raise(); }
void *gemstone_fault_clSVMAlloc(cl_context, cl_svm_mem_flags, size_t,
                                cl_uint) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clSVMAlloc"));
void *gemstone_fault_clSVMAlloc(cl_context, cl_svm_mem_flags, size_t, cl_uint) { gemstone::fault::raise(); }
void gemstone_fault_clSVMFree(cl_context, void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clSVMFree"));
void gemstone_fault_clSVMFree(cl_context, void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetCommandQueueProperty(cl_command_queue, cl_command_queue_properties, cl_bool,
                                                cl_command_queue_properties *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "clSetCommandQueueProperty"));
cl_int gemstone_fault_clSetCommandQueueProperty(cl_command_queue, cl_command_queue_properties, cl_bool, cl_command_queue_properties *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clSetContextDestructorCallback(cl_context, void (*)(cl_context, void *),
                                                     void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                        "clSetContextDestructorCallback"));
cl_int gemstone_fault_clSetContextDestructorCallback(cl_context, void (*)(cl_context, void *), void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetDefaultDeviceCommandQueue(cl_context, cl_device_id,
                                                     cl_command_queue) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "clSetDefaultDeviceCommandQueue"));
cl_int gemstone_fault_clSetDefaultDeviceCommandQueue(cl_context, cl_device_id, cl_command_queue) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetEventCallback(cl_event, cl_int, void (*)(cl_event, cl_int, void *),
                                         void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clSetEventCallback"));
cl_int gemstone_fault_clSetEventCallback(cl_event, cl_int, void (*)(cl_event, cl_int, void *), void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetKernelArg(cl_kernel, cl_uint, size_t,
                                     const void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clSetKernelArg"));
cl_int gemstone_fault_clSetKernelArg(cl_kernel, cl_uint, size_t, const void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetKernelArgMemPointerINTEL(cl_kernel, cl_uint,
                                                    const void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                             "clSetKernelArgMemPointerINTEL"));
cl_int gemstone_fault_clSetKernelArgMemPointerINTEL(cl_kernel, cl_uint, const void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetKernelArgSVMPointer(cl_kernel, cl_uint,
                                               const void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clSetKernelArgSVMPointer"));
cl_int gemstone_fault_clSetKernelArgSVMPointer(cl_kernel, cl_uint, const void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetKernelExecInfo(cl_kernel, cl_kernel_exec_info, size_t,
                                          const void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clSetKernelExecInfo"));
cl_int gemstone_fault_clSetKernelExecInfo(cl_kernel, cl_kernel_exec_info, size_t, const void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetMemObjectDestructorCallback(cl_mem, void (*)(cl_mem, void *),
                                                       void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                          "clSetMemObjectDestructorCallback"));
cl_int gemstone_fault_clSetMemObjectDestructorCallback(cl_mem, void (*)(cl_mem, void *), void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetProgramReleaseCallback(cl_program, void (*)(cl_program, void *),
                                                  void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clSetProgramReleaseCallback"));
cl_int gemstone_fault_clSetProgramReleaseCallback(cl_program, void (*)(cl_program, void *), void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetProgramSpecializationConstant(cl_program, cl_uint, size_t,
                                                         const void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "clSetProgramSpecializationConstant"));
cl_int gemstone_fault_clSetProgramSpecializationConstant(cl_program, cl_uint, size_t, const void *) { gemstone::fault::raise(); }
cl_int gemstone_fault_clSetUserEventStatus(cl_event, cl_int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clSetUserEventStatus"));
cl_int gemstone_fault_clSetUserEventStatus(cl_event, cl_int) { gemstone::fault::raise(); }
void *gemstone_fault_clSharedMemAllocINTEL(cl_context, cl_device_id, const cl_mem_properties_intel *, size_t, cl_uint,
                                           cl_int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clSharedMemAllocINTEL"));
void *gemstone_fault_clSharedMemAllocINTEL(cl_context, cl_device_id, const cl_mem_properties_intel *, size_t, cl_uint, cl_int *) {
  gemstone::fault::raise();
}
cl_int gemstone_fault_clUnloadCompiler() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clUnloadCompiler"));
cl_int gemstone_fault_clUnloadCompiler() { gemstone::fault::raise(); }
cl_int gemstone_fault_clUnloadPlatformCompiler(cl_platform_id) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clUnloadPlatformCompiler"));
cl_int gemstone_fault_clUnloadPlatformCompiler(cl_platform_id) { gemstone::fault::raise(); }
cl_int gemstone_fault_clWaitForEvents(cl_uint, const cl_event *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "clWaitForEvents"));
cl_int gemstone_fault_clWaitForEvents(cl_uint, const cl_event *) { gemstone::fault::raise(); }
}
