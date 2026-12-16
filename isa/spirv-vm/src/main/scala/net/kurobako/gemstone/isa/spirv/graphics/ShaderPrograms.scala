package net.kurobako.gemstone.isa.spirv.graphics

import net.kurobako.gemstone.Memo
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.vm.*

/** The shader modules one graphics runtime has loaded, keyed by their image so a draw submission reuses the module an
  * earlier submission or a shader preparation validated.
  */
private[spirv] final class ShaderPrograms(strict: Boolean) {
  private val programs = Memo[Vec[Byte], Either[Fault, VMProgram]]()

  def load(image: Vec[Byte], workgroups: Workgroups): Either[Fault, VMProgram] =
    programs.get(image)(
      ISA.decode(image).left.map(error => Fault.InvalidRequest(error.message))
        .flatMap(LoadedProgram.load(_, Validation.Environment.VulkanGraphics, workgroups, strict))
    )
}
