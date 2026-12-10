package net.kurobako.gemstone.server.backend

import net.kurobako.gemstone.graphics.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.isa.spirv.graphics.*
import net.kurobako.gemstone.vm.*

object Backends {
  def default(
      workgroups: Workgroups = Workgroups.Sequential,
      checks: ConcurrencyChecks = ConcurrencyChecks.Off
  ): Backends = Backends(
    List(
      ptx.PTXBackend(workgroups, text = instruction => Some(ptx.asm.Printer.render(instruction))),
      sass.CubinBackend(workgroups, text = instruction => sass.asm.Printer.print(instruction).toOption),
      amdgpu.AMDGPUBackend(workgroups),
      SPIRVBackend(Validation.Environment.OpenCLCompute, ProgramFormat.SPIRVOpenCLCompute, workgroups, checks.strict),
      SPIRVBackend(Validation.Environment.VulkanCompute, ProgramFormat.SPIRVVulkanCompute, workgroups, checks.strict),
      SPIRVBackend(Validation.Environment.VulkanGraphics, ProgramFormat.SPIRVVulkanGraphics, workgroups, checks.strict)
    ),
    Some(SPIRVSpecialization),
    Some(GraphicsRuntime(workgroups, checks))
  )
}

case class Backends(
    programs: List[Backend],
    specialization: Option[Backend.Specialization] = None,
    graphics: Option[GraphicsBackend] = None
)
