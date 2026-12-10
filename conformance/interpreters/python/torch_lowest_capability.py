import torch

capabilities = [
    int(architecture.split("_", 1)[1].rstrip("a"))
    for architecture in torch.cuda.get_arch_list()
    if architecture.startswith("sm_")
]
print(min(capabilities))
