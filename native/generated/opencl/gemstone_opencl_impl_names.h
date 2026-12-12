/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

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

extern "C" {
cl_int clBuildProgram(cl_program, cl_uint, const cl_device_id *, const char *, void (*)(cl_program, void *),
                      void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clBuildProgram"));
cl_kernel clCloneKernel(cl_kernel, cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCloneKernel"));
cl_int clCompileProgram(cl_program, cl_uint, const cl_device_id *, const char *, cl_uint, const cl_program *, const char **,
                        void (*)(cl_program, void *), void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCompileProgram"));
cl_mem clCreateBuffer(cl_context, cl_mem_flags, size_t, void *, cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateBuffer"));
cl_mem clCreateBufferWithProperties(cl_context, const cl_mem_properties *, cl_mem_flags, size_t, void *,
                                    cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateBufferWithProperties"));
cl_command_queue clCreateCommandQueue(cl_context, cl_device_id, cl_command_queue_properties,
                                      cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateCommandQueue"));
cl_command_queue
clCreateCommandQueueWithProperties(cl_context, cl_device_id, const cl_queue_properties *,
                                   cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateCommandQueueWithProperties"));
cl_command_queue
clCreateCommandQueueWithPropertiesKHR(cl_context, cl_device_id, const cl_queue_properties_khr *,
                                      cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateCommandQueueWithPropertiesKHR"));
cl_context clCreateContext(const cl_context_properties *, cl_uint, const cl_device_id *,
                           void (*)(const char *, const void *, size_t, void *), void *,
                           cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateContext"));
cl_context clCreateContextFromType(const cl_context_properties *, cl_device_type, void (*)(const char *, const void *, size_t, void *),
                                   void *, cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateContextFromType"));
cl_mem clCreateImage(cl_context, cl_mem_flags, const cl_image_format *, const cl_image_desc *, void *,
                     cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateImage"));
cl_mem clCreateImage2D(cl_context, cl_mem_flags, const cl_image_format *, size_t, size_t, size_t, void *,
                       cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateImage2D"));
cl_mem clCreateImage3D(cl_context, cl_mem_flags, const cl_image_format *, size_t, size_t, size_t, size_t, size_t, void *,
                       cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateImage3D"));
cl_mem clCreateImageWithProperties(cl_context, const cl_mem_properties *, cl_mem_flags, const cl_image_format *, const cl_image_desc *,
                                   void *, cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateImageWithProperties"));
cl_kernel clCreateKernel(cl_program, const char *, cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateKernel"));
cl_int clCreateKernelsInProgram(cl_program, cl_uint, cl_kernel *,
                                cl_uint *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateKernelsInProgram"));
cl_mem clCreatePipe(cl_context, cl_mem_flags, cl_uint, cl_uint, const cl_pipe_properties *,
                    cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreatePipe"));
cl_program clCreateProgramWithBinary(cl_context, cl_uint, const cl_device_id *, const size_t *, const unsigned char **, cl_int *,
                                     cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateProgramWithBinary"));
cl_program clCreateProgramWithIL(cl_context, const void *, size_t,
                                 cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateProgramWithIL"));
cl_program clCreateProgramWithSource(cl_context, cl_uint, const char **, const size_t *,
                                     cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateProgramWithSource"));
cl_sampler clCreateSampler(cl_context, cl_bool, cl_addressing_mode, cl_filter_mode,
                           cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateSampler"));
cl_sampler clCreateSamplerWithProperties(cl_context, const cl_sampler_properties *,
                                         cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateSamplerWithProperties"));
cl_mem clCreateSubBuffer(cl_mem, cl_mem_flags, cl_buffer_create_type, const void *,
                         cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateSubBuffer"));
cl_int clCreateSubDevices(cl_device_id, const cl_device_partition_property *, cl_uint, cl_device_id *,
                          cl_uint *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateSubDevices"));
cl_event clCreateUserEvent(cl_context, cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clCreateUserEvent"));
void *clDeviceMemAllocINTEL(cl_context, cl_device_id, const cl_mem_properties_intel *, size_t, cl_uint,
                            cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clDeviceMemAllocINTEL"));
cl_int clEnqueueBarrierWithWaitList(cl_command_queue, cl_uint, const cl_event *,
                                    cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueBarrierWithWaitList"));
cl_int clEnqueueCopyBuffer(cl_command_queue, cl_mem, cl_mem, size_t, size_t, size_t, cl_uint, const cl_event *,
                           cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueCopyBuffer"));
cl_int clEnqueueCopyBufferRect(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, const size_t *, size_t, size_t, size_t,
                               size_t, cl_uint, const cl_event *,
                               cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueCopyBufferRect"));
cl_int clEnqueueCopyBufferToImage(cl_command_queue, cl_mem, cl_mem, size_t, const size_t *, const size_t *, cl_uint, const cl_event *,
                                  cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueCopyBufferToImage"));
cl_int clEnqueueCopyImage(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, const size_t *, cl_uint, const cl_event *,
                          cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueCopyImage"));
cl_int clEnqueueCopyImageToBuffer(cl_command_queue, cl_mem, cl_mem, const size_t *, const size_t *, size_t, cl_uint, const cl_event *,
                                  cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueCopyImageToBuffer"));
cl_int clEnqueueFillBuffer(cl_command_queue, cl_mem, const void *, size_t, size_t, size_t, cl_uint, const cl_event *,
                           cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueFillBuffer"));
cl_int clEnqueueFillImage(cl_command_queue, cl_mem, const void *, const size_t *, const size_t *, cl_uint, const cl_event *,
                          cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueFillImage"));
void *clEnqueueMapBuffer(cl_command_queue, cl_mem, cl_bool, cl_map_flags, size_t, size_t, cl_uint, const cl_event *, cl_event *,
                         cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueMapBuffer"));
void *clEnqueueMapImage(cl_command_queue, cl_mem, cl_bool, cl_map_flags, const size_t *, const size_t *, size_t *, size_t *, cl_uint,
                        const cl_event *, cl_event *, cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueMapImage"));
cl_int clEnqueueMarkerWithWaitList(cl_command_queue, cl_uint, const cl_event *,
                                   cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueMarkerWithWaitList"));
cl_int clEnqueueMemAdviseINTEL(cl_command_queue, const void *, size_t, cl_mem_advice_intel, cl_uint, const cl_event *,
                               cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueMemAdviseINTEL"));
cl_int clEnqueueMemFillINTEL(cl_command_queue, void *, const void *, size_t, size_t, cl_uint, const cl_event *,
                             cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueMemFillINTEL"));
cl_int clEnqueueMemcpyINTEL(cl_command_queue, cl_bool, void *, const void *, size_t, cl_uint, const cl_event *,
                            cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueMemcpyINTEL"));
cl_int clEnqueueMigrateMemObjects(cl_command_queue, cl_uint, const cl_mem *, cl_mem_migration_flags, cl_uint, const cl_event *,
                                  cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueMigrateMemObjects"));
cl_int clEnqueueNDRangeKernel(cl_command_queue, cl_kernel, cl_uint, const size_t *, const size_t *, const size_t *, cl_uint,
                              const cl_event *, cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueNDRangeKernel"));
cl_int clEnqueueReadBuffer(cl_command_queue, cl_mem, cl_bool, size_t, size_t, void *, cl_uint, const cl_event *,
                           cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueReadBuffer"));
cl_int clEnqueueReadBufferRect(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, const size_t *, size_t, size_t, size_t,
                               size_t, void *, cl_uint, const cl_event *,
                               cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueReadBufferRect"));
cl_int clEnqueueReadImage(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, size_t, size_t, void *, cl_uint,
                          const cl_event *, cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueReadImage"));
cl_int clEnqueueSVMFree(cl_command_queue, cl_uint, void **, void (*)(cl_command_queue, cl_uint, void **, void *), void *, cl_uint,
                        const cl_event *, cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueSVMFree"));
cl_int clEnqueueSVMMap(cl_command_queue, cl_bool, cl_map_flags, void *, size_t, cl_uint, const cl_event *,
                       cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueSVMMap"));
cl_int clEnqueueSVMMemFill(cl_command_queue, void *, const void *, size_t, size_t, cl_uint, const cl_event *,
                           cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueSVMMemFill"));
cl_int clEnqueueSVMMemcpy(cl_command_queue, cl_bool, void *, const void *, size_t, cl_uint, const cl_event *,
                          cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueSVMMemcpy"));
cl_int clEnqueueSVMMigrateMem(cl_command_queue, cl_uint, const void **, const size_t *, cl_mem_migration_flags, cl_uint, const cl_event *,
                              cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueSVMMigrateMem"));
cl_int clEnqueueSVMUnmap(cl_command_queue, void *, cl_uint, const cl_event *,
                         cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueSVMUnmap"));
cl_int clEnqueueTask(cl_command_queue, cl_kernel, cl_uint, const cl_event *,
                     cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueTask"));
cl_int clEnqueueUnmapMemObject(cl_command_queue, cl_mem, void *, cl_uint, const cl_event *,
                               cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueUnmapMemObject"));
cl_int clEnqueueWriteBuffer(cl_command_queue, cl_mem, cl_bool, size_t, size_t, const void *, cl_uint, const cl_event *,
                            cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueWriteBuffer"));
cl_int clEnqueueWriteBufferRect(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, const size_t *, size_t, size_t, size_t,
                                size_t, const void *, cl_uint, const cl_event *,
                                cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueWriteBufferRect"));
cl_int clEnqueueWriteImage(cl_command_queue, cl_mem, cl_bool, const size_t *, const size_t *, size_t, size_t, const void *, cl_uint,
                           const cl_event *, cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clEnqueueWriteImage"));
cl_int clFinish(cl_command_queue) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clFinish"));
cl_int clFlush(cl_command_queue) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clFlush"));
cl_int clGetCommandQueueInfo(cl_command_queue, cl_command_queue_info, size_t, void *,
                             size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetCommandQueueInfo"));
cl_int clGetContextInfo(cl_context, cl_context_info, size_t, void *,
                        size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetContextInfo"));
cl_int clGetDeviceAndHostTimer(cl_device_id, cl_ulong *, cl_ulong *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetDeviceAndHostTimer"));
cl_int clGetDeviceIDs(cl_platform_id, cl_device_type, cl_uint, cl_device_id *,
                      cl_uint *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetDeviceIDs"));
cl_int clGetDeviceInfo(cl_device_id, cl_device_info, size_t, void *, size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetDeviceInfo"));
cl_int clGetEventInfo(cl_event, cl_event_info, size_t, void *, size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetEventInfo"));
cl_int clGetEventProfilingInfo(cl_event, cl_profiling_info, size_t, void *,
                               size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetEventProfilingInfo"));
void *clGetExtensionFunctionAddress(const char *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetExtensionFunctionAddress"));
void *clGetExtensionFunctionAddressForPlatform(cl_platform_id, const char *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_clGetExtensionFunctionAddressForPlatform"));
cl_int clGetHostTimer(cl_device_id, cl_ulong *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetHostTimer"));
cl_int clGetImageInfo(cl_mem, cl_image_info, size_t, void *, size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetImageInfo"));
cl_int clGetImageRequirementsInfoEXT(cl_context, const cl_mem_properties *, cl_mem_flags, const cl_image_format *, const cl_image_desc *,
                                     cl_image_requirements_info_ext, size_t, void *,
                                     size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetImageRequirementsInfoEXT"));
cl_int clGetKernelArgInfo(cl_kernel, cl_uint, cl_kernel_arg_info, size_t, void *,
                          size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetKernelArgInfo"));
cl_int clGetKernelInfo(cl_kernel, cl_kernel_info, size_t, void *, size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetKernelInfo"));
cl_int clGetKernelSubGroupInfo(cl_kernel, cl_device_id, cl_kernel_sub_group_info, size_t, const void *, size_t, void *,
                               size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetKernelSubGroupInfo"));
cl_int clGetKernelSubGroupInfoKHR(cl_kernel, cl_device_id, cl_kernel_sub_group_info, size_t, const void *, size_t, void *,
                                  size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetKernelSubGroupInfoKHR"));
cl_int clGetKernelSuggestedLocalWorkSizeKHR(cl_command_queue, cl_kernel, cl_uint, const size_t *, const size_t *,
                                            size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetKernelSuggestedLocalWorkSizeKHR"));
cl_int clGetKernelWorkGroupInfo(cl_kernel, cl_device_id, cl_kernel_work_group_info, size_t, void *,
                                size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetKernelWorkGroupInfo"));
cl_int clGetMemAllocInfoINTEL(cl_context, const void *, cl_mem_info_intel, size_t, void *,
                              size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetMemAllocInfoINTEL"));
cl_int clGetMemObjectInfo(cl_mem, cl_mem_info, size_t, void *, size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetMemObjectInfo"));
cl_int clGetPipeInfo(cl_mem, cl_pipe_info, size_t, void *, size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetPipeInfo"));
cl_int clGetPlatformIDs(cl_uint, cl_platform_id *, cl_uint *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetPlatformIDs"));
cl_int clGetPlatformInfo(cl_platform_id, cl_platform_info, size_t, void *,
                         size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetPlatformInfo"));
cl_int clGetProgramBuildInfo(cl_program, cl_device_id, cl_program_build_info, size_t, void *,
                             size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetProgramBuildInfo"));
cl_int clGetProgramInfo(cl_program, cl_program_info, size_t, void *,
                        size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetProgramInfo"));
cl_int clGetSamplerInfo(cl_sampler, cl_sampler_info, size_t, void *,
                        size_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetSamplerInfo"));
cl_int clGetSupportedImageFormats(cl_context, cl_mem_flags, cl_mem_object_type, cl_uint, cl_image_format *,
                                  cl_uint *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clGetSupportedImageFormats"));
void *clHostMemAllocINTEL(cl_context, const cl_mem_properties_intel *, size_t, cl_uint,
                          cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clHostMemAllocINTEL"));
void *
clIcdGetFunctionAddressForPlatformKHR(cl_platform_id,
                                      const char *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clIcdGetFunctionAddressForPlatformKHR"));
cl_int clIcdGetPlatformIDsKHR(cl_uint, cl_platform_id *, cl_uint *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clIcdGetPlatformIDsKHR"));
cl_int clIcdSetPlatformDispatchDataKHR(cl_platform_id, void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clIcdSetPlatformDispatchDataKHR"));
cl_program clLinkProgram(cl_context, cl_uint, const cl_device_id *, const char *, cl_uint, const cl_program *, void (*)(cl_program, void *),
                         void *, cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clLinkProgram"));
cl_int clMemBlockingFreeINTEL(cl_context, void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clMemBlockingFreeINTEL"));
cl_int clMemFreeINTEL(cl_context, void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clMemFreeINTEL"));
cl_int clReleaseCommandQueue(cl_command_queue) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clReleaseCommandQueue"));
cl_int clReleaseContext(cl_context) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clReleaseContext"));
cl_int clReleaseDevice(cl_device_id) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clReleaseDevice"));
cl_int clReleaseEvent(cl_event) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clReleaseEvent"));
cl_int clReleaseKernel(cl_kernel) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clReleaseKernel"));
cl_int clReleaseMemObject(cl_mem) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clReleaseMemObject"));
cl_int clReleaseProgram(cl_program) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clReleaseProgram"));
cl_int clReleaseSampler(cl_sampler) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clReleaseSampler"));
cl_int clRetainCommandQueue(cl_command_queue) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clRetainCommandQueue"));
cl_int clRetainContext(cl_context) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clRetainContext"));
cl_int clRetainDevice(cl_device_id) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clRetainDevice"));
cl_int clRetainEvent(cl_event) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clRetainEvent"));
cl_int clRetainKernel(cl_kernel) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clRetainKernel"));
cl_int clRetainMemObject(cl_mem) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clRetainMemObject"));
cl_int clRetainProgram(cl_program) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clRetainProgram"));
cl_int clRetainSampler(cl_sampler) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clRetainSampler"));
void *clSVMAlloc(cl_context, cl_svm_mem_flags, size_t, cl_uint) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSVMAlloc"));
void clSVMFree(cl_context, void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSVMFree"));
cl_int clSetCommandQueueProperty(cl_command_queue, cl_command_queue_properties, cl_bool,
                                 cl_command_queue_properties *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetCommandQueueProperty"));
cl_int clSetContextDestructorCallback(cl_context, void (*)(cl_context, void *),
                                      void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetContextDestructorCallback"));
cl_int clSetDefaultDeviceCommandQueue(cl_context, cl_device_id,
                                      cl_command_queue) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetDefaultDeviceCommandQueue"));
cl_int clSetEventCallback(cl_event, cl_int, void (*)(cl_event, cl_int, void *),
                          void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetEventCallback"));
cl_int clSetKernelArg(cl_kernel, cl_uint, size_t, const void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetKernelArg"));
cl_int clSetKernelArgMemPointerINTEL(cl_kernel, cl_uint,
                                     const void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetKernelArgMemPointerINTEL"));
cl_int clSetKernelArgSVMPointer(cl_kernel, cl_uint, const void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetKernelArgSVMPointer"));
cl_int clSetKernelExecInfo(cl_kernel, cl_kernel_exec_info, size_t,
                           const void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetKernelExecInfo"));
cl_int clSetMemObjectDestructorCallback(cl_mem, void (*)(cl_mem, void *),
                                        void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetMemObjectDestructorCallback"));
cl_int clSetProgramReleaseCallback(cl_program, void (*)(cl_program, void *),
                                   void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetProgramReleaseCallback"));
cl_int clSetProgramSpecializationConstant(cl_program, cl_uint, size_t,
                                          const void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetProgramSpecializationConstant"));
cl_int clSetUserEventStatus(cl_event, cl_int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSetUserEventStatus"));
void *clSharedMemAllocINTEL(cl_context, cl_device_id, const cl_mem_properties_intel *, size_t, cl_uint,
                            cl_int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clSharedMemAllocINTEL"));
cl_int clUnloadCompiler() __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clUnloadCompiler"));
cl_int clUnloadPlatformCompiler(cl_platform_id) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clUnloadPlatformCompiler"));
cl_int clWaitForEvents(cl_uint, const cl_event *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_clWaitForEvents"));
}
