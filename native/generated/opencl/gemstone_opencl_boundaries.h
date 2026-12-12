/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include "gemstone_opencl_impl_names.h"
#include <gemstone/export.h>

extern "C" {
cl_int gemstone_boundary_clBuildProgram(cl_program, cl_uint, const cl_device_id *, const char *, void (*)(cl_program, void *),
                                        void *) noexcept __asm__(GEMSTONE_ASM_LABEL("clBuildProgram")) GEMSTONE_PUBLIC_API;
cl_kernel gemstone_boundary_clCloneKernel(cl_kernel, cl_int *) noexcept __asm__(GEMSTONE_ASM_LABEL("clCloneKernel")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clCompileProgram(cl_program, cl_uint, const cl_device_id *, const char *, cl_uint, const cl_program *,
                                          const char **, void (*)(cl_program, void *), void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCompileProgram")) GEMSTONE_PUBLIC_API;
cl_mem gemstone_boundary_clCreateBuffer(cl_context, cl_mem_flags, size_t, void *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateBuffer")) GEMSTONE_PUBLIC_API;
cl_mem gemstone_boundary_clCreateBufferWithProperties(cl_context, const cl_mem_properties *, cl_mem_flags, size_t, void *,
                                                      cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateBufferWithProperties")) GEMSTONE_PUBLIC_API;
cl_command_queue gemstone_boundary_clCreateCommandQueue(cl_context, cl_device_id, cl_command_queue_properties, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateCommandQueue")) GEMSTONE_PUBLIC_API;
cl_command_queue gemstone_boundary_clCreateCommandQueueWithProperties(cl_context, cl_device_id, const cl_queue_properties *,
                                                                      cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateCommandQueueWithProperties")) GEMSTONE_PUBLIC_API;
cl_command_queue gemstone_boundary_clCreateCommandQueueWithPropertiesKHR(cl_context, cl_device_id, const cl_queue_properties_khr *,
                                                                         cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateCommandQueueWithPropertiesKHR")) GEMSTONE_PUBLIC_API;
cl_context gemstone_boundary_clCreateContext(const cl_context_properties *, cl_uint, const cl_device_id *,
                                             void (*)(const char *, const void *, size_t, void *), void *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateContext")) GEMSTONE_PUBLIC_API;
cl_context gemstone_boundary_clCreateContextFromType(const cl_context_properties *, cl_device_type,
                                                     void (*)(const char *, const void *, size_t, void *), void *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateContextFromType")) GEMSTONE_PUBLIC_API;
cl_mem gemstone_boundary_clCreateImage(cl_context, cl_mem_flags, const cl_image_format *, const cl_image_desc *, void *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateImage")) GEMSTONE_PUBLIC_API;
cl_mem gemstone_boundary_clCreateImage2D(cl_context, cl_mem_flags, const cl_image_format *, size_t, size_t, size_t, void *,
                                         cl_int *) noexcept __asm__(GEMSTONE_ASM_LABEL("clCreateImage2D")) GEMSTONE_PUBLIC_API;
cl_mem gemstone_boundary_clCreateImage3D(cl_context, cl_mem_flags, const cl_image_format *, size_t, size_t, size_t, size_t, size_t, void *,
                                         cl_int *) noexcept __asm__(GEMSTONE_ASM_LABEL("clCreateImage3D")) GEMSTONE_PUBLIC_API;
cl_mem gemstone_boundary_clCreateImageWithProperties(cl_context, const cl_mem_properties *, cl_mem_flags, const cl_image_format *,
                                                     const cl_image_desc *, void *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateImageWithProperties")) GEMSTONE_PUBLIC_API;
cl_kernel gemstone_boundary_clCreateKernel(cl_program, const char *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateKernel")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clCreateKernelsInProgram(cl_program, cl_uint, cl_kernel *, cl_uint *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateKernelsInProgram")) GEMSTONE_PUBLIC_API;
cl_mem gemstone_boundary_clCreatePipe(cl_context, cl_mem_flags, cl_uint, cl_uint, const cl_pipe_properties *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreatePipe")) GEMSTONE_PUBLIC_API;
cl_program gemstone_boundary_clCreateProgramWithBinary(cl_context, cl_uint, const cl_device_id *, const size_t *, const unsigned char **,
                                                       cl_int *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateProgramWithBinary")) GEMSTONE_PUBLIC_API;
cl_program gemstone_boundary_clCreateProgramWithIL(cl_context, const void *, size_t, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateProgramWithIL")) GEMSTONE_PUBLIC_API;
cl_program gemstone_boundary_clCreateProgramWithSource(cl_context, cl_uint, const char **, const size_t *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateProgramWithSource")) GEMSTONE_PUBLIC_API;
cl_sampler gemstone_boundary_clCreateSampler(cl_context, cl_bool, cl_addressing_mode, cl_filter_mode, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateSampler")) GEMSTONE_PUBLIC_API;
cl_sampler gemstone_boundary_clCreateSamplerWithProperties(cl_context, const cl_sampler_properties *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateSamplerWithProperties")) GEMSTONE_PUBLIC_API;
cl_mem gemstone_boundary_clCreateSubBuffer(cl_mem, cl_mem_flags, cl_buffer_create_type, const void *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateSubBuffer")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clCreateSubDevices(cl_device_id, const cl_device_partition_property *, cl_uint, cl_device_id *, cl_uint *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateSubDevices")) GEMSTONE_PUBLIC_API;
cl_event gemstone_boundary_clCreateUserEvent(cl_context, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clCreateUserEvent")) GEMSTONE_PUBLIC_API;
void *gemstone_boundary_clDeviceMemAllocINTEL(cl_context, cl_device_id, const cl_mem_properties_intel *, size_t, cl_uint, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clDeviceMemAllocINTEL")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueBarrierWithWaitList(cl_command_queue, cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueBarrierWithWaitList")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueCopyBuffer(cl_command_queue, cl_mem, cl_mem, size_t, size_t, size_t, cl_uint, const cl_event *,
                                             cl_event *) noexcept __asm__(GEMSTONE_ASM_LABEL("clEnqueueCopyBuffer")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueCopyBufferRect(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, const size_t *, size_t,
                                                 size_t, size_t, size_t, cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueCopyBufferRect")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueCopyBufferToImage(cl_command_queue, cl_mem, cl_mem, size_t, const size_t *, const size_t *, cl_uint,
                                                    const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueCopyBufferToImage")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueCopyImage(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, const size_t *, cl_uint,
                                            const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueCopyImage")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueCopyImageToBuffer(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, size_t, cl_uint,
                                                    const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueCopyImageToBuffer")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueFillBuffer(cl_command_queue, cl_mem, const void *, size_t, size_t, size_t, cl_uint, const cl_event *,
                                             cl_event *) noexcept __asm__(GEMSTONE_ASM_LABEL("clEnqueueFillBuffer")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueFillImage(cl_command_queue, cl_mem, const void *, const size_t *, const size_t *, cl_uint,
                                            const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueFillImage")) GEMSTONE_PUBLIC_API;
void *gemstone_boundary_clEnqueueMapBuffer(cl_command_queue, cl_mem, cl_bool, cl_map_flags, size_t, size_t, cl_uint, const cl_event *,
                                           cl_event *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueMapBuffer")) GEMSTONE_PUBLIC_API;
void *gemstone_boundary_clEnqueueMapImage(cl_command_queue, cl_mem, cl_bool, cl_map_flags, const size_t *, const size_t *, size_t *,
                                          size_t *, cl_uint, const cl_event *, cl_event *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueMapImage")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueMarkerWithWaitList(cl_command_queue, cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueMarkerWithWaitList")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueMemAdviseINTEL(cl_command_queue, const void *, size_t, cl_mem_advice_intel, cl_uint, const cl_event *,
                                                 cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueMemAdviseINTEL")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueMemFillINTEL(cl_command_queue, void *, const void *, size_t, size_t, cl_uint, const cl_event *,
                                               cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueMemFillINTEL")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueMemcpyINTEL(cl_command_queue, cl_bool, void *, const void *, size_t, cl_uint, const cl_event *,
                                              cl_event *) noexcept __asm__(GEMSTONE_ASM_LABEL("clEnqueueMemcpyINTEL")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueMigrateMemObjects(cl_command_queue, cl_uint, const cl_mem *, cl_mem_migration_flags, cl_uint,
                                                    const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueMigrateMemObjects")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueNDRangeKernel(cl_command_queue, cl_kernel, cl_uint, const size_t *, const size_t *, const size_t *,
                                                cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueNDRangeKernel")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueReadBuffer(cl_command_queue, cl_mem, cl_bool, size_t, size_t, void *, cl_uint, const cl_event *,
                                             cl_event *) noexcept __asm__(GEMSTONE_ASM_LABEL("clEnqueueReadBuffer")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueReadBufferRect(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, const size_t *, size_t,
                                                 size_t, size_t, size_t, void *, cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueReadBufferRect")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueReadImage(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, size_t, size_t, void *,
                                            cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueReadImage")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueSVMFree(cl_command_queue, cl_uint, void **, void (*)(cl_command_queue, cl_uint, void **, void *), void *,
                                          cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueSVMFree")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueSVMMap(cl_command_queue, cl_bool, cl_map_flags, void *, size_t, cl_uint, const cl_event *,
                                         cl_event *) noexcept __asm__(GEMSTONE_ASM_LABEL("clEnqueueSVMMap")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueSVMMemFill(cl_command_queue, void *, const void *, size_t, size_t, cl_uint, const cl_event *,
                                             cl_event *) noexcept __asm__(GEMSTONE_ASM_LABEL("clEnqueueSVMMemFill")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueSVMMemcpy(cl_command_queue, cl_bool, void *, const void *, size_t, cl_uint, const cl_event *,
                                            cl_event *) noexcept __asm__(GEMSTONE_ASM_LABEL("clEnqueueSVMMemcpy")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueSVMMigrateMem(cl_command_queue, cl_uint, const void **, const size_t *, cl_mem_migration_flags, cl_uint,
                                                const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueSVMMigrateMem")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueSVMUnmap(cl_command_queue, void *, cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueSVMUnmap")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueTask(cl_command_queue, cl_kernel, cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueTask")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueUnmapMemObject(cl_command_queue, cl_mem, void *, cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueUnmapMemObject")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueWriteBuffer(cl_command_queue, cl_mem, cl_bool, size_t, size_t, const void *, cl_uint, const cl_event *,
                                              cl_event *) noexcept __asm__(GEMSTONE_ASM_LABEL("clEnqueueWriteBuffer")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueWriteBufferRect(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, const size_t *, size_t,
                                                  size_t, size_t, size_t, const void *, cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueWriteBufferRect")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clEnqueueWriteImage(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, size_t, size_t,
                                             const void *, cl_uint, const cl_event *, cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clEnqueueWriteImage")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clFinish(cl_command_queue) noexcept __asm__(GEMSTONE_ASM_LABEL("clFinish")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clFlush(cl_command_queue) noexcept __asm__(GEMSTONE_ASM_LABEL("clFlush")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetCommandQueueInfo(cl_command_queue, cl_command_queue_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetCommandQueueInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetContextInfo(cl_context, cl_context_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetContextInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetDeviceAndHostTimer(cl_device_id, cl_ulong *, cl_ulong *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetDeviceAndHostTimer")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetDeviceIDs(cl_platform_id, cl_device_type, cl_uint, cl_device_id *, cl_uint *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetDeviceIDs")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetDeviceInfo(cl_device_id, cl_device_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetDeviceInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetEventInfo(cl_event, cl_event_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetEventInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetEventProfilingInfo(cl_event, cl_profiling_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetEventProfilingInfo")) GEMSTONE_PUBLIC_API;
void *gemstone_boundary_clGetExtensionFunctionAddress(const char *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetExtensionFunctionAddress")) GEMSTONE_PUBLIC_API;
void *gemstone_boundary_clGetExtensionFunctionAddressForPlatform(cl_platform_id, const char *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetExtensionFunctionAddressForPlatform")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetHostTimer(cl_device_id, cl_ulong *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetHostTimer")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetImageInfo(cl_mem, cl_image_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetImageInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetImageRequirementsInfoEXT(cl_context, const cl_mem_properties *, cl_mem_flags, const cl_image_format *,
                                                       const cl_image_desc *, cl_image_requirements_info_ext, size_t, void *,
                                                       size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetImageRequirementsInfoEXT")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetKernelArgInfo(cl_kernel, cl_uint, cl_kernel_arg_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetKernelArgInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetKernelInfo(cl_kernel, cl_kernel_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetKernelInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetKernelSubGroupInfo(cl_kernel, cl_device_id, cl_kernel_sub_group_info, size_t, const void *, size_t, void *,
                                                 size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetKernelSubGroupInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetKernelSubGroupInfoKHR(cl_kernel, cl_device_id, cl_kernel_sub_group_info, size_t, const void *, size_t, void *,
                                                    size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetKernelSubGroupInfoKHR")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetKernelSuggestedLocalWorkSizeKHR(cl_command_queue, cl_kernel, cl_uint, const size_t *, const size_t *,
                                                              size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetKernelSuggestedLocalWorkSizeKHR")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetKernelWorkGroupInfo(cl_kernel, cl_device_id, cl_kernel_work_group_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetKernelWorkGroupInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetMemAllocInfoINTEL(cl_context, const void *, cl_mem_info_intel, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetMemAllocInfoINTEL")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetMemObjectInfo(cl_mem, cl_mem_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetMemObjectInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetPipeInfo(cl_mem, cl_pipe_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetPipeInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetPlatformIDs(cl_uint, cl_platform_id *, cl_uint *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetPlatformIDs")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetPlatformInfo(cl_platform_id, cl_platform_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetPlatformInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetProgramBuildInfo(cl_program, cl_device_id, cl_program_build_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetProgramBuildInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetProgramInfo(cl_program, cl_program_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetProgramInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetSamplerInfo(cl_sampler, cl_sampler_info, size_t, void *, size_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetSamplerInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clGetSupportedImageFormats(cl_context, cl_mem_flags, cl_mem_object_type, cl_uint, cl_image_format *,
                                                    cl_uint *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clGetSupportedImageFormats")) GEMSTONE_PUBLIC_API;
void *gemstone_boundary_clHostMemAllocINTEL(cl_context, const cl_mem_properties_intel *, size_t, cl_uint, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clHostMemAllocINTEL")) GEMSTONE_PUBLIC_API;
void *gemstone_boundary_clIcdGetFunctionAddressForPlatformKHR(cl_platform_id, const char *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clIcdGetFunctionAddressForPlatformKHR")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clIcdGetPlatformIDsKHR(cl_uint, cl_platform_id *, cl_uint *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clIcdGetPlatformIDsKHR")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clIcdSetPlatformDispatchDataKHR(cl_platform_id, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clIcdSetPlatformDispatchDataKHR")) GEMSTONE_PUBLIC_API;
cl_program gemstone_boundary_clLinkProgram(cl_context, cl_uint, const cl_device_id *, const char *, cl_uint, const cl_program *,
                                           void (*)(cl_program, void *), void *, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clLinkProgram")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clMemBlockingFreeINTEL(cl_context, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clMemBlockingFreeINTEL")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clMemFreeINTEL(cl_context, void *) noexcept __asm__(GEMSTONE_ASM_LABEL("clMemFreeINTEL")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clReleaseCommandQueue(cl_command_queue) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clReleaseCommandQueue")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clReleaseContext(cl_context) noexcept __asm__(GEMSTONE_ASM_LABEL("clReleaseContext")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clReleaseDevice(cl_device_id) noexcept __asm__(GEMSTONE_ASM_LABEL("clReleaseDevice")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clReleaseEvent(cl_event) noexcept __asm__(GEMSTONE_ASM_LABEL("clReleaseEvent")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clReleaseKernel(cl_kernel) noexcept __asm__(GEMSTONE_ASM_LABEL("clReleaseKernel")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clReleaseMemObject(cl_mem) noexcept __asm__(GEMSTONE_ASM_LABEL("clReleaseMemObject")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clReleaseProgram(cl_program) noexcept __asm__(GEMSTONE_ASM_LABEL("clReleaseProgram")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clReleaseSampler(cl_sampler) noexcept __asm__(GEMSTONE_ASM_LABEL("clReleaseSampler")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clRetainCommandQueue(cl_command_queue) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clRetainCommandQueue")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clRetainContext(cl_context) noexcept __asm__(GEMSTONE_ASM_LABEL("clRetainContext")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clRetainDevice(cl_device_id) noexcept __asm__(GEMSTONE_ASM_LABEL("clRetainDevice")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clRetainEvent(cl_event) noexcept __asm__(GEMSTONE_ASM_LABEL("clRetainEvent")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clRetainKernel(cl_kernel) noexcept __asm__(GEMSTONE_ASM_LABEL("clRetainKernel")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clRetainMemObject(cl_mem) noexcept __asm__(GEMSTONE_ASM_LABEL("clRetainMemObject")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clRetainProgram(cl_program) noexcept __asm__(GEMSTONE_ASM_LABEL("clRetainProgram")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clRetainSampler(cl_sampler) noexcept __asm__(GEMSTONE_ASM_LABEL("clRetainSampler")) GEMSTONE_PUBLIC_API;
void *gemstone_boundary_clSVMAlloc(cl_context, cl_svm_mem_flags, size_t, cl_uint) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSVMAlloc")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_clSVMFree(cl_context, void *) noexcept __asm__(GEMSTONE_ASM_LABEL("clSVMFree")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetCommandQueueProperty(cl_command_queue, cl_command_queue_properties, cl_bool,
                                                   cl_command_queue_properties *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetCommandQueueProperty")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetContextDestructorCallback(cl_context, void (*)(cl_context, void *), void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetContextDestructorCallback")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetDefaultDeviceCommandQueue(cl_context, cl_device_id, cl_command_queue) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetDefaultDeviceCommandQueue")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetEventCallback(cl_event, cl_int, void (*)(cl_event, cl_int, void *), void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetEventCallback")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetKernelArg(cl_kernel, cl_uint, size_t, const void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetKernelArg")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetKernelArgMemPointerINTEL(cl_kernel, cl_uint, const void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetKernelArgMemPointerINTEL")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetKernelArgSVMPointer(cl_kernel, cl_uint, const void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetKernelArgSVMPointer")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetKernelExecInfo(cl_kernel, cl_kernel_exec_info, size_t, const void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetKernelExecInfo")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetMemObjectDestructorCallback(cl_mem, void (*)(cl_mem, void *), void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetMemObjectDestructorCallback")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetProgramReleaseCallback(cl_program, void (*)(cl_program, void *), void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetProgramReleaseCallback")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetProgramSpecializationConstant(cl_program, cl_uint, size_t, const void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetProgramSpecializationConstant")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clSetUserEventStatus(cl_event, cl_int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSetUserEventStatus")) GEMSTONE_PUBLIC_API;
void *gemstone_boundary_clSharedMemAllocINTEL(cl_context, cl_device_id, const cl_mem_properties_intel *, size_t, cl_uint, cl_int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clSharedMemAllocINTEL")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clUnloadCompiler() noexcept __asm__(GEMSTONE_ASM_LABEL("clUnloadCompiler")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clUnloadPlatformCompiler(cl_platform_id) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clUnloadPlatformCompiler")) GEMSTONE_PUBLIC_API;
cl_int gemstone_boundary_clWaitForEvents(cl_uint, const cl_event *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("clWaitForEvents")) GEMSTONE_PUBLIC_API;
}
