.macro tail_call function, target
#if defined(__x86_64__) || defined(_M_X64)
    jmp \target
#elif defined(__powerpc64__) || defined(__PPC64__)
    addis 2, 12, .TOC.-\function@ha
    addi 2, 2, .TOC.-\function@l
    .localentry \function, .-\function
    addis 12, 2, \target@toc@ha
    addi 12, 12, \target@toc@l
    mtctr 12
    bctr
#else
    b \target
#endif
.endm

.text
.globl cudaGetDeviceProperties_compat11
cudaGetDeviceProperties_compat11:
    tail_call cudaGetDeviceProperties_compat11, cudaGetDeviceProperties11
.symver cudaGetDeviceProperties_compat11,cudaGetDeviceProperties@libcudart.so.11.0

.globl cudaGetDeviceProperties_compat12
cudaGetDeviceProperties_compat12:
    tail_call cudaGetDeviceProperties_compat12, cudaGetDevicePropertiesV2
.symver cudaGetDeviceProperties_compat12,cudaGetDeviceProperties@libcudart.so.12

.globl cudaGetDeviceProperties_compatV2
cudaGetDeviceProperties_compatV2:
    tail_call cudaGetDeviceProperties_compatV2, cudaGetDevicePropertiesV2
.symver cudaGetDeviceProperties_compatV2,cudaGetDeviceProperties_v2@libcudart.so.12

.globl cudaGraphNodeGetDependencies_compat11
cudaGraphNodeGetDependencies_compat11:
    tail_call cudaGraphNodeGetDependencies_compat11, cudaGraphNodeGetDependencies11
.symver cudaGraphNodeGetDependencies_compat11,cudaGraphNodeGetDependencies@libcudart.so.11.0

.globl cudaGraphNodeGetDependencies_compat12
cudaGraphNodeGetDependencies_compat12:
    tail_call cudaGraphNodeGetDependencies_compat12, cudaGraphNodeGetDependencies11
.symver cudaGraphNodeGetDependencies_compat12,cudaGraphNodeGetDependencies@libcudart.so.12

.section .note.GNU-stack,"",%progbits
