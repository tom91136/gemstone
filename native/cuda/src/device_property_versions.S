.macro tail_call target
#if defined(__x86_64__) || defined(_M_X64)
    jmp \target
#else
    b \target
#endif
.endm

.text
.globl cudaGetDeviceProperties_compat11
cudaGetDeviceProperties_compat11:
    tail_call cudaGetDeviceProperties11
.symver cudaGetDeviceProperties_compat11,cudaGetDeviceProperties@libcudart.so.11.0

.globl cudaGetDeviceProperties_compat12
cudaGetDeviceProperties_compat12:
    tail_call cudaGetDevicePropertiesV2
.symver cudaGetDeviceProperties_compat12,cudaGetDeviceProperties@libcudart.so.12

.globl cudaGetDeviceProperties_compatV2
cudaGetDeviceProperties_compatV2:
    tail_call cudaGetDevicePropertiesV2
.symver cudaGetDeviceProperties_compatV2,cudaGetDeviceProperties_v2@libcudart.so.12

.section .note.GNU-stack,"",%progbits
