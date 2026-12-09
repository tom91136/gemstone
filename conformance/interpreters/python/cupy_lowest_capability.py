from cupy.cuda import nvrtc

print(min(nvrtc.getSupportedArchs()))
